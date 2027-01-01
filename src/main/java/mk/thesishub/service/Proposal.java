package mk.thesishub.service;

import static mk.thesishub.service.RecommendationService.*;

import java.util.*;

import mk.thesishub.model.Submission;

public class Proposal {
    public static final List<String> STEPS =
            List.of("Дефинирај ја твојата тема", "Избери потенцијален ментор", "Преглед на предлогот");
    public static final List<String> TYPES =
            List.of(
                    "Веб-апликација",
                    "Мобилна апликација",
                    "Десктоп апликација",
                    "Информациски систем",
                    "Модел за машинско учење",
                    "Анализа на податоци",
                    "Експеримент",
                    "Компаративна анализа",
                    "Теоретска разработка",
                    "Друго");
    public static final List<String> OUTPUTS =
            List.of(
                    "Веб-апликација",
                    "Мобилна апликација",
                    "Прототип",
                    "Истражувачки резултати",
                    "Анализа и визуализација на податоци",
                    "Модел",
                    "Компаративна студија",
                    "Техничка документација",
                    "Друго");

    public record Field(int step, String key, String label, int min) {
    }

    public static List<Field> fields(Map<String, String> a) {
        var fields =
                new ArrayList<>(
                        List.of(
                                new Field(1, "title", "Работен наслов", 1),
                                new Field(1, "phrase", "Клучна фраза за предлог-наслов (пр. размена на учебници)", 0),
                                new Field(1, "area", "Академска област", 1),
                                new Field(1, "kind", "Тип на тема", 1),
                                new Field(1, "idea", "Опиши ја идејата со неколку реченици", 20),
                                new Field(1, "problem", "Кој проблем го решаваш?", 0),
                                new Field(1, "audience", "За кого е важен?", 0),
                                new Field(1, "importance", "Зошто е значаен?", 0),
                                new Field(1, "limits", "Ограничувања", 0),
                                new Field(1, "motivation", "Зошто ја избираш оваа тема?", 0),
                                new Field(1, "type", "Пристап", 0),
                                new Field(1, "solution", "Како ќе го решиш проблемот?", 0),
                                new Field(1, "features", "Функционалности или задачи", 0),
                                new Field(1, "method", "Методологија и чекори", 0),
                                new Field(1, "tech", "Технологии и алатки", 0),
                                new Field(1, "objective", "Главна цел", 0),
                                new Field(1, "goals", "Дополнителни цели", 0),
                                new Field(1, "resources", "Потребни ресурси", 0),
                                new Field(1, "requirements", "Потребни предзнаења", 0),
                                new Field(1, "time", "Проценето времетраење во месеци", 0),
                                new Field(1, "outputs", "Видови резултати", 0),
                                new Field(1, "outcome", "Очекувани резултати", 0),
                                new Field(1, "evaluation", "Како ќе го оцениш успехот?", 0),
                                new Field(1, "application", "Можна примена", 0),
                                new Field(1, "contribution", "Придонес", 0),
                                new Field(1, "notes", "Дополнителни белешки", 0)));
        if ("RESEARCH".equals(a.get("kind")) || "MIXED".equals(a.get("kind"))) {
            fields.addAll(
                    List.of(
                            new Field(1, "question", "Истражувачко прашање", 0),
                            new Field(1, "hypothesis", "Хипотеза", 0),
                            new Field(1, "data", "Податоци или експерименти", 0)));
        }
        return fields;
    }

    public static boolean valid(Field f, Map<String, String> a) {
        String v = a.getOrDefault(f.key, "").strip();
        if (v.length() > ("title".equals(f.key) ? 250 : 3000) || v.length() < f.min) {
            return false;
        }
        if (v.isEmpty()) {
            return true;
        }
        return switch (f.key) {
            case "area" -> v.matches("[1-9][0-9]{0,16}");
            case "kind" -> KINDS.contains(v);
            case "type" -> TYPES.contains(v);
            case "time" -> v.matches("[1-9]|[12][0-9]|3[0-6]");
            case "outputs" -> !split(v).isEmpty() && OUTPUTS.containsAll(split(v));
            default -> true;
        };
    }

    public static long complete(Map<String, String> a) {
        var all = fields(a).stream().filter(f -> f.min > 0).toList();
        return Math.round(100d * all.stream().filter(f -> valid(f, a)).count() / all.size());
    }

    public static List<String> titles(Map<String, String> a) {
        String subject = a.getOrDefault("phrase", "");
        if (subject.isBlank()) {
            subject = a.getOrDefault("idea", "").split("[.!?\\n]", 2)[0].strip();
        }
        if (subject.isBlank()) {
            subject = "нова дипломска тема";
        }
        if (subject.length() > 105) {
            subject = subject.substring(0, 105) + "…";
        }
        String prefix =
                switch (a.getOrDefault("kind", "")) {
                    case "RESEARCH" -> "Емпириска анализа";
                    case "THEORETICAL" -> "Теоретски основи";
                    case "MIXED" -> "Развој и евалуација";
                    default -> "Проектирање и имплементација";
                };
        return List.of(
                prefix + " — " + subject,
                "Методи и пристапи за " + subject,
                "Можности и ограничувања за " + subject);
    }

    public static String title(Map<String, String> a) {
        return a.getOrDefault("title", "").isBlank() ? titles(a).getFirst() : a.get("title");
    }

    public record Section(int step, String heading, String body) {
    }

    private static final List<String> HEADINGS =
            List.of("Предлог-наслов", "Академска област", "Тип на тема", "Краток опис", "Проблем", "Цели",
                    "Предложено решение", "Методологија", "Технологии и ресурси", "Очекувани резултати",
                    "Евалуација", "Времетраење", "Дополнителни белешки");

    private static final List<String> TOPIC =
            List.of("Опис на темата", "Цел на темата", "Потребни предзнаења", "Технологии", "Очекуван резултат");

    // Splits a submitted snapshot into sections for display. An unknown format stays one section.
    public static List<Section> read(Submission r) {
        String text = plain(r.proposal);
        var whole = List.of(new Section(1, "Поднесен предлог", text));
        var sections = new ArrayList<Section>();
        if ("TOPIC_APPLICATION".equals(r.kind)) {
            String end = String.join("\n", "", "Мотивација", plain(r.motivation), "Предзнаења", plain(r.experience),
                    plain(r.note), "Ова не е официјална пријава на дипломска работа.");
            var head = text.split("\n", 4);
            if (!text.endsWith(end) || head.length < 4 || !head[2].startsWith("Ментор · ")) {
                return whole;
            }
            sections.add(new Section(1, "Мотивација", plain(r.motivation)));
            sections.add(new Section(1, "Предзнаења", plain(r.experience)));
            sections.add(new Section(1, "Коментар", plain(r.note)));
            String topic = head[3].substring(0, Math.max(0, head[3].length() - end.length()));
            var lines = topic.split("\n", -1);
            if (lines.length == TOPIC.size()) {
                for (int i = 0; i < lines.length; i++) {
                    sections.add(new Section(1, TOPIC.get(i), lines[i]));
                }
            } else {
                sections.add(new Section(1, "Објавена тема", topic));
            }
            return sections.stream().filter(section -> !section.body().isBlank()).toList();
        }
        int start = text.indexOf("\n\n");
        if (!text.startsWith("Ментор · ") || start < 0 || !text.startsWith("Предлог-наслов\n", start + 2)) {
            return whole;
        }
        for (String block : text.substring(start + 2).split("\n\n")) {
            var parts = block.split("\n", 2);
            int last = sections.isEmpty() ? -1 : HEADINGS.indexOf(sections.getLast().heading());
            if (parts.length == 2 && HEADINGS.indexOf(parts[0]) > last) {
                sections.add(new Section(1, parts[0], parts[1]));
            } else {
                var before = sections.removeLast();
                sections.add(new Section(1, before.heading(), before.body() + "\n\n" + block));
            }
        }
        return sections;
    }

    private static String plain(String text) {
        return Objects.toString(text, "").replace("\r\n", "\n").replace('\r', '\n');
    }

    static String extra(Map<String, String> a, String... keys) {
        String s = "";
        for (String k : keys) {
            for (Field f : fields(a)) {
                if (f.key.equals(k) && !a.getOrDefault(k, "").isBlank()) {
                    s += "\n" + f.label + " — " + a.get(k);
                }
            }
        }
        return s;
    }

    public static List<Section> document(
            Map<String, String> a, Catalog c, Map<String, String> labels) {
        String area =
                c.areas.values().stream()
                        .filter(x -> x.id.toString().equals(a.get("area")))
                        .map(x -> x.name)
                        .findFirst()
                        .orElse("");
        return List.of(
                        new Section(1, "Предлог-наслов", title(a)),
                        new Section(1, "Академска област", area),
                        new Section(1, "Тип на тема", labels.getOrDefault(a.getOrDefault("kind", ""), "")),
                        new Section(1, "Краток опис", a.getOrDefault("idea", "")),
                        new Section(
                                2,
                                "Проблем",
                                a.getOrDefault("problem", "") + extra(a, "audience", "importance", "limits", "motivation")),
                        new Section(4, "Цели", a.getOrDefault("objective", "") + extra(a, "goals")),
                        new Section(
                                3,
                                "Предложено решение",
                                a.getOrDefault("type", "")
                                        + "\n"
                                        + a.getOrDefault("solution", "")
                                        + extra(a, "features")),
                        new Section(
                                3,
                                "Методологија",
                                a.getOrDefault("method", "") + extra(a, "question", "hypothesis", "data")),
                        new Section(
                                4,
                                "Технологии и ресурси",
                                a.getOrDefault("tech", "").replace(",", ", ") + extra(a, "resources", "requirements")),
                        new Section(
                                5,
                                "Очекувани резултати",
                                a.getOrDefault("outputs", "").replace(",", ", ")
                                        + "\n"
                                        + a.getOrDefault("outcome", "")
                                        + extra(a, "application", "contribution")),
                        new Section(5, "Евалуација", a.getOrDefault("evaluation", "")),
                        new Section(1, "Времетраење", a.containsKey("time") ? a.get("time") + " мес." : ""),
                        new Section(1, "Дополнителни белешки", a.getOrDefault("notes", "")))
                .stream().filter(section -> !section.body().isBlank()).toList();
    }
}
