package mk.thesishub.web;

import static mk.thesishub.service.Catalog.*;

import jakarta.servlet.http.HttpServletRequest;

import java.security.Principal;
import java.util.*;
import java.util.stream.Stream;

import mk.thesishub.model.*;
import mk.thesishub.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class Pages {
    @org.springframework.beans.factory.annotation.Autowired
    mk.thesishub.service.DraftService drafts;

    @org.springframework.beans.factory.annotation.Autowired
    mk.thesishub.service.RecommendationService engine;

    private final Hub hub;

    @ModelAttribute("path")
    String path(HttpServletRequest req) {
        return req.getRequestURI();
    }

    public Pages(Hub hub) {
        this.hub = hub;
    }

    @ModelAttribute("c")
    Catalog catalog(Principal p) {
        return hub.read(p == null ? null : p.getName());
    }

    @ModelAttribute("labels")
    Map<String, String> labels() {
        Map<String, String> l = new LinkedHashMap<>();
        for (String entry :
                ("STUDENT Студент|MENTOR Ментор|ADMIN Администратор|PRACTICAL Практична|RESEARCH"
                        + " Истражувачка|THEORETICAL Теоретска|BEGINNER Почетно|INTERMEDIATE Средно|ADVANCED"
                        + " Напредно|ANY Без претпочитање|MIXED Комбинирана|DRAFT Нацрт|AVAILABLE"
                        + " Нерезервирана|ASSIGNED Доделена|ARCHIVED Архивирана|TOPIC_APPLICATION Апликација за"
                        + " објавена тема|CUSTOM_PROPOSAL Сопствен предлог|PENDING Поднесено|ACCEPTED"
                        + " Прифатено|REJECTED Одбиено|WITHDRAWN Повлечено|CLOSED Затворено|ACTIVE"
                        + " Активна|COMPLETED Завршена|CANCELLED Откажана")
                        .split("\\|")) {
            var parts = entry.split(" ", 2);
            l.put(parts[0], parts[1]);
        }
        l.put("SUBMITTED", "Поднесено");
        l.put("UNDER_REVIEW", "Во разгледување");
        l.put("REVISION_REQUESTED", "За корекција");
        l.put("IDEA", "Илустративна идеја на ThesisHub");
        l.put("OFFICIAL", "Официјално објавена тема");
        return l;
    }

    static final Map<String, String> TITLES = Map.ofEntries(
            Map.entry("about", "За платформата"), Map.entry("login", "Најава"),
            Map.entry("register", "Регистрација"), Map.entry("topics", "Дипломски теми"),
            Map.entry("detail", "Дипломска тема"), Map.entry("compare", "Споредба на теми"),
            Map.entry("apply", "Аплицирање за тема"), Map.entry("mentors", "Ментори"),
            Map.entry("mentor", "Профил на ментор"), Map.entry("match", "Thesis Match"),
            Map.entry("results", "Препораки од Thesis Match"), Map.entry("builder", "Thesis Builder"),
            Map.entry("draft", "Подготовка на предлог"), Map.entry("drafts", "Нацрти"),
            Map.entry("proposal-start", "Избор на тема и ментор"),
            Map.entry("proposal-review", "Предлог"), Map.entry("dashboard", "Контролна табла"),
            Map.entry("requests", "Барања"), Map.entry("manage", "Мои теми"),
            Map.entry("edit", "Уредување тема"), Map.entry("agreements", "Првични согласности"),
            Map.entry("profile", "Мој профил"), Map.entry("users", "Корисници"),
            Map.entry("account", "Корисничка сметка"), Map.entry("user", "Уредување сметка"),
            Map.entry("newMentor", "Нова менторска сметка"), Map.entry("areas", "Академски области"),
            Map.entry("technologies", "Технологии"), Map.entry("academic-admin", "Академски каталог"));

    @ModelAttribute("titles")
    Map<String, String> titles() {
        return TITLES;
    }

    private String view(Model model, String page) {
        model.addAttribute("page", page);
        return "layout";
    }

    @GetMapping({"/", "/about", "/login", "/register", "/dashboard"})
    String basic(HttpServletRequest req, Model model, @ModelAttribute("c") Catalog c) {
        String path = req.getRequestURI();
        if (path.equals("/dashboard")
                || c.me != null && (path.equals("/register") || path.equals("/login"))) {
            return "redirect:" + c.base() + "/dashboard";
        }
        var shown = c.published().stream().filter(t -> t.idea() || t.official() || c.accepting(t)).toList();
        model.addAttribute("latest", shown.stream().limit(4).toList());
        if (path.equals("/")) {
            // The form is far down the page: its session must exist before the response starts streaming.
            if (req.getAttribute("_csrf") instanceof CsrfToken token) {
                token.getToken();
            }
            // The book starts with the newest topics and always includes some that accept applications.
            model.addAttribute("bookTopics",
                    Stream.of(shown.stream().limit(4), shown.stream().filter(c::accepting).limit(4),
                            shown.stream()).flatMap(x -> x).distinct().limit(8).toList());
            model.addAttribute("subjects", drafts.subjects(c));
            model.addAttribute("techNames", drafts.tools().values().stream().flatMap(List::stream).toList());
        }
        return view(model, path.equals("/") ? "home" : path.substring(1));
    }

    private boolean matches(String filter, Object value) {
        return filter.isBlank() || filter.equals(String.valueOf(value));
    }

    private <T> void paginate(List<T> rows, int size, Map<String, String> params, Model model) {
        int pages = Math.max(1, (rows.size() + size - 1) / size);
        int n = 1;
        try {
            n = Math.max(1, Math.min(pages, Integer.parseInt(params.getOrDefault("p", "1"))));
        } catch (NumberFormatException ignored) {
        }
        var url = UriComponentsBuilder.newInstance();
        params.forEach(
                (k, v) -> {
                    if (!k.equals("p") && k.matches("[a-z]+")) {
                        url.queryParam(k, "{" + k + "}");
                    }
                });
        model.addAttribute(
                "query", url.queryParam("p", "").encode().buildAndExpand(params).toUriString());
        model.addAttribute("pages", pages);
        model.addAttribute("num", n);
        model.addAttribute("total", rows.size());
        model.addAttribute("rows", rows.stream().skip((long) (n - 1) * size).limit(size).toList());
    }

    @GetMapping({"/topics", "/mentors", "/admin/users"})
    String search(
            @RequestParam Map<String, String> params,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String area,
            @RequestParam(defaultValue = "") String mentor,
            @RequestParam(defaultValue = "") String kind,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String sort,
            HttpServletRequest req,
            Model model,
            @ModelAttribute("c") Catalog c) {
        var term = q.strip().toLowerCase(Locale.ROOT);
        String path = req.getRequestURI();
        if (path.equals("/topics")) {
            var list = new ArrayList<>(c.published());
            list.removeIf(
                    t ->
                            !matches(area, t.areaId)
                                    || !matches(mentor, c.canonical(t.mentorId))
                                    || ("AVAILABLE".equals(status) && !c.accepting(t))
                                    || !matches(kind, t.kind)
                                    || !matches(status, t.status)
                                    || !matches(params.getOrDefault("level", ""), t.difficulty)
                                    || !params.getOrDefault("tech", "").isBlank()
                                    && t.tags().stream().noneMatch(params.get("tech")::equalsIgnoreCase)
                                    || !(t.title
                                    + " "
                                    + t.summary
                                    + " "
                                    + t.description
                                    + " "
                                    + t.tech
                                    + " "
                                    + (t.mentorId == null ? "" : c.users.get(c.canonical(t.mentorId)).name()))
                                    .toLowerCase(Locale.ROOT)
                                    .contains(term));
            String subject = params.getOrDefault("subject", "");
            if (!subject.isBlank()) {
                var ids = drafts.subjectTopics(subject);
                list.removeIf(t -> !ids.contains(t.id));
            }
            var subjects = drafts.subjects(c);
            model.addAttribute("subjects", subjects);
            model.addAttribute("chips", chips(params, c, subjects));
            if (sort.equals("old")) {
                Collections.reverse(list);
            }
            if (sort.equals("az")) {
                list.sort(
                        Comparator.comparing(
                                t -> t.title, java.text.Collator.getInstance(Locale.forLanguageTag("mk"))));
            }
            paginate(list, 9, params, model);
            return view(model, "topics");
        }
        if (path.equals("/mentors")) {
            boolean demo = c.sampleWorkflows && "demo".equals(params.get("mode"));
            model.addAttribute("demo", demo);
            paginate(
                    c.directory().stream()
                            .filter(m -> demo == m.sample)
                            .filter(
                                    m ->
                                            engine.academicText(c, m).toLowerCase(Locale.ROOT).contains(term)
                                                    && (area.isEmpty() ||
                                                    m.areas.stream().anyMatch(a -> matches(area, a.id)))
                                                    && (status.isEmpty()
                                                    || matches(status, c.open(c.recipient(m.id)))))
                            .toList(),
                    6,
                    params,
                    model);
            return view(model, "mentors");
        }
        paginate(
                c.users.values().stream()
                        .filter(
                                u ->
                                        u.email != null
                                                && matches(kind, u.role)
                                                && matches(status, u.active)
                                                && (u.name() + " " + u.email).toLowerCase(Locale.ROOT).contains(term))
                        .toList(),
                12,
                params,
                model);
        return view(model, "users");
    }

    // Every active filter becomes a link that leaves the others unchanged.
    private Map<String, String> chips(
            Map<String, String> params, Catalog c, List<DraftService.Subject> subjects) {
        var chips = new LinkedHashMap<String, String>();
        for (String key : List.of("q", "area", "status", "level", "kind", "tech", "mentor", "subject")) {
            String value = params.getOrDefault(key, "").strip();
            if (value.isEmpty()) {
                continue;
            }
            Long id = value.matches("[1-9][0-9]{0,17}") ? Long.valueOf(value) : null;
            String text = switch (key) {
                case "area" -> id != null && c.areas.containsKey(id) ? c.areas.get(id).name : null;
                case "mentor" -> id != null && c.users.containsKey(id) ? c.users.get(id).name() : null;
                case "subject" -> subjects.stream().filter(x -> x.code().equals(value)).map(x -> x.name()).findFirst()
                        .orElse(null);
                case "status" -> value.equals("AVAILABLE") ? "Примаат апликации" : labels().get(value);
                case "level", "kind" -> labels().get(value);
                case "tech" -> "Технологија: " + value;
                default -> "„" + value + "“";
            };
            var rest = UriComponentsBuilder.fromPath("/topics");
            params.forEach((k, v) -> {
                if (!k.equals(key) && !k.equals("p") && !v.isBlank() && k.matches("[a-z]+")) {
                    rest.queryParam(k, "{" + k + "}");
                }
            });
            chips.put(Objects.toString(text, "Непознат филтер"), rest.encode().buildAndExpand(params).toUriString());
        }
        return chips;
    }

    @GetMapping("/topics/compare")
    String compare(
            @RequestParam(defaultValue = "") List<String> ids,
            Model model,
            @ModelAttribute("c") Catalog c) {
        var selection =
                ids.stream().flatMap(v -> Arrays.stream(v.split(",")))
                        .filter(v -> v.matches("[1-9][0-9]{0,17}")).map(Long::valueOf)
                        .distinct()
                        .map(c.topics::get)
                        .filter(Objects::nonNull)
                        .filter(c::publicTopic)
                        .limit(3)
                        .toList();
        model.addAttribute("selection", selection);
        return view(model, "compare");
    }

    @GetMapping({"/topics/{id}", "/student/topics/{id}/apply", "/mentor/topics/{id}"})
    String detail(
            @PathVariable Long id, Model model, HttpServletRequest req, @ModelAttribute("c") Catalog c) {
        var t = need(c.topics.get(id));
        if (req.getRequestURI().startsWith("/mentor/")) {
            c.mine(id);
        } else if (req.getRequestURI().endsWith("/apply")) {
            need(c.publicTopic(t) && "AVAILABLE".equals(t.status) && c.open(t.mentorId) ? t : null);
        } else {
            need(c.publicTopic(t) ? t : null);
        }
        var related = engine.topicMentors(c, t);
        model.addAttribute("suggestions", related.stream().limit(3).toList());
        model.addAttribute("relatedCount", related.size());
        model.addAttribute("t", t);
        if (t.mentorId != null) {
            model.addAttribute("m", c.mentors.get(t.mentorId));
        }
        if (c.me == null || c.role("STUDENT")) {
            var prefs = draftPreferences(req, c);

            if (!prefs.isEmpty()) {
                model.addAttribute("score", engine.score(prefs, t));
            }
        }
        return view(model, req.getRequestURI().endsWith("/apply") ? "apply" : "detail");
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> draftPreferences(HttpServletRequest req, Catalog catalog) {
        var session = req.getSession(false);
        if (session != null && session.getAttribute("match") instanceof Map<?, ?> preferences) {
            return (Map<String, String>) preferences;
        }
        return drafts.preferences(catalog.id());
    }

    @GetMapping({"/mentors/{id}", "/student/mentors/{id}/propose"})
    String mentor(
            @PathVariable Long id, Model model, HttpServletRequest req, @ModelAttribute("c") Catalog c) {
        var m = need(c.mentors.get(id));
        need(m.source != null || c.accountEnabled(id) ? m : null);
        if (req.getRequestURI().endsWith("/propose")) {
            allow(m.source == null);
            return "redirect:/thesis-builder/select-topic?mentor=" + id;
        }
        if (m.profileId != null) {
            return "redirect:/mentors/" + m.profileId;
        }
        model.addAttribute("academic", m.academic);
        model.addAttribute("relatedIdeas", c.mentorLinks(m.id));
        model.addAttribute("m", m);
        model.addAttribute(
                "published",
                c.published().stream().filter(t -> id.equals(t.mentorId) || c.recipient(id).equals(t.mentorId))
                        .toList());
        return view(model, "mentor");
    }

    @GetMapping({
            "/student/dashboard",
            "/mentor/dashboard",
            "/admin/dashboard",
            "/student/requests",
            "/mentor/requests",
            "/mentor/topics",
            "/mentor/agreements"
    })
    String work(
            HttpServletRequest req,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String kind,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long area,
            Model model,
            @ModelAttribute("c") Catalog c) {
        var inbox = c.inbox();
        if (req.getRequestURI().endsWith("/requests")) {
            model.addAttribute("versions", drafts.submissionCounts(c));
        }
        var query = q.strip().toLowerCase(Locale.ROOT);
        if (c.role("STUDENT")) {
            var saved = drafts.list(c.id()).stream().filter(d -> d.requestId() == null).toList();
            model.addAttribute("latest", saved.stream().findFirst().orElse(null));
            model.addAttribute("saved", saved.stream()
                    .filter(d -> d.name().toLowerCase(Locale.ROOT).contains(query)).toList());
            if (req.getRequestURI().endsWith("/dashboard")) {
                // One proposal leads the page: the agreement, then what is in progress, then the last outcome.
                var lead = Optional.ofNullable(c.active(c.id()))
                        .or(() -> inbox.stream().filter(Submission::inProgress)
                                .min(Comparator.comparing(r -> !"REVISION_REQUESTED".equals(r.status))))
                        .or(() -> saved.isEmpty() ? inbox.stream().findFirst() : Optional.empty())
                        .orElse(null);
                model.addAttribute("lead", lead);
                if (lead != null) {
                    model.addAttribute("events", newestFirst(lead.id).stream().limit(3).toList());
                }
            }
        }
        var own =
                c.topics.values().stream()
                        .filter(t -> c.id().equals(t.mentorId))
                        .sorted(Comparator.comparing((Topic t) -> t.id).reversed())
                        .toList();
        var stats = new LinkedHashMap<String, Long>();
        if (c.role("ADMIN")) {
            stats.put("Студенти", (long) c.students.size());
            stats.put("Активни ментори", c.mentors.keySet().stream().filter(c::accountEnabled).count());
            stats.put("Нерезервирани објави", c.origins("AVAILABLE"));
            stats.put("Примаат апликации", c.count(null, null));
        }
        if (c.role("MENTOR")) {
            stats.put("Примени предлози", (long) inbox.size());
            stats.put("Прифатени", inbox.stream().filter(Submission::reserves).count());
            stats.put("Нерезервирани објави", own.stream().filter(t -> "AVAILABLE".equals(t.status)).count());
            stats.put("Примаат апликации", c.count(c.id(), null));
            stats.put("Архивирани теми", own.stream().filter(t -> t.status.equals("ARCHIVED")).count());
        }
        stats.put("Во разгледување", inbox.stream().filter(r -> "UNDER_REVIEW".equals(r.status)).count());
        stats.put("Поднесени", inbox.stream().filter(r -> "SUBMITTED".equals(r.status)).count());
        stats.put("За корекција", inbox.stream().filter(r -> "REVISION_REQUESTED".equals(r.status)).count());
        if (c.role("STUDENT")) {
            stats.put("Прифатени", inbox.stream().filter(Submission::reserves).count());
            stats.put("Одбиени", inbox.stream().filter(r -> r.status.equals("REJECTED")).count());
        } else {
            stats.put(
                    "Активни договори", inbox.stream().filter(r -> "ACTIVE".equals(r.agreement)).count());
        }
        stats.put("Завршени согласности", inbox.stream().filter(r -> "COMPLETED".equals(r.agreement)).count());
        model.addAttribute("stats", stats);
        model.addAttribute("active", c.active(c.id()));
        String path = req.getRequestURI();
        boolean dash = path.endsWith("/dashboard");
        model.addAttribute("own", dash ? own.stream().limit(3).toList() : own);
        model.addAttribute(
                "inbox",
                inbox.stream()
                        .filter(
                                r ->
                                        dash
                                                ? (!c.role("MENTOR") || r.inProgress())
                                                : path.endsWith("/agreements")
                                                ? r.agreement != null && r.inQueue(status)
                                                : matches(kind, r.kind)
                                                && (area == null || area.equals(r.areaId)
                                                || r.topicId != null && area.equals(c.topics.get(r.topicId).areaId))
                                                && (c.title(r) + " " + c.users.get(
                                                c.role("MENTOR") ? r.studentId : r.mentorId).name())
                                                .toLowerCase(Locale.ROOT).contains(query)
                                                && r.inQueue(status))
                        .limit(dash ? 5 : Long.MAX_VALUE)
                        .toList());
        return view(
                model,
                dash
                        ? "dashboard"
                        : path.endsWith("/topics") ? "manage" : path.substring(path.lastIndexOf('/') + 1));
    }

    private List<Map<String, Object>> newestFirst(Long request) {
        var events = drafts.history(request);
        Collections.reverse(events);
        return events;
    }

    @GetMapping({"/student/requests/{id}", "/mentor/requests/{id}"})
    String request(@PathVariable Long id, Model model, @ModelAttribute("c") Catalog c) {
        var r = c.own(id);
        model.addAttribute("r", r);
        model.addAttribute("events", newestFirst(id));
        model.addAttribute("sections", Proposal.read(r));
        if (c.role("STUDENT")) {
            model.addAttribute("linkedDraft", drafts.forRequest(c.id(), id));
        }
        return view(model, "proposal-review");
    }

    @GetMapping({"/student/requests/{id}/pdf", "/mentor/requests/{id}/pdf"})
    org.springframework.http.ResponseEntity<byte[]> proposalPdf(
            @PathVariable Long id, @ModelAttribute("c") Catalog c) throws java.io.IOException {
        var r = c.own(id);
        need(r.structured() ? r : null);
        String identity = c.users.get(r.studentId).name() + " · " + c.students.get(r.studentId).studentIndex
                + " · Ментор " + c.users.get(c.canonical(r.mentorId)).name();
        var sections = List.of(new Proposal.Section(1, r.title, r.proposal));
        return org.springframework.http.ResponseEntity.ok()
                .header("Content-Type", "application/pdf")
                .header("Content-Disposition", "attachment; filename=ThesisHub-proposal.pdf")
                .body(new ProposalPdf().render(identity, sections));
    }

    @PostMapping("/student/requests/{id}/copy")
    String copyProposal(@PathVariable Long id, @ModelAttribute("c") Catalog c) {
        var r = c.own(id);
        allow(c.role("STUDENT") && "CUSTOM_PROPOSAL".equals(r.kind)
                && (Set.of("REJECTED", "WITHDRAWN", "CLOSED").contains(r.status) || "CANCELLED".equals(r.agreement)));
        var old = drafts.forRequest(c.id(), id);
        var answers = new HashMap<String, String>();
        if (old != null) {
            answers.putAll(old.answers());
        }
        answers.put("title", r.title);
        answers.put("idea", r.description);
        answers.put("area", r.areaId.toString());
        answers.put("kind", Objects.toString(r.proposalKind, "MIXED"));
        answers.put("objective", r.objective);
        answers.put("outcome", r.outcome);
        if (r.tech != null) {
            answers.put("tech", r.tech);
        }
        answers.remove("sourceTopic");
        if (r.sourceTopicId != null) {
            answers.put("sourceTopic", r.sourceTopicId.toString());
        }
        answers.remove("mentor");
        var draft = new DraftService.Draft(UUID.randomUUID(), answers, 1,
                java.time.LocalDateTime.now(), 0, null);
        drafts.create(c.id(), draft);
        return "redirect:/thesis-builder/" + draft.id();
    }

    @GetMapping({"/mentor/topics/new", "/mentor/topics/{id}/edit"})
    String edit(
            @PathVariable(required = false) Long id, Model model, @ModelAttribute("c") Catalog c) {
        Topic t = id == null ? new Topic() : c.mine(id);
        allow(id == null || (t.editable() && c.pending(id) == 0));
        model.addAttribute("t", t);
        model
                .addAttribute("levels", engine.LEVELS)
                .addAttribute("tools", drafts.tools())
                .addAttribute("picked",
                        model.containsAttribute("oldTech") ? model.getAttribute("oldTech") : engine.split(t.tech));
        return view(model, "edit");
    }

    @GetMapping({"/admin/areas", "/admin/areas/{id}/edit"})
    String areas(
            @PathVariable(required = false) Long id, Model model, @ModelAttribute("c") Catalog c) {
        model.addAttribute("a", id == null ? new Area() : need(c.areas.get(id)));
        Map<Long, Long> counts = new HashMap<>();
        c.topics.values().forEach(t -> counts.merge(t.areaId, 1L, Long::sum));
        model.addAttribute("counts", counts);
        return view(model, "areas");
    }

    @GetMapping({
            "/admin/users/new",
            "/admin/users/{id}/edit",
            "/admin/users/{id}",
            "/admin/profile",
            "/student/profile",
            "/mentor/profile"
    })
    String profile(
            @PathVariable(required = false) Long id,
            HttpServletRequest req,
            Model model,
            @ModelAttribute("c") Catalog c) {
        var path = req.getRequestURI();
        var u = path.endsWith("/profile") ? c.me : id == null ? new Account() : need(c.users.get(id));
        allow(id == null || u.email != null);
        model.addAttribute("u", u);
        model.addAttribute("m", u.id == null ? new Mentor() : c.mentors.get(u.id));
        model.addAttribute("s", u.id == null ? null : c.students.get(u.id));
        return view(
                model,
                path.endsWith("/profile")
                        ? "profile"
                        : path.endsWith("/new") ? "newMentor" : path.endsWith("/edit") ? "user" : "account");
    }

    @PostMapping({"/register", "/student/**", "/mentor/**", "/admin/**", "/password"})
    String change(
            @RequestParam String action,
            @RequestParam(required = false) Long key,
            @RequestParam MultiValueMap<String, String> fields,
            Principal p,
            RedirectAttributes flash,
            HttpServletRequest req,
            @ModelAttribute("c") Catalog c) {
        try {
            String route = req.getRequestURI();
            String base = c.base();
            boolean detail = route.equals(base + "/requests/" + key);
            boolean valid = switch (action) {
                case "register" -> route.equals("/register") && key == null;
                case "password" -> route.equals("/password") && key == null;
                case "profile" -> route.equals(base + "/profile") && key == null;
                case "apply" -> route.equals("/student/topics/" + key + "/apply");
                case "confirmReady", "review", "correct", "reject", "accept", "resubmit" -> detail;
                case "cancel" -> detail || route.equals(base + "/agreements");
                case "withdraw" -> detail || route.equals("/student/requests") || route.equals("/student/dashboard");
                case "publish", "archive" -> route.equals("/mentor/topics") || route.equals("/mentor/dashboard");
                case "save", "savePublish" ->
                        route.equals(key == null ? "/mentor/topics/new" : "/mentor/topics/" + key + "/edit");
                case "linkProfile" -> route.equals("/admin/users/" + key);
                case "toggleUser" -> route.equals("/admin/users");
                case "newMentor" -> route.equals("/admin/users/new") && key == null;
                case "user" -> route.equals("/admin/users/" + key + "/edit");
                case "toggleArea" -> route.equals("/admin/areas");
                case "area" -> route.equals(key == null ? "/admin/areas" : "/admin/areas/" + key + "/edit");
                default -> false;
            };
            if (key == null && !valid) {
                throw new IllegalArgumentException("Недостига запис или дејството не е дозволено.");
            }
            allow(valid);
            String target = hub.write(p == null ? null : p.getName(), action, key, fields);
            flash.addFlashAttribute(
                    "success",
                    switch (action) {
                        case "register" -> "Сметката е креирана. Најави се.";
                        case "savePublish", "publish" -> "Темата е успешно објавена.";
                        case "apply" -> "Барањето е успешно поднесено.";
                        case "withdraw" -> "Барањето е успешно повлечено.";
                        default -> "Промените се успешно зачувани.";
                    });
            return "redirect:" + target;
        } catch (IllegalArgumentException | DataIntegrityViolationException e) {
            flash.addFlashAttribute(
                    "problem",
                    e instanceof IllegalArgumentException && !(e instanceof NumberFormatException)
                            ? e.getMessage()
                            : "Провери ги внесените податоци и обиди се повторно.");
            var values = new HashMap<>(fields.toSingleValueMap());
            values.keySet().retainAll(Set.of("title", "area", "kind", "summary", "description", "objective",
                    "requirements", "outcome", "months", "difficulty", "first", "last", "name", "email", "index",
                    "program",
                    "interests", "contact", "degree", "bio", "accepting", "feedback", "motivation", "experience",
                    "note"));
            flash.addFlashAttribute("old", values);
            flash.addFlashAttribute("oldTech", fields.getOrDefault("tech", List.of()));
            flash.addFlashAttribute("checkedAreas", fields.getOrDefault("areas", List.of()));
            String path = req.getRequestURI();
            return "redirect:"
                    + (path.equals("/password")
                    ? c.base() + "/profile"
                    : path.matches("/[a-zA-Z0-9/]+") ? stillOpen(c, action, key, path) : "/");
        }
    }

    // Another tab may have closed the form. Return to a page that can still show the message.
    private String stillOpen(Catalog c, String action, Long key, String path) {
        var topic = key == null ? null : c.topics.get(key);
        if (topic == null) {
            return path;
        }
        if (action.equals("apply") && !("AVAILABLE".equals(topic.status) && c.open(topic.mentorId))) {
            return c.publicTopic(topic) ? "/topics/" + key : "/topics";
        }
        if (Set.of("save", "savePublish").contains(action) && (!topic.editable() || c.pending(key) > 0)) {
            return "/mentor/topics";
        }
        return path;
    }
}
