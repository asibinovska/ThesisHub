package mk.thesishub.web;

import static mk.thesishub.service.Catalog.*;
import static mk.thesishub.service.Hub.check;
import static mk.thesishub.service.Proposal.*;
import static mk.thesishub.service.RecommendationService.*;

import jakarta.servlet.http.*;

import java.security.Principal;
import java.time.*;
import java.util.*;

import mk.thesishub.service.*;
import mk.thesishub.service.DraftService.Draft;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class GuideController {
    final Pages pages;
    final DraftService drafts;
    final RecommendationService engine;

    GuideController(Pages pages, DraftService drafts, RecommendationService engine) {
        this.pages = pages;
        this.drafts = drafts;
        this.engine = engine;
    }

    @ModelAttribute("c")
    Catalog common(Model m, Principal p, HttpServletRequest req) {
        Catalog c = pages.catalog(p);
        String path = req.getRequestURI();
        allow(path.startsWith("/admin/") ? c.role("ADMIN")
                : path.startsWith("/thesis-match") || c.me == null || c.role("STUDENT"));
        m.addAttribute("path", path)
                .addAttribute("labels", pages.labels())
                .addAttribute("titles", Pages.TITLES)
                .addAttribute("tools", drafts.tools())
                .addAttribute("kinds", KINDS)
                .addAttribute("levels", LEVELS)
                .addAttribute("steps", STEPS);
        return c;
    }

    String view(Model m, String page) {
        m.addAttribute("page", page);
        return "layout";
    }

    @SuppressWarnings("unchecked")
    Map<String, String> prefs(Catalog c, HttpSession s) {
        var a = (Map<String, String>) s.getAttribute("match");
        return a != null ? a : drafts.preferences(c.role("STUDENT") ? c.id() : null);
    }

    String login(HttpSession s, String path) {
        s.setAttribute("guideReturn", path);
        return "redirect:/login";
    }

    @GetMapping("/thesis-match")
    String match(
            Model m,
            @ModelAttribute("c") Catalog c,
            HttpSession s,
            @RequestParam(defaultValue = "false") boolean reset, @RequestParam(required = false) Long topic) {
        if (reset) {
            s.setAttribute("match", Map.of());
        }
        var a = reset ? new HashMap<String, String>() : prefs(c, s);
        m.addAttribute("focusTopic", topic).addAttribute("a", a)
                .addAttribute("chosen", split(a.get("area")))
                .addAttribute("picked", split(a.get("tech")));
        return view(m, "match");
    }

    @PostMapping("/thesis-match")
    String run(
            @RequestParam MultiValueMap<String, String> f,
            @ModelAttribute("c") Catalog c,
            HttpSession s,
            RedirectAttributes flash) {
        try {
            var areas = f.getOrDefault("area", List.of()).stream().distinct().toList();
            check(
                    areas.size() >= 1
                            && areas.size() <= 3
                            && c.topicAreas().stream().map(x -> x.id.toString()).toList().containsAll(areas),
                    "Избери од една до три активни области.");
            // The home page offers one technology, where an empty option means no experience yet.
            boolean none = f.containsKey("none") || List.of("").equals(f.get("tech"));
            var tech = f.getOrDefault("tech", List.of()).stream().filter(x -> !x.isBlank()).toList();
            check(
                    tech.isEmpty() == none
                            && drafts.tools().values().stream().flatMap(List::stream).toList().containsAll(tech),
                    "Избери технологии или означи дека немаш искуство.");
            var a = new HashMap<String, String>();
            a.put("area", String.join(",", areas));
            a.put("tech", String.join(",", tech));
            for (String key : List.of("kind", "time", "level")) {
                String value = Objects.toString(f.getFirst(key), "");
                check(
                        value.equals("ANY")
                                || (key.equals("kind")
                                ? KINDS
                                : key.equals("time") ? List.of("2", "4", "6", "FLEX") : LEVELS)
                                .contains(value),
                        "Одговори на сите прашања.");
                a.put(key, value);
            }
            s.setAttribute("match", a);
            String topic = Objects.toString(f.getFirst("topic"), "");
            return "redirect:/thesis-match/results" + (topic.matches("[1-9][0-9]{0,16}") ? "?topic=" + topic : "");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("problem", e.getMessage());
            return "redirect:/thesis-match";
        }
    }

    @GetMapping("/thesis-match/results")
    String results(Model m, @ModelAttribute("c") Catalog c, HttpSession s,
            @RequestParam(defaultValue = "false") boolean all, @RequestParam(required = false) Long topic) {
        var a = prefs(c, s);
        if (a.isEmpty()) {
            return "redirect:/thesis-match";
        }
        var ranked = engine.rank(c, a);
        var focus = topic == null ? null : c.topics.get(topic);
        m.addAttribute("a", a)
                .addAttribute("focus", focus != null && c.publicTopic(focus) ? engine.score(a, focus) : null)
                .addAttribute("chosen", split(a.get("area")))
                .addAttribute("totalMatches", ranked.size())
                .addAttribute("all", all)
                .addAttribute("ranked", all ? ranked : ranked.stream().limit(5).toList())
                .addAttribute("suggestions", engine.mentors(c, a));
        var topicMentors = new HashMap<Long, List<RecommendationService.Suggestion>>();
        for (var candidate : c.published()) {
            topicMentors.put(candidate.id, engine.topicMentors(c, candidate));
        }
        m.addAttribute("topicMentors", topicMentors);
        return view(m, "results");
    }

    @PostMapping("/thesis-match/clear")
    String clear(@ModelAttribute("c") Catalog c, HttpSession s) {
        allow(c.role("STUDENT"));
        drafts.remember(c.id(), Map.of());
        s.setAttribute("match", Map.of());
        return "redirect:/thesis-match";
    }

    @PostMapping("/thesis-match/save")
    String remember(@ModelAttribute("c") Catalog c, HttpSession s, RedirectAttributes flash) {
        if (c.me == null) {
            return login(s, "/thesis-match/results");
        }
        allow(c.role("STUDENT"));
        var a = prefs(c, s);
        if (a.isEmpty()) {
            return "redirect:/thesis-match";
        }
        drafts.remember(c.id(), a);
        flash.addFlashAttribute("success", "Интересите се зачувани во профилот.");
        return "redirect:/thesis-match/results";
    }

    @GetMapping("/admin/technologies")
    String tools(Model m) {
        m.addAttribute("items", drafts.technologies());
        return view(m, "technologies");
    }

    @PostMapping("/admin/technologies")
    String manage(
            @RequestParam String name,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "false") boolean toggle,
            RedirectAttributes flash) {
        try {
            drafts.manage(name.strip(), category.strip(), toggle);
            flash.addFlashAttribute("success", "Каталогот со технологии е ажуриран.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        return "redirect:/admin/technologies";
    }

    @GetMapping("/admin/catalog")
    String editCatalog(Model model) {
        return view(model, "academic-admin");
    }

    @PostMapping("/admin/catalog")
    String saveCatalog(@ModelAttribute("c") Catalog c, @RequestParam String type,
            @RequestParam Long key, @RequestParam Map<String, String> fields, RedirectAttributes flash) {
        try {
            if (type.equals("link") || type.equals("unlink")) {
                mk.thesishub.service.Hub.check(fields.getOrDefault("mentorId", "").matches("[1-9][0-9]{0,17}"),
                        "Избери академски профил.");
                drafts.editRelevance(c.id(), key, Long.valueOf(fields.get("mentorId")),
                        fields.getOrDefault("reason", ""), type.equals("unlink"));
            } else {
                drafts.editCatalog(c.id(), type, key, fields);
            }
            flash.addFlashAttribute("success", "Записот е ажуриран.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        return "redirect:/admin/catalog";
    }

    @GetMapping({"/student/drafts", "/thesis-builder"})
    String landing(
            Model m,
            @ModelAttribute("c") Catalog c,
            HttpSession s,
            HttpServletRequest req,
            @RequestParam(required = false) Long mentor) {
        var list = c.me == null ? new ArrayList<Draft>() : drafts.list(c.id());
        if (c.me == null && s.getAttribute("guestDraft") instanceof Draft g) {
            list.addFirst(g);
        }
        m.addAttribute("drafts", list)
                .addAttribute(
                        "latest", list.stream().filter(d -> d.requestId() == null).findFirst().orElse(null))
                .addAttribute("mentor", mentor)
                .addAttribute("fromMatch", !prefs(c, s).isEmpty());
        return view(m, req.getRequestURI().startsWith("/student") ? "drafts" : "builder");
    }

    @GetMapping({"/topics/{topic}/select-mentor", "/thesis-builder/select-topic"})
    String select(
            @PathVariable(required = false) Long topic,
            @RequestParam(required = false) Long mentor,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long area,
            @RequestParam(required = false) Integer page,
            Model model,
            @ModelAttribute("c") Catalog c) {
        var selected = topic == null ? null : need(c.topics.get(topic));
        if (selected != null) {
            need(c.publicTopic(selected) ? selected : null);
        }
        if (mentor != null) {
            allow(c.potential(mentor));
        }
        String query = q.strip().toLowerCase(Locale.ROOT);
        model.addAttribute("topic", selected).addAttribute("mentor", mentor)
                .addAttribute("q", q).addAttribute("area", area);
        if (selected == null) {
            var reasons = new HashMap<Long, String>();
            if (mentor != null) {
                c.mentorLinks(mentor).forEach(link -> reasons.put(link.topicId(), link.reason()));
            }
            model.addAttribute("reasons", reasons);
            model.addAttribute("topicChoices", c.published().stream()
                    .sorted(Comparator.comparingInt(t -> mentor != null && mentor.equals(c.canonical(t.mentorId)) ? 0 :
                            reasons.containsKey(t.id) ? 1 : 2))
                    .filter(t -> area == null || area.equals(t.areaId))
                    .filter(t -> t.title.toLowerCase(Locale.ROOT).contains(query))
                    .toList());
        } else {
            var explanations = new HashMap<Long, String>();
            model.addAttribute("reasons", explanations);
            var ranks = new HashMap<Long, Integer>();
            for (var suggestion : engine.topicMentors(c, selected)) {
                explanations.put(suggestion.mentor().id, suggestion.reason());
                ranks.put(suggestion.mentor().id, ranks.size());
            }
            // The complete filtered set is ordered before selecting the current page.
            var choices = c.directory().stream()
                    .filter(m -> c.potential(m.id))
                    .filter(m -> area == null || m.has(area))
                    .filter(m -> c.users.get(m.id).name().toLowerCase(Locale.ROOT).contains(query))
                    .sorted(Comparator.comparingInt((mk.thesishub.model.Mentor m) ->
                                    ranks.getOrDefault(m.id, Integer.MAX_VALUE))
                            .thenComparing(m -> c.users.get(m.id).name()))
                    .toList();
            int pages = Math.max(1, (choices.size() + 7) / 8);
            int selectedIndex = -1;
            if (page == null && mentor != null && query.isEmpty() && area == null) {
                for (int i = 0; i < choices.size(); i++) {
                    if (choices.get(i).id.equals(mentor)) {
                        selectedIndex = i;
                        break;
                    }
                }
            }
            int current = page == null ? Math.max(0, selectedIndex) / 8 + 1 : Math.clamp(page, 1, pages);
            int from = (current - 1) * 8;
            var visible = choices.subList(from, Math.min(from + 8, choices.size()));
            model.addAttribute("mentorChoices", visible)
                    .addAttribute("mentorOnPage", visible.stream().anyMatch(m -> m.id.equals(mentor)))
                    .addAttribute("currentPage", current).addAttribute("pageCount", pages)
                    .addAttribute("mentorTotal", choices.size())
                    .addAttribute("firstMentor", choices.isEmpty() ? 0 : from + 1)
                    .addAttribute("lastMentor", from + visible.size());
        }
        return view(model, "proposal-start");
    }

    @PostMapping("/thesis-builder/start")
    String start(
            @ModelAttribute("c") Catalog c,
            HttpSession s,
            @RequestParam(required = false) Long mentor,
            @RequestParam(required = false) Long topic,
            @RequestParam(defaultValue = "false") boolean transfer,
            @RequestParam(defaultValue = "false") boolean skip) {
        var a = new HashMap<String, String>();
        if (transfer) {
            a.putAll(prefs(c, s));
            a.put("interests", a.getOrDefault("area", ""));
            if (a.containsKey("area")) {
                a.put("area", a.get("area").split(",")[0]);
            }
            if ("ANY".equals(a.get("kind"))) {
                a.remove("kind");
            }
            if (!a.getOrDefault("time", "").matches("[246]")) {
                a.remove("time");
            }
        }
        if (topic != null) {
            var source = need(c.topics.get(topic));
            need(c.publicTopic(source) ? source : null);
            a.put("sourceTopic", topic.toString());
            if (!"ASSIGNED".equals(source.status)) {
                a.put("title", source.title);
            }
            a.put("area", source.areaId.toString());
            a.put("kind", source.kind);
            if (!source.visible()) {
                a.put("idea", source.description);
            }
            a.put("problem", Objects.toString(source.summary, ""));
            a.put("objective", source.objective);
            a.put("outcome", source.outcome);
            a.put("requirements", source.requirements);
            a.remove("tech");
            a.remove("time");
            if (source.tech != null) {
                a.put("tech", source.tech);
            }
            if (source.estimatedMonths != null) {
                a.put("time", source.estimatedMonths.toString());
            }
        }
        if (mentor != null && !skip) {
            if (c.open(c.recipient(mentor))) {
                mentor = c.recipient(mentor);
            }
            allow(c.potential(mentor));
            a.put("mentor", mentor.toString());
        }
        if (c.me == null && s.getAttribute("guestDraft") instanceof Draft existing) {
            s.setAttribute("replacementDraft", new Draft(UUID.randomUUID(), a, 1, LocalDateTime.now(), 0, null));
            return "redirect:/thesis-builder/" + existing.id() + "?replace=true";
        }
        var d = new Draft(UUID.randomUUID(), a, 1, LocalDateTime.now(), 0, null);
        if (c.me == null) {
            s.setAttribute("guestDraft", d);
        } else {
            drafts.create(c.id(), d);
        }
        return "redirect:/thesis-builder/" + d.id();
    }

    @PostMapping("/thesis-builder/replace")
    String replace(HttpSession s, @ModelAttribute("c") Catalog c, @RequestParam UUID previous) {
        allow(c.me == null && s.getAttribute("guestDraft") instanceof Draft old && old.id().equals(previous));
        var next = need((Draft) s.getAttribute("replacementDraft"));
        s.setAttribute("guestDraft", next);
        s.removeAttribute("replacementDraft");
        return "redirect:/thesis-builder/" + next.id();
    }

    Draft find(Catalog c, HttpSession s, UUID id) {
        if (s.getAttribute("guestDraft") instanceof Draft g && g.id().equals(id)) {
            return g;
        }
        return drafts.owned(c.id(), id);
    }

    void store(Catalog c, HttpSession s, Draft d) {
        if (c.me == null) {
            s.setAttribute("guestDraft", d);
        } else if (s.getAttribute("guestDraft") instanceof Draft g && g.id().equals(d.id())) {
            drafts.create(c.id(), d);
            s.removeAttribute("guestDraft");
        } else {
            drafts.save(c.id(), d);
        }
    }

    @GetMapping("/thesis-builder/{id}")
    String edit(
            @PathVariable UUID id,
            @RequestParam(required = false) Integer step,
            Model model,
            @ModelAttribute("c") Catalog c,
            HttpSession session) {
        var draft = find(c, session, id);
        if (!drafts.editable(c, draft)) {
            return "redirect:/student/requests/" + draft.requestId();
        }
        int current = step == null ? draft.step() : Math.clamp(step, 1, draft.step());
        var answers = draft.workingAnswers(c);
        model.addAttribute("detachedSource",
                draft.answers().containsKey("sourceTopic") && !answers.containsKey("sourceTopic"));
        String storedMentor = answers.getOrDefault("mentor", "");
        Long mentor = storedMentor.matches("[1-9][0-9]{0,16}") ? Long.valueOf(storedMentor) : null;
        if (answers.containsKey("sourceTopic")) {
            model.addAttribute("sourceTitle", need(c.topics.get(Long.valueOf(answers.get("sourceTopic")))).title);
        }
        model.addAttribute("types", TYPES).addAttribute("outputs", OUTPUTS)
                .addAttribute("selectedOutputs", split(answers.get("outputs")));
        var suggestions = engine.draftMentors(c, answers);
        var reasons = new LinkedHashMap<Long, String>();
        suggestions.forEach(suggestion -> reasons.put(suggestion.mentor().id, suggestion.reason()));
        var choices = c.directory().stream().filter(professor -> c.potential(professor.id))
                .sorted(Comparator.comparing(
                                (mk.thesishub.model.Mentor professor) -> !reasons.containsKey(professor.id))
                        .thenComparing(professor -> c.users.get(professor.id).name())).toList();
        var doc = document(answers, c, pages.labels());
        model.addAttribute("d", draft).addAttribute("a", answers).addAttribute("n", current)
                .addAttribute("fields", fields(answers))
                .addAttribute("doc", doc)
                .addAttribute("chosenMentor", mentor)
                .addAttribute("reasons", reasons)
                .addAttribute("mentorChoices", choices)
                .addAttribute("correction", draft.requestId() == null ? null : c.own(draft.requestId()).feedback);
        mentor = c.canonical(mentor);
        if (mentor != null && c.mentors.get(mentor).contact != null) {
            String subject = java.net.URLEncoder.encode("Предлог за дипломска работа — " + draft.name(),
                    java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
            String body = java.net.URLEncoder.encode(
                    "Почитувани,\r\n\r\nБи сакал/а да разговараме за можноста за менторство за темата „"
                            + draft.name() + "“.\r\n\r\nСо почит" + (c.me == null ? "" : ",\r\n" + c.me.name()),
                    java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
            model.addAttribute("emailDraft",
                    "mailto:" + c.mentors.get(mentor).contact + "?subject=" + subject + "&body=" + body);
        }
        return view(model, "draft");
    }

    @PostMapping("/thesis-builder/{id}")
    String update(
            @PathVariable UUID id,
            @RequestParam int revision,
            @RequestParam int n,
            @RequestParam String op,
            @RequestParam MultiValueMap<String, String> f,
            @ModelAttribute("c") Catalog c,
            HttpSession s,
            RedirectAttributes flash) {
        var d = find(c, s, id);
        if (!drafts.editable(c, d)) {
            flash.addFlashAttribute("problem", "Предлогот веќе е поднесен.");
            return "redirect:/student/requests/" + d.requestId();
        }
        allow(n >= 1 && n <= 3);
        String url = "/thesis-builder/" + id;
        try {
            check(revision == d.revision(), "Оваа верзија е застарена. Провери го последниот нацрт.");
            var a = d.workingAnswers(c);
            if (!op.equals("next") && !op.equals("back") && !op.equals("save") || n != 2 || d.requestId() != null) {
                allow(!f.containsKey("mentor"));
            }
            allow(Collections.disjoint(f.keySet(),
                    Set.of("requestId", "sourceTopic", "studentId", "mentorId", "topicId")));
            if (op.equals("delete")) {
                allow(c.me != null);
                drafts.remove(c.id(), id, revision);
                return "redirect:/student/requests";
            }
            if (op.equals("rename")) {
                String name = f.getFirst("title");
                check(name != null && !name.isBlank() && name.length() <= 250, "Провери го насловот.");
                a.put("title", name.strip());
                store(c, s, d.change(a, d.step()));
                return "redirect:/student/requests";
            }
            if (op.equals("send")) {
                allow(d.step() == 3 && n == 3);
                if (c.me == null) {
                    return login(s, url);
                }
                if (d.equals(s.getAttribute("guestDraft"))) {
                    store(c, s, d.change(a, 3));
                    revision++;
                }
                Long request = drafts.send(c.id(), id, revision, pages.labels());
                flash.addFlashAttribute("success", "Предлогот е поднесен за првично разгледување.");
                return "redirect:/student/requests/" + request;
            }
            check(List.of("back", "next", "save").contains(op), "Избери дозволено дејство.");
            check(n <= d.step(), "Прво заврши го претходниот чекор.");
            if (n == 1) {
                var schema = new HashMap<>(a);
                schema.put("kind", "MIXED");
                for (var field : fields(schema)) {
                    String key = field.key();
                    if (!f.containsKey(key)) {
                        continue;
                    }
                    String value = key.equals("outputs")
                            ? String.join(", ", f.get(key).stream().filter(v -> !v.isBlank()).distinct().toList())
                            : Objects.toString(f.getFirst(key), "").strip();
                    check(value.length() <= (key.equals("title") ? 250 : 3000),
                            "Скрати го полето „" + field.label() + "“.");
                    if (value.isBlank()) {
                        a.remove(key);
                    } else {
                        a.put(key, value);
                    }
                }
            }
            int target = op.equals("back") ? Math.max(1, n - 1) : n;
            if (n == 2 && d.requestId() == null) {
                String selected = Objects.toString(f.getFirst("mentor"), a.getOrDefault("mentor", ""));
                if (selected.isBlank()) {
                    a.remove("mentor");
                } else {
                    check(selected.matches("[1-9][0-9]{0,16}") &&
                                    (selected.equals(a.get("mentor")) || c.potential(Long.valueOf(selected))),
                            "Избери профил од академскиот каталог.");
                    Long choice = Long.valueOf(selected);
                    a.put("mentor", selected.equals(a.get("mentor")) ? selected :
                            c.open(c.recipient(choice)) ? c.recipient(choice).toString() : selected);
                }
            }
            if (op.equals("next")) {
                try {
                    drafts.validate(c, a, 0);
                    target = Math.min(n + 1, 3);
                } catch (IllegalArgumentException e) {
                    flash.addFlashAttribute("problem", e.getMessage());
                    target = 1;
                }
            }
            store(c, s, d.change(a, target));
            if (op.equals("save")) {
                if (c.me == null) {
                    return login(s, url);
                }
                flash.addFlashAttribute("success", "Нацртот е зачуван.");
            }
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        return "redirect:" + url;
    }

    @GetMapping("/thesis-builder/{id}/pdf")
    ResponseEntity<byte[]> pdf(@PathVariable UUID id, @ModelAttribute("c") Catalog c, HttpSession s)
            throws java.io.IOException {
        var d = find(c, s, id);
        var a = d.workingAnswers(c);
        String author = c.me == null ? "Гостин" : c.me.name() + " · " + c.students.get(c.id()).studentIndex;
        var sections = new ArrayList<>(document(a, c, pages.labels()));
        String selected = a.getOrDefault("mentor", "");
        Long mentor = selected.matches("[1-9][0-9]{0,16}") ? Long.valueOf(selected) : null;
        if (a.containsKey("sourceTopic")) {
            sections.add(new Section(1, "Извор", c.topics.get(Long.valueOf(a.get("sourceTopic"))).title));
        }
        sections.add(new Section(2, "Потенцијален ментор", mentor != null && c.mentors.containsKey(mentor)
                ? c.users.get(c.canonical(mentor)).name() : "Ментор ќе се избере подоцна."));
        return ResponseEntity.ok()
                .header("Content-Type", "application/pdf")
                .header("Content-Disposition", "attachment; filename=ThesisHub.pdf")
                .body(new ProposalPdf().render("НАЦРТ · " + author, sections));
    }
}
