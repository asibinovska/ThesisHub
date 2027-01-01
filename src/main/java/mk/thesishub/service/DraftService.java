package mk.thesishub.service;

import static mk.thesishub.service.Catalog.*;
import static mk.thesishub.service.Hub.check;
import static mk.thesishub.service.Proposal.*;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.*;
import java.util.*;

import org.springframework.jdbc.core.*;
import mk.thesishub.model.Topic;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;

@Service
public class DraftService {
    final JdbcTemplate db;
    final Hub hub;
    final ObjectMapper json;

    public DraftService(JdbcTemplate db, Hub hub, ObjectMapper json) {
        this.db = db;
        this.hub = hub;
        this.json = json;
    }

    public record Draft(
            UUID id,
            Map<String, String> answers,
            int step,
            LocalDateTime updated,
            int revision,
            Long requestId) {
        public String name() {
            return title(answers);
        }

        public long percent() {
            return complete(answers);
        }

        // Keep the original source on revisions, but detach unavailable sources on new drafts.
        public Map<String, String> workingAnswers(Catalog c) {
            var copy = new HashMap<>(answers);
            if (requestId == null && copy.containsKey("sourceTopic")) {
                var source = c.topics.get(Long.valueOf(copy.get("sourceTopic")));
                if (source == null || !c.publicTopic(source)) {
                    copy.remove("sourceTopic");
                }
            }
            return copy;
        }

        public Draft change(Map<String, String> a, int n) {
            return new Draft(id, a, n, LocalDateTime.now(), revision + 1, requestId);
        }
    }

    String encode(Map<String, String> a) {
        try {
            return json.writeValueAsString(a);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    Map<String, String> decode(String s) {
        try {
            return s == null
                    ? new HashMap<>()
                    : json.readValue(s, new TypeReference<Map<String, String>>() {
            });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public Map<String, String> preferences(Long id) {
        return id == null
                ? new HashMap<>()
                : decode(
                db.queryForObject("select preferences from students where id=?", String.class, id));
    }

    public void remember(Long id, Map<String, String> a) {
        db.update("update students set preferences=?::jsonb where id=?", encode(a), id);
    }

    public Map<String, List<String>> tools() {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        db.query(
                "select * from technologies where active order by category,name",
                (RowCallbackHandler)
                        r -> {
                            groups
                                    .computeIfAbsent(r.getString("category"), k -> new ArrayList<>())
                                    .add(r.getString("name"));
                        });
        return groups;
    }

    public List<Map<String, Object>> technologies() {
        return db.queryForList("select * from technologies order by category,name");
    }

    @Transactional
    public void manage(String name, String group, boolean toggle) {
        check(
                !name.isBlank() && name.length() <= 60 && !name.contains(",") && !name.equals("Неодлучено"),
                "Провери го името на технологијата.");
        db.queryForObject("select 1 from pg_advisory_xact_lock(233033)", Integer.class);
        if (toggle) {
            check(db.update(
                            "update technologies set active=not active where name=? and (not active or not exists (select 1 from topics t cross join lateral unnest(string_to_array(t.tech,',')) tag where lower(trim(tag))=lower(?)))",
                            name, name) == 1,
                    "Непозната технологија или технологија во употреба.");
        } else {
            check(!group.isBlank() && group.length() <= 60, "Внеси категорија.");
            check(
                    db.update(
                            "insert into technologies(name,category) values(?,?) on conflict do nothing",
                            name,
                            group)
                            == 1,
                    "Технологијата веќе постои.");
        }
    }

    @Transactional
    public void editCatalog(Long adminId, String type, Long key, Map<String, String> fields) {
        var c = hub.read(adminId.toString());
        allow(c.role("ADMIN"));
        if (type.equals("subject") || type.equals("removeSubject")) {
            var target = need(c.topics.get(key));
            allow(target.idea() || target.official());
            String code = catalogField(fields, "code").toUpperCase(Locale.ROOT);
            check(code.matches("[A-Z0-9-]{3,25}"), "Провери ја шифрата на предметот.");
            if (type.equals("removeSubject")) {
                check(db.update("delete from topic_subjects where topic_id=? and code=?", key, code) == 1,
                        "Нема таква врска.");
            } else {
                String name = catalogField(fields, "subjectTitle");
                check(name.length() <= 250, "Скрати го називот.");
                db.update(
                        "insert into topic_subjects(topic_id,code,title,source) values(?,?,?,?) on conflict(topic_id,code) do update set title=excluded.title,source=excluded.source",
                        key, code, name, officialSource(catalogField(fields, "subjectSource")));
            }
            return;
        }
        String title = fields.getOrDefault("title", "").strip();
        String description = fields.getOrDefault("description", "").strip();
        check(!description.isEmpty() && description.length() <= 3000, "Внеси опис до 3000 знаци.");
        if (type.equals("profile")) {
            var profile = need(c.mentors.get(key));
            allow(profile.source != null && profile.academic != null);
            if (fields.containsKey("profileSource")) {
                db.update("update mentors set source=? where id=?",
                        officialSource(catalogField(fields, "profileSource")), key);
            }
            String interests = fields.getOrDefault("interests", "").strip();
            check(!interests.isEmpty() && interests.length() <= 800, "Внеси интереси до 800 знаци.");
            db.update("""
                    update mentors set bio=?, academic=jsonb_set(
                        jsonb_set(academic,'{interests}',to_jsonb(cast(? as text))),
                        '{edited}',to_jsonb(to_char(current_date,'DD.MM.YYYY')))
                    where id=? and source is not null
                    """, description, interests, key);
        } else {
            allow(type.equals("idea") || type.equals("official"));
            Topic topic = key == 0 ? null : need(c.topics.get(key));
            if (topic != null) {
                allow(topic.idea() || topic.official());
            }
            check(!title.isEmpty() && title.length() <= 250, "Внеси наслов до 250 знаци.");
            db.queryForObject("select 1 from pg_advisory_xact_lock(233033)", Integer.class);
            check(Boolean.FALSE.equals(db.queryForObject(
                    "select exists (select 1 from topics where lower(title)=lower(?) and id<>?)",
                    Boolean.class, title, key)), "Веќе постои тема со овој наслов.");
            if (topic != null && !fields.containsKey("area") && topic.idea() && type.equals("idea")) {
                db.update("update topics set title=?,description=? where id=?", title, description, key);
                return;
            }
            String summary = catalogField(fields, "summary");
            String objective = catalogField(fields, "objective");
            String requirements = catalogField(fields, "requirements");
            String outcome = catalogField(fields, "outcome");
            Map<String, String> canonical = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            tools().values().forEach(group -> group.forEach(name -> canonical.put(name, name)));
            var selected = new LinkedHashSet<String>();
            for (String name : RecommendationService.split(catalogField(fields, "tech"))) {
                check(canonical.containsKey(name), "Прво додај ја или активирај ја технологијата " + name);
                selected.add(canonical.get(name));
            }
            check(!selected.isEmpty(), "Избери технологии.");
            String tech = String.join(", ", selected);
            String kind = fields.getOrDefault("kind", "");
            String difficulty = fields.getOrDefault("difficulty", "");
            String months = fields.getOrDefault("months", "");
            check(RecommendationService.KINDS.contains(kind) && RecommendationService.LEVELS.contains(difficulty),
                    "Избери тип и тежина.");
            check(months.matches("[1-9]|[12][0-9]|3[0-6]"), "Внеси времетраење од 1 до 36 месеци.");
            String areaKey = fields.getOrDefault("area", "");
            var area = c.options().stream().filter(item -> item.id.toString().equals(areaKey))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Избери активна област."));
            Long author = null;
            String source = null;
            if (type.equals("official")) {
                String authorKey = fields.getOrDefault("author", "");
                author = c.professors().stream().map(mentor -> mentor.id)
                        .filter(id -> id.toString().equals(authorKey)).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Избери професор од официјалниот извор."));
                source = officialSource(fields.getOrDefault("source", "").strip());
            }
            String status = type.equals("official") ? "OFFICIAL" : "IDEA";
            if (topic == null) {
                db.update("""
                                insert into topics(mentor_id,area_id,title,summary,description,objective,requirements,tech,outcome,
                                    kind,status,published,difficulty,estimated_months,source)
                                values(?,?,?,?,?,?,?,?,?,?,?,now(),?,?,?)
                                """, author, area.id, title, summary, description, objective, requirements, tech, outcome,
                        kind, status, difficulty, Integer.valueOf(months), source);
            } else {
                db.update("""
                                update topics set mentor_id=?,area_id=?,title=?,summary=?,description=?,objective=?,
                                    requirements=?,tech=?,outcome=?,kind=?,status=?,difficulty=?,estimated_months=?,source=?
                                where id=?
                                """, author, area.id, title, summary, description, objective, requirements, tech, outcome,
                        kind, status, difficulty, Integer.valueOf(months), source, key);
            }
        }
    }

    private String catalogField(Map<String, String> fields, String key) {
        String value = fields.getOrDefault(key, "").strip();
        check(!value.isBlank() && value.length() <= 3000, "Пополнете ги податоците за темата.");
        return value;
    }

    private String officialSource(String value) {
        java.net.URI uri;
        try {
            uri = new java.net.URI(value);
        } catch (java.net.URISyntaxException e) {
            throw new IllegalArgumentException("Внеси конкретен HTTPS извор од ФИНКИ.");
        }
        String host = Objects.toString(uri.getHost(), "").toLowerCase(Locale.ROOT);
        check("https".equalsIgnoreCase(uri.getScheme()) && uri.getUserInfo() == null && uri.getPort() == -1
                        && (host.equals("finki.ukim.mk") || host.endsWith(".finki.ukim.mk"))
                        && uri.getPath() != null && uri.getPath().length() > 1,
                "Внеси конкретен HTTPS извор од ФИНКИ.");
        return value;
    }

    @Transactional
    public void editRelevance(Long adminId, Long topicId, Long mentorId, String reason, boolean remove) {
        var c = hub.read(adminId.toString());
        allow(c.role("ADMIN"));
        var topic = need(c.topics.get(topicId));
        allow(topic.idea() || topic.official());
        allow(need(c.mentors.get(mentorId)).source != null);
        if (remove) {
            db.update("delete from topic_mentor_relevance where topic_id=? and mentor_id=?", topicId, mentorId);
        } else {
            String explanation = reason.strip();
            check(!explanation.isEmpty() && explanation.length() <= 500, "Внеси образложение до 500 знаци.");
            db.update("""
                    insert into topic_mentor_relevance(topic_id,mentor_id,relevance_reason) values (?,?,?)
                    on conflict(topic_id,mentor_id) do update set relevance_reason=excluded.relevance_reason
                    """, topicId, mentorId, explanation);
        }
    }

    public record Subject(String code, String name, long count) {
    }

    public List<Subject> subjects(Catalog catalog) {
        return db.query("""
                        select code, title, topic_id from topic_subjects order by title, code
                        """, (row, index) -> Map.entry(new Subject(row.getString("code"), row.getString("title"), 0),
                        row.getLong("topic_id"))).stream()
                .filter(entry -> catalog.topics.containsKey(entry.getValue())
                        && catalog.publicTopic(catalog.topics.get(entry.getValue())))
                .collect(java.util.stream.Collectors.groupingBy(Map.Entry::getKey, LinkedHashMap::new,
                        java.util.stream.Collectors.counting()))
                .entrySet().stream()
                .map(entry -> new Subject(entry.getKey().code(), entry.getKey().name(), entry.getValue()))
                .toList();
    }

    public List<Long> subjectTopics(String code) {
        return db.queryForList("select topic_id from topic_subjects where code=?", Long.class, code);
    }

    public List<Draft> list(Long owner) {
        return db.query(
                "select * from thesis_drafts where student_id=? order by updated desc",
                (r, i) ->
                        new Draft(
                                r.getObject("id", UUID.class),
                                decode(r.getString("answers")),
                                r.getInt("step"),
                                r.getTimestamp("updated").toLocalDateTime(),
                                r.getInt("revision"),
                                r.getObject("request_id", Long.class)),
                owner);
    }

    public Map<Long, Long> submissionCounts(Catalog c) {
        var result = new HashMap<Long, Long>();
        db.query("""
                select e.request_id,count(*) from proposal_events e join requests r on r.id=e.request_id
                where (r.student_id=? or r.mentor_id=?) and e.status='SUBMITTED'
                group by e.request_id
                """, (RowCallbackHandler) row -> result.put(row.getLong(1), row.getLong(2)), c.id(), c.id());
        return result;
    }

    public List<Map<String, Object>> history(Long requestId) {
        var events = db.queryForList(
                "select actor_id,status,to_char(occurred, 'DD.MM.YYYY HH24:MI') as occurred,message,snapshot from proposal_events where request_id=? order by id",
                requestId);
        for (var event : events) {
            String message = readable(Objects.toString(event.get("message"), ""));
            var view = Event.of(event.get("status").toString(), message);
            if (view.title().equals(CANCELLED)) {
                message = message.substring(CANCELLED.length() + 3);
            }
            event.put("message", message);
            event.put("title", view.title());
            event.put("icon", view.icon());
            event.put("tone", view.tone());
        }
        return events;
    }

    // ACCEPTED is stored for every agreement step, so there the message tells the steps apart.
    record Event(String title, String icon, String tone) {
        static Event of(String status, String message) {
            if (status.equals("ACCEPTED")) {
                if (message.startsWith(CANCELLED + " · ")) {
                    return new Event(CANCELLED, "x", "mute");
                }
                if (message.endsWith("Завршена прелиминарна согласност.")) {
                    return new Event("Завршена прелиминарна согласност", "flag", "good");
                }
                if (message.equals("Студентот потврди подготвеност.") ||
                        message.equals("Менторот потврди подготвеност.")) {
                    return new Event(message.substring(0, message.length() - 1), "user", "good");
                }
            }
            return switch (status) {
                case "SUBMITTED", "PENDING" ->
                        Set.of("Изменета апликација.", "Поднесена изменета верзија.").contains(message)
                                ? new Event("Повторно поднесено", "doc", "") : new Event("Поднесено", "doc", "");
                case "UNDER_REVIEW" -> new Event("Започнато разгледување", "clock", "");
                case "REVISION_REQUESTED" -> new Event("Побарани корекции", "edit", "warn");
                case "ACCEPTED" -> new Event("Прифатен предлог", "check", "good");
                case "REJECTED" -> new Event("Одбиен предлог", "x", "bad");
                case "WITHDRAWN" -> new Event("Повлечено барање", "undo", "mute");
                default -> new Event("Затворено барање", "x", "mute");
            };
        }
    }

    private static final String CANCELLED = "Откажана согласност";

    // Older rows stored an internal status or a migration note. The rows themselves stay unchanged.
    private static String readable(String message) {
        return message.startsWith("Миграција V")
                ? "Барањето е пренесено од претходната верзија на ThesisHub."
                : describe(message);
    }

    static String describe(String status) {
        return switch (status) {
            case "UNDER_REVIEW" -> "Менторот започна со разгледување на предлогот.";
            case "ACCEPTED" -> "Менторот го прифати предлогот.";
            default -> status;
        };
    }

    public Draft forRequest(Long owner, Long requestId) {
        return list(owner).stream().filter(d -> requestId.equals(d.requestId())).findFirst().orElse(null);
    }

    public boolean editable(Catalog c, Draft d) {
        if (d.requestId() == null) {
            return true;
        }
        var request = c.requests.get(d.requestId());
        return request != null && request.studentId.equals(c.id())
                && "REVISION_REQUESTED".equals(request.status);
    }

    public Draft owned(Long owner, UUID id) {
        return need(list(owner).stream().filter(d -> d.id.equals(id)).findFirst().orElse(null));
    }

    public void create(Long owner, Draft d) {
        db.update(
                "insert into thesis_drafts(id,student_id,answers,step,revision) values(?,?,?::jsonb,?,?)",
                d.id,
                owner,
                encode(d.answers),
                d.step,
                d.revision);
    }

    public void remove(Long owner, UUID id, int rev) {
        check(
                db.update(
                        "delete from thesis_drafts where student_id=? and id=? and request_id is null and"
                                + " revision=?",
                        owner,
                        id,
                        rev)
                        == 1,
                "Нацртот е променет или испратен.");
    }

    public void save(Long owner, Draft d) {
        check(
                db.update(
                        "update thesis_drafts set answers=?::jsonb, step=?,"
                                + " updated=now(),revision=revision+1 where student_id=? and id=? and"
                                + " revision=? and (request_id is null or exists "
                                +
                                "(select 1 from requests where id=thesis_drafts.request_id and status='REVISION_REQUESTED'))",
                        encode(d.answers),
                        d.step,
                        owner,
                        d.id,
                        d.revision - 1)
                        == 1,
                "Освежи ја страницата. Нацртот е променет или испратен.");
    }

    public void validate(Catalog c, Map<String, String> a, int step) {
        for (var f : fields(a)) {
            if (step == 0 || f.step() == step) {
                check(
                        valid(f, a),
                        "Провери го полето „"
                                + f.label()
                                + "“"
                                + (f.min() > 1 ? " (најмалку " + f.min() + " знаци)." : "."));
            }
        }
        if (step == 0 || step == 1) {
            check(
                    c.options().stream().anyMatch(x -> x.id.toString().equals(a.get("area"))),
                    "Избери активна област.");
        }
    }

    @Transactional
    public Long send(Long owner, UUID id, int rev, Map<String, String> labels) {
        // Use the same transaction lock as Hub.write before rechecking the mentor and student.
        db.queryForObject("select 1 from pg_advisory_xact_lock(233033)", Integer.class);
        var c = hub.read(owner.toString());
        allow(c.role("STUDENT"));
        Draft d = owned(owner, id);
        allow(editable(c, d) && d.revision == rev && d.step == 3);
        var a = d.workingAnswers(c);
        validate(c, a, 0);
        check(
                a.containsKey("mentor") && (d.requestId() != null || c.open(Long.valueOf(a.get("mentor")))),
                "Избраниот профил не прима барања преку ThesisHub.");
        Long sourceTopic = a.containsKey("sourceTopic") ? Long.valueOf(a.get("sourceTopic")) : null;
        if (sourceTopic != null && d.requestId() == null) {
            var source = c.topics.get(sourceTopic);
            if (source != null && source.visible()) {
                check(!source.title.strip().equalsIgnoreCase(title(a).strip()) ||
                                !a.getOrDefault("motivation", "").isBlank(),
                        "Измени го насловот или образложи го сопствениот пристап во мотивацијата.");
            }
        }
        var form = new LinkedMultiValueMap<String, String>();
        for (String k : List.of("area", "tech", "objective", "outcome")) {
            form.add(k, a.getOrDefault(k, ""));
        }
        form.add("title", title(a));
        form.add("description", a.get("idea"));
        Long mentor = Long.valueOf(a.get("mentor"));
        check(c.active(owner) == null, "Веќе имаш активна првична согласност.");
        var r = d.requestId() == null
                ? hub.submit(c, new Hub.Form(form), mentor, true, true)
                : c.own(d.requestId());
        allow(mentor.equals(r.mentorId));
        r.areaId = Long.valueOf(a.get("area"));
        r.title = title(a);
        r.description = a.get("idea");
        r.objective = a.getOrDefault("objective", "");
        r.tech = a.get("tech");
        r.outcome = a.getOrDefault("outcome", "");
        r.sourceTopicId = sourceTopic;
        r.motivation = a.get("motivation");
        r.experience = a.get("requirements");
        r.proposalKind = a.get("kind");
        r.proposalMonths = a.containsKey("time") ? Integer.valueOf(a.get("time")) : null;
        r.proposal =
                "Ментор · " + c.users.get(c.canonical(mentor)).name() + "\nИзвор · " +
                        (sourceTopic == null ? "Сопствена тема" :
                                sourceTopic + " · " + c.topics.get(sourceTopic).title) + "\nНеофицијален предлог\n\n" +
                        document(a, c, labels).stream()
                                .map(section -> section.heading() + "\n" + section.body())
                                .collect(java.util.stream.Collectors.joining("\n\n"));
        r.status = "SUBMITTED";
        r.submittedAt = LocalDateTime.now();
        if (r.id == null) {
            hub.persistProposal(r);
        }
        r.decided = null;
        r.feedback = null;
        r.reviewRevision++;
        hub.event(r, owner, d.requestId() == null ? "Поднесен предлог." : "Поднесена изменета верзија.", r.proposal);
        check(
                db.update(
                        "update thesis_drafts set request_id=?,answers=?::jsonb,updated=now(),revision=revision+1 where id=?"
                                + " and student_id=? and revision=?",
                        r.id,
                        encode(a),
                        id,
                        owner,
                        rev)
                        == 1,
                "Провери ја последната верзија.");
        return r.id;
    }
}
