package mk.thesishub.service;

import java.util.*;
import java.util.stream.*;

import mk.thesishub.model.*;
import org.springframework.stereotype.Service;

@Service
public class RecommendationService {
    public static final List<String> LEVELS = List.of("BEGINNER", "INTERMEDIATE", "ADVANCED");
    public static final List<String> KINDS = List.of("PRACTICAL", "RESEARCH", "THEORETICAL", "MIXED");
    static final int AREA = 35, TECH = 25, KIND = 20, TIME = 10, LEVEL = 10;

    public record Part(String name, double points, int max, String note) {
    }

    public record Result(Topic topic, List<Part> parts, double raw, int total) {
        public long percent() {
            return Math.round(raw);
        }

        public String grade() {
            long v = percent();
            return (v >= 90
                    ? "Одлично"
                    : v >= 75 ? "Многу добро" : v >= 60 ? "Добро" : v >= 40 ? "Делумно" : "Пониско")
                    + " совпаѓање";
        }
    }

    public static List<String> split(String s) {
        return Arrays.stream(Objects.toString(s, "").split(","))
                .map(String::strip)
                .filter(x -> !x.isEmpty())
                .distinct()
                .toList();
    }

    static Map<String, String> names(String s) {
        var map = new LinkedHashMap<String, String>();
        for (String x : split(s)) {
            map.put(x.toLowerCase(Locale.ROOT).replaceAll("\\s+", " "), x);
        }
        return map;
    }

    static void add(
            List<Part> parts,
            String name,
            int max,
            double points,
            boolean skip,
            boolean missing,
            String note) {
        parts.add(
                new Part(
                        name,
                        skip || missing ? 0 : points,
                        skip || missing ? 0 : max,
                        skip ? "Без претпочитање" : missing ? "Недостасува податок за темата" : note));
    }

    // Normalize once, after scoring. A zero maximum marks an omitted criterion.
    public Result score(Map<String, String> p, Topic t) {
        var parts = new ArrayList<Part>();
        boolean area = split(p.get("area")).contains(String.valueOf(t.areaId));
        add(
                parts,
                "Област",
                AREA,
                area ? AREA : 0,
                split(p.get("area")).isEmpty(),
                t.areaId == null,
                area ? "Избрана област" : "Друга област");
        var skills = names(p.get("tech"));
        var tools = names(t.tech);
        List<String> yes = new ArrayList<>(), no = new ArrayList<>();
        tools.forEach((k, v) -> (skills.containsKey(k) ? yes : no).add(v));
        add(
                parts,
                "Технологии",
                TECH,
                TECH * 1.0 * yes.size() / Math.max(1, tools.size()),
                !p.containsKey("tech"),
                tools.isEmpty(),
                "Познати "
                        + yes.size()
                        + " од "
                        + tools.size()
                        + " — "
                        + (yes.isEmpty() ? "нема" : String.join(", ", yes))
                        + (no.isEmpty() ? "" : " · За учење — " + String.join(", ", no)));
        String k = p.getOrDefault("kind", "");
        boolean mixed =
                ("MIXED".equals(t.kind) && List.of("PRACTICAL", "RESEARCH").contains(k))
                        || ("MIXED".equals(k) && ("PRACTICAL".equals(t.kind) || "RESEARCH".equals(t.kind)));
        add(
                parts,
                "Тип",
                KIND,
                k.equals(t.kind) ? KIND : mixed ? KIND / 2 : 0,
                !KINDS.contains(k),
                t.kind == null || !KINDS.contains(t.kind),
                k.equals(t.kind) ? "Избран тип" : mixed ? "Делумно сроден тип" : "Различен тип");
        String time = p.getOrDefault("time", "");
        boolean flex = !time.matches("[1-9][0-9]?");
        int delta =
                Objects.requireNonNullElse(t.estimatedMonths, 0) - (flex ? 0 : Integer.parseInt(time));
        add(
                parts,
                "Време",
                TIME,
                delta <= 0 ? TIME : delta == 1 ? TIME / 2 : 0,
                flex,
                t.estimatedMonths == null,
                delta <= 0 ? "Во рокот" : "Дополнителни месеци — " + delta);
        int level = LEVELS.indexOf(p.getOrDefault("level", "")),
                other = t.difficulty == null ? -1 : LEVELS.indexOf(t.difficulty);
        int gap = Math.abs(level - other);
        add(
                parts,
                "Тежина",
                LEVEL,
                Math.max(0, LEVEL - gap * LEVEL / 2),
                level < 0,
                other < 0,
                gap == 0
                        ? "Исто ниво"
                        : (other > level ? "Потешка за " : "Полесна за ")
                        + gap
                        + (gap == 1 ? " ниво" : " нивоа"));
        int total = parts.stream().mapToInt(Part::max).sum();
        return new Result(
                t,
                parts,
                total == 0
                        ? 0
                        : Math.min(100, parts.stream().mapToDouble(Part::points).sum() * 100 / total),
                total);
    }

    public List<Result> rank(Catalog c, Map<String, String> p) {
        return c.topics.values().stream()
                .filter(t -> c.publicTopic(t) && (t.idea() || t.official() ||
                        c.canApply(t)))
                .map(t -> score(p, t))
                .sorted(Comparator.comparingDouble(Result::raw).reversed()
                        .thenComparing(Comparator.comparingInt(Result::total).reversed())
                        .thenComparing(r -> r.topic.id))
                .toList();
    }

    public record Suggestion(Mentor mentor, String reason, double weight) {
    }

    public String academicText(Catalog c, Mentor m) {
        return c.users.get(m.id).name() + " " + evidence(m);
    }

    private String evidence(Mentor m) {
        var evidence = new StringJoiner(" ");
        m.areas.forEach(a -> evidence.add(a.name));
        if (m.academic != null) {
            evidence.add(Objects.toString(m.academic.interests(), ""));
            m.academic.unclassified().forEach(course -> evidence.add(course.title()));
            m.academic
                    .teaching()
                    .forEach(
                            year -> {
                                year.winter().forEach(course -> evidence.add(course.title()));
                                year.summer().forEach(course -> evidence.add(course.title()));
                            });
        }
        return evidence.toString();
    }

    private Set<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}+#.]+"))
                .filter(w -> w.length() >= 4)
                .filter(
                        w ->
                                !Set.of("тема", "работа", "според", "начин", "преку", "како", "примена", "методи")
                                        .contains(w))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public List<Suggestion> topicMentors(Catalog c, Topic topic) {
        var links = new ArrayList<>(c.topicLinks(topic.id));
        if (topic.visible() && c.open(topic.mentorId)) {
            links.removeIf(x -> c.canonical(topic.mentorId).equals(c.canonical(x.mentorId())));
            links.add(new Catalog.Relevance(topic.id, topic.mentorId, "Автор на објавената тема"));
        }
        return links.stream()
                .filter(link -> c.potential(link.mentorId()))
                .map(link -> {
                    Mentor mentor = c.mentors.get(c.canonical(link.mentorId()));
                    return new Suggestion(mentor, link.reason(),
                            mentor.id.equals(c.canonical(topic.mentorId)) ? 2 : mentor.has(topic.areaId) ? 1 : 0);
                })
                .sorted(Comparator.comparingDouble(Suggestion::weight).reversed()
                        .thenComparing(s -> c.users.get(s.mentor.id).name()))
                .toList();
    }

    public List<Suggestion> draftMentors(Catalog c, Map<String, String> answers) {
        String source = answers.get("sourceTopic");
        if (source == null) {
            return mentors(c, answers);
        }
        var topic = c.topics.get(Long.valueOf(source));
        if (topic == null || !c.publicTopic(topic) || !Objects.equals(topic.title, answers.get("title"))
                || !Objects.equals(topic.areaId.toString(), answers.get("area"))
                || !Objects.equals(topic.description, answers.get("idea"))
                || !Objects.equals(topic.kind, answers.get("kind"))
                || !Objects.equals(topic.tech, answers.get("tech"))) {
            return mentors(c, answers);
        }
        return topicMentors(c, topic);
    }

    public List<Suggestion> mentors(Catalog c, Map<String, String> p) {
        var candidates = c.directory();
        var published = c.published();
        var selectedAreas = split(p.get("area"));
        var keywords =
                words(
                        List.of("phrase", "title", "idea", "tech", "question", "objective", "type").stream()
                                .map(k -> p.getOrDefault(k, ""))
                                .collect(Collectors.joining(" ")));
        return candidates.stream()
                .filter(m -> m.source != null || c.open(m.id))
                .map(
                        m -> {
                            var areas =
                                    m.areas.stream()
                                            .filter(a -> selectedAreas.contains(a.id.toString()))
                                            .map(a -> a.name)
                                            .sorted()
                                            .toList();
                            String topics = published.stream()
                                    .filter(t -> m.id.equals(c.canonical(t.mentorId)))
                                    .map(t -> t.title)
                                    .collect(Collectors.joining(" "));
                            var academicWords = words(evidence(m) + " " + topics);
                            var shared = keywords.stream().filter(academicWords::contains).limit(4).toList();
                            var reasons = new StringJoiner(" · ");
                            if (!areas.isEmpty()) {
                                reasons.add("Заеднички области — " + String.join(", ", areas));
                            }
                            if (!shared.isEmpty()) {
                                reasons.add("Термини во профилот и објавените теми — " + String.join(", ", shared));
                            }
                            return new Suggestion(m, reasons.toString(), 100 * areas.size() + 5 * shared.size());
                        })
                .filter(s -> s.weight > 0)
                .sorted(
                        Comparator.comparingDouble(Suggestion::weight)
                                .reversed()
                                .thenComparing(s -> s.mentor.id))
                .limit(3)
                .toList();
    }
}
