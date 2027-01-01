package mk.thesishub.service;

import static mk.thesishub.service.Catalog.*;

import jakarta.persistence.EntityManager;
import jakarta.validation.*;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;

import mk.thesishub.model.*;
import mk.thesishub.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

@Service
public class Hub {
    private static final String STALE_REQUEST =
            "Барањето во меѓувреме е изменето. Прикажана е последната состојба.";
    private static final Set<String> ACTIONS_REQUIRING_ID = Set.of(
            "apply", "withdraw", "review", "correct", "accept", "reject",
            "confirmReady", "cancel", "resubmit", "publish", "archive", "user", "toggleUser", "toggleArea");

    @org.springframework.beans.factory.annotation.Value("${thesishub.sample-workflows:false}")
    boolean sampleWorkflows;

    @Autowired
    AccountRepo users;
    @Autowired
    StudentRepo students;
    @Autowired
    MentorRepo mentors;
    @Autowired
    TopicRepo topics;
    @Autowired
    AreaRepo areas;
    @Autowired
    SubmissionRepo requests;
    @Autowired
    BCryptPasswordEncoder encoder;
    @Autowired
    EntityManager em;
    @Autowired
    org.springframework.jdbc.core.JdbcTemplate db;
    @Autowired
    Validator validator;

    private <T> Map<Long, T> index(List<T> rows, Function<T, Long> key) {
        Map<Long, T> map = new TreeMap<>();
        rows.forEach(row -> map.put(key.apply(row), row));
        return map;
    }

    // A read model for the small local catalogue, rebuilt on each request.
    @Transactional(readOnly = true)
    public Catalog read(String principal) {
        Catalog c = new Catalog();
        c.sampleWorkflows = sampleWorkflows;
        Long actor = principal == null ? null : Long.valueOf(principal);
        String role = actor == null ? "" : db.queryForObject("select role from users where id=?", String.class, actor);
        boolean admin = "ADMIN".equals(role);
        boolean reviewer = "MENTOR".equals(role);
        c.users = index(db.query("""
                select id,first_name,last_name,active,role,created,
                       case when ? or id=? then email end
                from users where role='MENTOR' or id=? or ? or
                  (? and id in (select student_id from requests where mentor_id=?))
                """, (rs, i) -> {
            Account u = new Account();
            u.id = rs.getLong(1);
            u.firstName = rs.getString(2);
            u.lastName = rs.getString(3);
            u.active = rs.getBoolean(4);
            u.role = rs.getString(5);
            u.created = rs.getTimestamp(6).toLocalDateTime();
            u.email = rs.getString(7);
            return u;
        }, admin, actor, actor, admin, reviewer, actor), x -> x.id);
        c.students = actor == null ? Map.of() : index(admin ? students.findAll() :
                students.findAllById(c.users.keySet()), x -> x.id);
        c.mentors = index(mentors.findAll(), x -> x.id);
        c.areas = index(areas.findAll(), x -> x.id);
        c.topics = index(topics.findAll(), x -> x.id);
        c.requests = principal == null ? Map.of() : index(admin ? requests.findAll()
                : reviewer ? requests.findByMentorId(actor) : requests.findByStudentId(actor), x -> x.id);
        c.relevance = db.query("""
                select topic_id,mentor_id,relevance_reason from topic_mentor_relevance
                order by topic_id,mentor_id
                """, (rs, row) -> new Catalog.Relevance(rs.getLong(1), rs.getLong(2), rs.getString(3)));
        if (principal != null) {
            c.me = c.users.get(Long.valueOf(principal));
            allow(c.me != null && c.accountEnabled(c.me.id));
        }
        return c;
    }

    public static void check(boolean ok, String message) {
        if (!ok) {
            throw new IllegalArgumentException(message);
        }
    }

    record Mail(@NotBlank @Email @Size(max = 200) String email) {
    }

    private String email(Form f, Account u) {
        String value = f.required("email").toLowerCase(Locale.ROOT);
        check(validator.validate(new Mail(value)).isEmpty(), "Внеси валидна електронска адреса.");
        check(
                users.findByEmailIgnoreCase(value).filter(a -> !a.id.equals(u.id)).isEmpty(),
                "Адресата веќе се користи.");
        return value;
    }

    record Form(MultiValueMap<String, String> fields) {
        String get(String key) {
            String value = Objects.toString(fields.getFirst(key), "").strip();
            check(value.length() <= 3000, "Дозволени се до 3000 знаци по поле.");
            return value;
        }

        String required(String key) {
            String value = get(key);
            check(!value.isBlank(), "Пополнете ги сите задолжителни полиња.");
            return value;
        }

        Long area(Catalog c) {
            var a = need(c.areas.get(Long.valueOf(required("area"))));
            check(a.active, "Областа не е активна.");
            return a.id;
        }

        String password(boolean confirm) {
            String p = Objects.toString(fields.getFirst("password"), "");
            check(
                    !p.isBlank()
                            && p.length() >= 8
                            && p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
                    "Лозинката мора да содржи најмалку 8 знаци и најмногу 72 бајти.");
            check(!confirm || p.equals(fields.getFirst("confirm")), "Лозинките не се совпаѓаат.");
            return p;
        }
    }

    private void mentorFields(Catalog c, Mentor m, Form f) {
        var selected = f.fields.getOrDefault("areas", List.of());
        check(c.topics.values().stream().noneMatch(t -> m.id.equals(t.mentorId)
                        && (t.visible() || "DRAFT".equals(t.status)) && !selected.contains(t.areaId.toString())),
                "Прво премести ги или архивирај ги темите од оваа област.");
        m.degree = f.required("degree");
        m.areas.removeIf(a -> a.active);
        for (String key : f.fields.getOrDefault("areas", List.of())) {
            var a = need(c.areas.get(Long.valueOf(key)));
            allow(a.active);
            m.areas.add(a);
        }
        check(!m.areas.isEmpty(), "Избери академска област.");
    }

    private void names(Account u, Form f) {
        u.firstName = f.required("first");
        u.lastName = f.required("last");
    }

    private void create(Catalog c, Form f, boolean student) {
        Account u = new Account();
        names(u, f);
        u.email = email(f, u);
        u.active = true;
        u.role = student ? "STUDENT" : "MENTOR";
        u.created = LocalDateTime.now();
        u.passwordHash = encoder.encode(f.password(student));
        users.save(u);
        if (student) {
            Student s = new Student();
            s.id = u.id;
            s.program = f.required("program");
            s.studentIndex = f.required("index");
            check(s.studentIndex.matches("[0-9]{6}"), "Индексот треба да има шест цифри.");
            check(
                    db.queryForObject("select count(*) from students where student_index=?", Long.class,
                            s.studentIndex) == 0,
                    "Индексот е веќе регистриран.");
            students.save(s);
        } else {
            Mentor m = new Mentor();
            m.id = u.id;
            m.accepting = true;
            mentorFields(c, m, f);
            mentors.save(m);
        }
    }

    private void publication(Catalog c, Topic t) {
        check(c.options().stream().anyMatch(a -> a.id.equals(t.areaId))
                && c.mentors.get(c.id()).has(t.areaId), "Провери ја областа на профилот.");
        check(t.kind != null && RecommendationService.KINDS.contains(t.kind)
                        && java.util.stream.Stream.of(t.title, t.summary, t.description, t.objective, t.requirements, t.outcome,
                                t.tech)
                        .allMatch(v -> v != null && !v.isBlank() && v.length() <= 3000),
                "Пополнете ги сите полиња за објава.");
        check(t.difficulty != null && RecommendationService.LEVELS.contains(t.difficulty)
                        && t.estimatedMonths != null && t.estimatedMonths >= 1 && t.estimatedMonths <= 36,
                "Избери тежина и времетраење од 1 до 36 месеци.");
        check(t.tags().stream().distinct().count() == t.tags().size() && !t.tags().isEmpty() &&
                db.queryForList("select name from technologies where active", String.class)
                        .containsAll(t.tags()), "Провери ги технологиите пред објавување.");
    }

    private void publish(Topic t) {
        check("DRAFT".equals(t.status), "Темата не е нацрт.");
        t.status = "AVAILABLE";
        t.published = LocalDateTime.now();
    }

    private void topic(Catalog c, Form f, Long key, String action) {
        var t = key == null ? new Topic() : c.mine(key);
        if (key == null) {
            t.mentorId = c.id();
            t.status = "DRAFT";
        }
        String stale = "Темата во меѓувреме е изменета. Провери ја пред да продолжиш.";
        check(!"ARCHIVED".equals(t.status), stale);
        allow(t.editable());
        if (key != null) {
            check(Long.toString(t.version).equals(f.get("version")), stale);
        }

        if (action.equals("archive")) {
            String reason = c.pending(t.id) > 0 ? f.required("reason") : f.get("reason");
            t.status = "ARCHIVED";
            closeOthers(c, t.id, null, reason);
            return;
        }
        check(key == null || c.pending(key) == 0, "Темата има активни апликации.");
        if (!action.equals("publish")) {
            t.title = f.required("title");
            check(t.title.length() <= 250, "Насловот може да има до 250 знаци.");
            t.areaId = f.area(c);
            check(c.mentors.get(c.id()).has(t.areaId), "Избери област од профилот.");
            t.kind = f.required("kind");
            check(RecommendationService.KINDS.contains(t.kind), "Избери валиден тип на тема.");
            t.summary = f.required("summary");
            t.description = f.required("description");
            t.objective = f.required("objective");
            t.requirements = f.required("requirements");
            var selected = f.fields.getOrDefault("tech", List.of()).stream().distinct().toList();
            var known =
                    em.createNativeQuery("select name from technologies where active", String.class)
                            .getResultList();
            check(known.containsAll(selected), "Избери активни технологии од каталогот.");
            t.tech = String.join(", ", selected);
            check(!t.tech.isBlank() && t.tech.length() <= 3000, "Избери технологии.");
            if (t.visible() || action.equals("savePublish")) {
                f.required("difficulty");
                f.required("months");
            }
            if (!f.get("difficulty").isEmpty()) {
                t.difficulty = f.get("difficulty");
                check(RecommendationService.LEVELS.contains(t.difficulty), "Провери го нивото.");
            }
            if (!f.get("months").isEmpty()) {
                check(f.get("months").matches("[1-9]|[12][0-9]|3[0-6]"), "Внеси 1–36 месеци.");
                t.estimatedMonths = Integer.valueOf(f.get("months"));
            }
            t.outcome = f.required("outcome");
        }
        if (action.equals("publish") || action.equals("savePublish")) {
            check(c.areas.get(t.areaId).active, "Избери активна област.");
            check(c.mentors.get(c.id()).has(t.areaId), "Прво додади ја областа на профилот.");
            publication(c, t);
            publish(t);
        }
        if (action.equals("save") && t.visible()) {
            publication(c, t);
        }
        topics.save(t);
    }

    public Submission submit(Catalog c, Form f, Long key, boolean custom) {
        return submit(c, f, key, custom, false);
    }

    Submission submit(Catalog c, Form f, Long key, boolean custom, boolean preliminary) {
        allow(c.role("STUDENT"));
        check(c.active(c.id()) == null, "Веќе имаш договорена тема.");
        Submission r = new Submission();
        r.studentId = c.id();
        r.status = "SUBMITTED";
        r.submittedAt = LocalDateTime.now();
        r.proposal = "";
        r.created = LocalDateTime.now();
        r.note = f.get("note");
        if (custom) {
            allow(preliminary);
            r.kind = "CUSTOM_PROPOSAL";
            r.mentorId = need(c.mentors.get(key)).id;
            r.title = f.required("title");
            r.areaId = f.area(c);
            r.description = f.required("description");
            r.objective = f.get("objective");
            r.tech = f.get("tech");
            r.outcome = f.get("outcome");
            check(
                    c.inbox().stream()
                            .noneMatch(
                                    x -> x.inProgress() && key.equals(x.mentorId) && r.title.equalsIgnoreCase(x.title)),
                    "Овој предлог е веќе испратен.");
        } else {
            Topic t = need(c.topics.get(key));
            check(c.canApply(t), c.denial(t));
            r.kind = "TOPIC_APPLICATION";
            r.topicId = key;
            r.mentorId = t.mentorId;
            allow(Collections.disjoint(f.fields.keySet(),
                    Set.of("mentor", "mentorId", "title", "topicId", "sourceTopicId", "studentId", "kind", "area",
                            "student", "areaId", "topic")));
            r.title = t.title;
            r.areaId = t.areaId;
            application(c, r, t, f);
        }
        check(c.open(r.mentorId), "Менторот не прифаќа нови барања.");
        if (!custom) {
            requests.save(r);
        }
        if (!custom) {
            event(r, c.id(), "Поднесена апликација.", r.proposal);
        }
        return r;
    }

    private void application(Catalog c, Submission r, Topic t, Form f) {
        r.motivation = f.required("motivation");
        r.experience = f.required("experience");
        r.note = f.get("note");
        r.reviewRevision++;
        r.proposal = String.join("\n", "Апликација за објавена тема №" + t.id, t.title,
                "Ментор · " + c.users.get(c.canonical(t.mentorId)).name(), t.description, t.objective, t.requirements,
                Objects.toString(t.tech, ""), t.outcome, "Мотивација", r.motivation, "Предзнаења", r.experience, r.note,
                "Ова не е официјална пријава на дипломска работа.");
    }

    private void available(Topic t) {
        check("AVAILABLE".equals(t.status), "Оваа тема повеќе не е достапна.");
    }

    private void closeOthers(Catalog c, Long topic, Long student, String reason) {
        for (var x : c.requests.values()) {
            if (x.inProgress() && ((topic != null && topic.equals(x.topicId)) || x.studentId.equals(student))) {
                x.status = "CLOSED";
                x.decided = LocalDateTime.now();
                x.closed = x.decided;
                x.feedback = student == null ? "Темата е архивирана. " + reason : x.studentId.equals(student)
                        ? "Постигната е друга првична согласност." : "Темата е доделена на друг студент.";
                x.reviewRevision++;
                event(x, c.id(), x.feedback, x.proposal);
            }
        }
    }

    void persistProposal(Submission proposal) {
        requests.save(proposal);
    }

    public void event(Submission request, Long actor, String message, String snapshot) {
        em.createNativeQuery("""
                        insert into proposal_events(request_id,actor_id,status,message,snapshot)
                        values(:id,:actor,:status,:message,:snapshot)
                        """)
                .setParameter("id", request.id)
                .setParameter("actor", actor)
                .setParameter("status", request.status)
                .setParameter("message", message)
                .setParameter("snapshot", snapshot)
                .executeUpdate();
    }

    private void review(Catalog c, Submission r, String action, Form f) {
        // Only the other party's confirmation can intervene on an active agreement.
        if ("confirmReady".equals(action)) {
            check("ACTIVE".equals(r.agreement), "Согласноста не е активна.");
            boolean student = c.role("STUDENT");
            check((student ? r.studentConfirmedAt : r.mentorConfirmedAt) == null,
                    "Веќе ја потврди подготвеноста.");
            boolean otherReady = (student ? r.mentorConfirmedAt : r.studentConfirmedAt) != null;
            String revision = f.get("reviewRevision");
            check(Integer.toString(r.reviewRevision).equals(revision)
                            || (otherReady && Integer.toString(r.reviewRevision - 1).equals(revision)),
                    STALE_REQUEST);
            var now = LocalDateTime.now();
            if (student) {
                r.studentConfirmedAt = now;
            } else {
                r.mentorConfirmedAt = now;
            }
            if (otherReady) {
                r.agreement = "COMPLETED";
                r.closed = now;
            }
            r.reviewRevision++;
            event(r, c.id(), (student ? "Студентот" : "Менторот") + " потврди подготвеност."
                    + (otherReady ? " Завршена прелиминарна согласност." : ""), r.proposal);
            return;
        }
        check(Integer.toString(r.reviewRevision).equals(f.get("reviewRevision")),
                STALE_REQUEST);
        String message = f.get("feedback");
        switch (action) {
            case "resubmit" -> {
                allow(!f.fields.containsKey("mentor") && !f.fields.containsKey("mentorId") &&
                        !f.fields.containsKey("topicId"));
                allow("REVISION_REQUESTED".equals(r.status) && "TOPIC_APPLICATION".equals(r.kind));
                Topic t = need(c.topics.get(r.topicId));
                available(t);
                application(c, r, t, f);
                r.status = "SUBMITTED";
                r.submittedAt = LocalDateTime.now();
                r.feedback = null;
                r.decided = null;
                event(r, c.id(), "Изменета апликација.", r.proposal);
                return;
            }
            case "review" -> {
                check("SUBMITTED".equals(r.status), "Предлогот веќе е отворен за разгледување.");
                r.status = "UNDER_REVIEW";
            }
            case "withdraw" -> {
                check(r.inProgress(), "Предлогот е завршен.");
                r.status = "WITHDRAWN";
                message = "Студентот го повлече барањето.";
                r.feedback = message;
            }
            case "correct", "reject", "accept" -> {
                check("UNDER_REVIEW".equals(r.status), "Прво започни со разгледување.");
                check(action.equals("accept") || !message.isBlank(), "Внеси образложение.");
                if (action.equals("accept")) {
                    check(c.active(r.studentId) == null, "Студентот веќе има активна првична согласност.");
                    r.status = "ACCEPTED";
                    r.agreement = "ACTIVE";
                    if ("TOPIC_APPLICATION".equals(r.kind)) {
                        Topic t = c.mine(r.topicId);
                        available(t);
                        t.status = "ASSIGNED";
                    }
                    closeOthers(c, "TOPIC_APPLICATION".equals(r.kind) ? r.topicId : null, r.studentId, "");
                } else {
                    r.status = action.equals("correct") ? "REVISION_REQUESTED" : "REJECTED";
                }
                r.feedback = message;
            }
            case "cancel" -> {
                check("ACTIVE".equals(r.agreement), "Согласноста не е активна.");
                r.agreement = "CANCELLED";
                r.closed = LocalDateTime.now();
                message = "Откажана согласност · " + f.required("feedback");
                if ("TOPIC_APPLICATION".equals(r.kind)) {
                    Topic t = need(c.topics.get(r.topicId));
                    allow(t.mentorId.equals(r.mentorId) && "ASSIGNED".equals(t.status));
                    t.status = "AVAILABLE";
                }
            }
            default -> allow(false);
        }
        if (!action.equals("review") && !action.equals("cancel")) {
            r.decided = LocalDateTime.now();
        }
        r.reviewRevision++;
        event(r, c.id(), message.isBlank() ? DraftService.describe(r.status) : message, r.proposal);
    }

    protected void loadConflicts(Catalog c, Long key) {
        var candidate = c.own(key);
        c.requests = new TreeMap<>(c.requests);
        requests.findByStudentId(candidate.studentId).forEach(r -> c.requests.put(r.id, r));
    }

    // Serialize short writes across sessions before reading the current state.
    @Transactional
    public String write(
            String principal, String action, Long key, MultiValueMap<String, String> fields) {
        em.createNativeQuery("select 1 from pg_advisory_xact_lock(233033)").getSingleResult();
        Catalog c = read(principal);
        // Conflict closure must also see competing students and other reviewers.
        if ("accept".equals(action) && key != null && c.role("MENTOR")) {
            loadConflicts(c, key);
        }
        if (Set.of("profile", "password").contains(action)) {
            c.me = users.findById(c.id()).orElseThrow();
        }
        Form f = new Form(fields);
        if (action.equals("register")) {
            allow(c.me == null);
            create(c, f, true);
            return "/login";
        }
        allow(c.me != null);
        if (ACTIONS_REQUIRING_ID.contains(action)) {
            check(key != null && key > 0, "Недостига валиден идентификатор на записот.");
        }
        switch (action) {
            case "password" -> {
                check(
                        encoder.matches(fields.getFirst("current"), c.me.passwordHash),
                        "Тековната лозинка е неточна.");
                c.me.passwordHash = encoder.encode(f.password(true));
            }
            case "profile" -> {
                names(c.me, f);
                if (c.role("STUDENT")) {
                    var s = c.students.get(c.id());
                    s.program = f.required("program");
                    s.interests = f.get("interests");
                } else if (c.role("MENTOR")) {
                    var m = c.mentors.get(c.id());
                    mentorFields(c, m, f);
                    m.bio = f.get("bio");
                    m.contact = f.get("contact");
                    check(
                            m.contact.isEmpty() || validator.validate(new Mail(m.contact)).isEmpty(),
                            "Невалидна контактна адреса.");
                    m.accepting = fields.containsKey("accepting");
                }
            }
            case "apply" -> {
                allow(c.role("STUDENT"));
                var submitted = submit(c, f, key, false);
                return "/student/requests/" + submitted.id;
            }
            case "withdraw", "review", "correct", "accept", "reject", "confirmReady", "cancel", "resubmit" -> {
                allow(action.equals("confirmReady") || action.equals("cancel") ||
                        c.role(Set.of("withdraw", "resubmit").contains(action) ? "STUDENT" : "MENTOR"));
                review(c, c.own(key), action, f);
                return c.base() + "/requests/" + key;
            }
            case "linkProfile" -> {
                allow(c.role("ADMIN") && key != null);
                Mentor account = need(c.mentors.get(key));
                Mentor profile = need(c.mentors.get(Long.valueOf(f.required("profile"))));
                allow(!account.sample && account.source == null && profile.source != null && account.profileId == null);
                account.profileId = profile.id;
                return "/admin/users/" + key;
            }
            case "save", "savePublish", "publish", "archive" -> {
                allow(c.role("MENTOR"));
                topic(c, f, key, action);
                return "/mentor/topics";
            }
            case "newMentor", "user", "toggleUser" -> {
                allow(c.role("ADMIN"));
                if (action.equals("newMentor")) {
                    create(c, f, false);
                } else {
                    var u = need(users.findById(key).orElse(null));
                    allow(u.email != null);
                    if (action.equals("user")) {
                        names(u, f);
                        u.email = email(f, u);
                    } else {
                        allow(!key.equals(c.id()));
                        check(!c.busy(key), "Прво обработете ги барањата и активните договори.");
                        u.active = !u.active;
                    }
                }
                return "/admin/users";
            }
            case "area", "toggleArea" -> {
                allow(c.role("ADMIN"));
                if (action.equals("toggleArea")) {
                    var a = need(c.areas.get(key));
                    check(!a.active || (c.topics.values().stream().noneMatch(t -> a.id.equals(t.areaId))
                                    && c.mentors.values().stream().noneMatch(m -> m.has(a.id))
                                    && c.requests.values().stream()
                                    .noneMatch(r -> a.id.equals(r.areaId) && (r.inProgress() || r.reserves()))
                                    && !db.queryForObject("select exists(select from thesis_drafts where answers->>'area'=?)",
                                    Boolean.class, a.id.toString())),
                            "Областа се користи во каталогот.");
                    a.active = !a.active;
                } else {
                    var a = key == null ? new Area() : need(c.areas.get(key));
                    if (key == null) {
                        a.active = true;
                    }
                    a.name = f.required("name");
                    a.description = f.get("description");
                    check(
                            c.areas.values().stream().noneMatch(x -> x != a && x.name.equalsIgnoreCase(a.name)),
                            "Областа веќе постои.");
                    areas.save(a);
                }
                return "/admin/areas";
            }
            default -> allow(false);
        }
        return c.base() + "/profile";
    }
}
