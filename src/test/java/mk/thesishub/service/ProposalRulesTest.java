package mk.thesishub.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;

import mk.thesishub.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.server.ResponseStatusException;

class ProposalRulesTest {
    @ParameterizedTest
    @CsvSource({"1,true", "36,true", "0,false", "37,false", "-1,false", "невалидно,false"})
    void validatesDuration(String duration, boolean expected) {
        assertEquals(expected,
                Proposal.valid(new Proposal.Field(4, "time", "Месеци", 1), Map.of("time", duration)));
    }

    @Test
    void researchShowsOptionalQuestionAndData() {
        var research = Proposal.fields(Map.of("kind", "RESEARCH"));
        assertTrue(research.stream().anyMatch(f -> f.key().equals("question") && f.min() == 0));
        assertTrue(research.stream().anyMatch(f -> f.key().equals("data") && f.min() == 0));
        assertFalse(Proposal.fields(Map.of("kind", "PRACTICAL")).stream()
                .anyMatch(f -> f.key().equals("question")));
        assertEquals(0, Proposal.complete(Map.of()));
        assertFalse(Proposal.valid(new Proposal.Field(5, "outputs", "Резултати", 1),
                Map.of("outputs", "Прототип,невалиден тип")));
        assertTrue(Proposal.titles(Map.of("phrase", "А".repeat(300))).getFirst().endsWith("…"));
    }

    @Test
    void validatesCoreFieldsAndActiveAreaWithoutAdvancedDetails() {
        var drafts = new DraftService(mock(JdbcTemplate.class), mock(Hub.class), new ObjectMapper());
        var c = new Catalog();
        var area = new Area();
        area.id = 1L;
        area.active = true;
        c.areas = Map.of(area.id, area);
        var answers = new HashMap<>(Map.of("title", "Валидна тема", "area", "1", "kind", "RESEARCH",
                "idea", "Опис на валидна дипломска идеја."));
        assertDoesNotThrow(() -> drafts.validate(c, answers, 0));
        answers.remove("title");
        assertThrows(IllegalArgumentException.class, () -> drafts.validate(c, answers, 0));
        answers.put("title", "Валидна тема");
        area.active = false;
        assertThrows(IllegalArgumentException.class, () -> drafts.validate(c, answers, 0));
    }

    @Test
    void relationRequiresAcademicProfileAndAnExplanation() {
        var db = mock(JdbcTemplate.class);
        var hub = mock(Hub.class);
        var drafts = new DraftService(db, hub, new ObjectMapper());
        var c = new Catalog();
        c.me = new Account();
        c.me.role = "ADMIN";
        var t = new Topic();
        t.id = 23L;
        t.status = "IDEA";
        c.topics = Map.of(t.id, t);
        var m = new Mentor();
        m.id = 16L;
        c.mentors = Map.of(m.id, m);
        when(hub.read("1")).thenReturn(c);
        assertThrows(ResponseStatusException.class, () -> drafts.editRelevance(1L, t.id, m.id, "Причина", false));
        m.source = "https://example.invalid/profile";
        assertThrows(IllegalArgumentException.class, () -> drafts.editRelevance(1L, t.id, m.id, "  ", false));
        verifyNoInteractions(db);
        drafts.editRelevance(1L, t.id, m.id, "  Релевантно истражување  ", false);
        verify(db).update(contains("on conflict"), eq(t.id), eq(m.id), eq("Релевантно истражување"));
    }

    @Test
    void curatedRecommendationDoesNotImplyAvailabilityOrAuthorship() {
        var catalog = new Catalog();
        var topic = new Topic();
        topic.id = 1L;
        topic.areaId = 2L;
        topic.status = "IDEA";
        catalog.topics = Map.of(topic.id, topic);
        var profile = new Mentor();
        profile.id = 4L;
        profile.source = "https://example.invalid/profile";
        var account = new Account();
        account.id = profile.id;
        account.firstName = "Тест";
        account.lastName = "Профил";
        catalog.users = Map.of(account.id, account);
        catalog.mentors = Map.of(profile.id, profile);
        catalog.relevance = List.of(new Catalog.Relevance(topic.id, profile.id, "Научна релевантност"));
        var suggestions = new RecommendationService().draftMentors(catalog, Map.of("sourceTopic", "1", "area", "2"));
        assertEquals(List.of(profile.id), suggestions.stream().map(s -> s.mentor().id).toList());
        assertEquals("Научна релевантност", suggestions.getFirst().reason());
        assertFalse(catalog.open(profile.id));
        assertNull(topic.mentorId);
    }

    @Test
    void passwordEnforcesByteLimitAndConfirmation() {
        var values = new LinkedMultiValueMap<String, String>();
        var form = new Hub.Form(values);
        values.set("password", "ж".repeat(37));
        assertThrows(IllegalArgumentException.class, () -> form.password(false));
        values.set("password", "ж".repeat(36));
        assertEquals(36, form.password(false).length());
        assertThrows(IllegalArgumentException.class, () -> form.password(true));
        values.set("confirm", values.getFirst("password"));
        assertDoesNotThrow(() -> form.password(true));
    }
}
