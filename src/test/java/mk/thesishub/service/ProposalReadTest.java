package mk.thesishub.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import mk.thesishub.model.Submission;
import org.junit.jupiter.api.Test;

/** A submitted snapshot is plain text; the page shows it as sections without losing any of it. */
class ProposalReadTest {
    private static final String HEAD = "Ментор · Не е избран\nИзвор · Сопствена идеја\nНеофицијален предлог\n\nПредлог-наслов\nПортал\n\n";

    private static Submission submission(String kind, String proposal) {
        var r = new Submission();
        r.kind = kind;
        r.proposal = proposal;
        return r;
    }

    @Test
    void customProposalBecomesSections() {
        var sections = Proposal.read(submission("CUSTOM_PROPOSAL",
                HEAD + "Краток опис\nПрв ред\n\nЦели\nЦел"));
        assertEquals(List.of("Предлог-наслов", "Краток опис", "Цели"),
                sections.stream().map(Proposal.Section::heading).toList());
    }

    @Test
    void blankLineInsideAnswerStaysInTheSameSection() {
        var sections = Proposal.read(submission("CUSTOM_PROPOSAL",
                HEAD + "Краток опис\nПрв пасус\n\nВтор пасус\nсо два реда\n\nЦели\nЦел"));
        assertEquals(3, sections.size());
        assertEquals("Прв пасус\n\nВтор пасус\nсо два реда", sections.get(1).body());
    }

    @Test
    void repeatedHeadingInAnAnswerIsNotANewSection() {
        var sections = Proposal.read(submission("CUSTOM_PROPOSAL",
                HEAD + "Цели\nЦел\n\nКраток опис\nова е дел од целта"));
        assertEquals(2, sections.size());
        assertTrue(sections.getLast().body().endsWith("Краток опис\nова е дел од целта"));
    }

    @Test
    void unknownFormatIsShownWhole() {
        for (String text : List.of("Стар предлог во еден ред", "Наслов\n\nНешто без наслов")) {
            assertEquals(List.of(new Proposal.Section(1, "Поднесен предлог", text)),
                    Proposal.read(submission("CUSTOM_PROPOSAL", text)));
        }
        assertEquals(1, Proposal.read(submission("TOPIC_APPLICATION", "Кратко")).size());
    }

    @Test
    void oldProposalKeepsTheTextBeforeTheFirstBlankLine() {
        String text = "Стар наслов\nПрв пасус\n\nЦели\nЦел";
        assertEquals(List.of(new Proposal.Section(1, "Поднесен предлог", text)),
                Proposal.read(submission("CUSTOM_PROPOSAL", text)));
    }

    private static List<Proposal.Section> application(String topic) {
        var r = submission("TOPIC_APPLICATION",
                "Апликација за објавена тема №1\nПортал\nМентор · Илина Ветрова\n" + topic
                        + "\nМотивација\nЗошто\nПредзнаења\nJava\n\nОва не е официјална пријава на дипломска работа.");
        r.motivation = "Зошто";
        r.experience = "Java";
        r.note = "";
        return Proposal.read(r);
    }

    @Test
    void topicFieldsOfAnApplicationAreNamed() {
        assertEquals(List.of("Мотивација", "Предзнаења", "Опис на темата", "Цел на темата", "Потребни предзнаења",
                        "Технологии",
                        "Очекуван резултат"),
                application("Опис\nЦел\nОснови\nSpring\nАпликација").stream().map(Proposal.Section::heading).toList());
        // With line breaks inside a field the borders are unknown, so the text stays together.
        assertEquals("Објавена тема",
                application("Опис\nво два реда\nЦел\nОснови\nSpring\nАпликација").getLast().heading());
    }
}
