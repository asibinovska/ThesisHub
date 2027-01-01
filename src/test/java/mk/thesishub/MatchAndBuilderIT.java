package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;

import mk.thesishub.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

/** Thesis Match preferences and the Thesis Builder steps over HTTP. */
class MatchAndBuilderIT extends WebFlowIT {
    static final String IDEA = "Систем за резервација на лаборатории со проверка на преклопувања.";
    @Autowired
    Hub hub;
    @Autowired
    RecommendationService engine;
    @Autowired
    DraftService drafts;

    // ---------- Thesis Match ----------

    @ParameterizedTest(name = "{5}")
    @CsvSource(nullValues = "-", value = {
            "-,Java,PRACTICAL,4,BEGINNER,без област,Избери од една до три активни области.",
            "1;2;3;4,Java,PRACTICAL,4,BEGINNER,четири области,Избери од една до три активни области.",
            "999,Java,PRACTICAL,4,BEGINNER,непозната област,Избери од една до три активни области.",
            "1,-,PRACTICAL,4,BEGINNER,без одговор за технологии,Избери технологии или означи дека немаш искуство.",
            "1,Cobol,PRACTICAL,4,BEGINNER,непозната технологија,Избери технологии или означи дека немаш искуство.",
            "1,Java,DRUGO,4,BEGINNER,непознат тип,Одговори на сите прашања.",
            "1,Java,PRACTICAL,5,BEGINNER,непознато време,Одговори на сите прашања.",
            "1,Java,PRACTICAL,4,-,без ниво,Одговори на сите прашања."})
    void invalidPreferencesAreExplained(String areas, String tech, String kind, String time, String level, String label,
            String message) throws Exception {
        var form = post("/thesis-match").with(csrf());
        if (areas != null) {
            form.param("area", areas.split(";"));
        }
        if (tech != null) {
            form.param("tech", tech);
        }
        form.param("kind", kind).param("time", time);
        if (level != null) {
            form.param("level", level);
        }
        mvc.perform(form).andExpect(redirectedUrl("/thesis-match")).andExpect(flash().attribute("problem", message));
    }

    MockHttpSession answered(MockHttpSession session, String role) throws Exception {
        var form = post("/thesis-match").session(session).with(csrf()).param("area", "1").param("tech", "Java")
                .param("kind", "PRACTICAL").param("time", "4").param("level", "BEGINNER");
        if (role != null) {
            form.with(user(role).roles("STUDENT"));
        }
        mvc.perform(form).andExpect(redirectedUrl("/thesis-match/results"));
        return session;
    }

    @Test
    void savedPreferencesSurviveANewSession() throws Exception {
        var student = user("14").roles("STUDENT");
        mvc.perform(get("/thesis-match/results").with(student)).andExpect(redirectedUrl("/thesis-match"));
        var session = answered(new MockHttpSession(), "14");
        assertEquals(Map.of(), drafts.preferences(14L), "Не се зачувува без барање");
        mvc.perform(post("/thesis-match/save").session(session).with(student).with(csrf()))
                .andExpect(flash().attribute("success", "Интересите се зачувани во профилот."));
        assertEquals(Map.of("area", "1", "tech", "Java", "kind", "PRACTICAL", "time", "4", "level", "BEGINNER"),
                drafts.preferences(14L));
        mvc.perform(get("/thesis-match/results").session(new MockHttpSession()).with(student))
                .andExpect(status().isOk());
        mvc.perform(post("/thesis-match/clear").with(student).with(csrf())).andExpect(redirectedUrl("/thesis-match"));
        assertEquals(Map.of(), drafts.preferences(14L));
    }

    @Test
    void guestIsAskedToLogInBeforeSaving() throws Exception {
        var session = answered(new MockHttpSession(), null);
        mvc.perform(post("/thesis-match/save").session(session).with(csrf())).andExpect(redirectedUrl("/login"));
        assertEquals("/thesis-match/results", session.getAttribute("guideReturn"));
    }

    @Test
    void resultsExplainEveryCriterion() throws Exception {
        var session = answered(new MockHttpSession(), "14");
        String text = mvc.perform(get("/thesis-match/results").session(session).with(user("14").roles("STUDENT")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (String criterion : List.of("Област", "Технологии", "Тип", "Време", "Тежина")) {
            assertTrue(text.contains(criterion), criterion);
        }
        assertTrue(text.contains("совпаѓање"));
    }

    @Test
    void rankingOffersOnlyTopicsTheStudentCanUse() {
        db.update("update mentors set accepting=false where id=3");
        db.update("update topics set status='ARCHIVED' where id=2");
        em.clear();
        var catalog = hub.read("14");
        var topics = engine.rank(catalog, Map.of("area", "1", "tech", "Java", "kind", "PRACTICAL")).stream()
                .map(RecommendationService.Result::topic).toList();
        assertFalse(topics.isEmpty());
        assertTrue(topics.stream().noneMatch(t -> t.id == 2), "Архивирана тема");
        assertTrue(topics.stream().noneMatch(t -> t.visible() && t.mentorId == 3), "Ментор што не прима барања");
        assertTrue(topics.stream().anyMatch(t -> t.visible() && t.mentorId == 2));
        assertEquals(topics.stream().map(t -> t.id).toList(),
                engine.rank(catalog, Map.of("area", "1", "tech", "Java", "kind", "PRACTICAL")).stream()
                        .map(r -> r.topic().id).toList(),
                "Редоследот е ист при секое повторување");
    }

    // ---------- Thesis Builder ----------

    String start(long student, String... params) throws Exception {
        var form = post("/thesis-builder/start").with(user("" + student).roles("STUDENT")).with(csrf());
        for (int i = 0; i < params.length; i += 2) {
            form.param(params[i], params[i + 1]);
        }
        return mvc.perform(form).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
    }

    DraftService.Draft stored(long student, String url) {
        return drafts.owned(student, java.util.UUID.fromString(url.substring(url.lastIndexOf('/') + 1)));
    }

    /** Submits the current step and returns the flash message, or an empty text. */
    String step(long student, String url, int n, String op, String... params) throws Exception {
        var form = post(url).with(user("" + student).roles("STUDENT")).with(csrf())
                .param("n", "" + n).param("op", op).param("revision", "" + stored(student, url).revision());
        for (int i = 0; i < params.length; i += 2) {
            form.param(params[i], params[i + 1]);
        }
        var flash = mvc.perform(form).andExpect(status().is3xxRedirection()).andReturn().getFlashMap();
        em.flush();
        em.clear();
        return String.valueOf(flash.getOrDefault("problem", ""));
    }

    @Test
    void ownIdeaGoesThroughAllStepsToASubmittedProposal() throws Exception {
        String url = start(14);
        assertEquals("Прво заврши го претходниот чекор.", step(14, url, 2, "next"));
        assertEquals("",
                step(14, url, 1, "next", "title", "Резервации", "area", "1", "kind", "PRACTICAL", "idea", IDEA));
        assertEquals(2, stored(14, url).step());
        assertEquals("", step(14, url, 2, "back"));
        assertEquals(1, stored(14, url).step());
        assertEquals("Резервации", stored(14, url).answers().get("title"), "Враќањето ги чува податоците");
        step(14, url, 1, "next");
        assertEquals("", step(14, url, 2, "next", "mentor", "2"));
        assertEquals(3, stored(14, url).step());
        assertTrue(page(14, "STUDENT", url).contains(IDEA), "Финалниот преглед ја покажува идејата");
        assertEquals("", step(14, url, 3, "send"));
        assertEquals("SUBMITTED",
                value("select status from requests where student_id=14 and mentor_id=2 and title='Резервации'"));
        assertNull(value("select source_topic_id::text from requests where student_id=14 and title='Резервации'"));
    }

    @ParameterizedTest(name = "непотполно: {0}")
    @CsvSource({"title,''", "area,''", "area,999", "kind,DRUGO", "idea,кратко"})
    void incompleteProposalReturnsToTheFirstStep(String field, String value) throws Exception {
        String url = start(14);
        var answers = new java.util.TreeMap<>(
                Map.of("title", "Резервации", "area", "1", "kind", "PRACTICAL", "idea", IDEA));
        answers.put(field, value);
        var params = answers.entrySet().stream().flatMap(e -> java.util.stream.Stream.of(e.getKey(), e.getValue()))
                .toArray(String[]::new);
        assertFalse(step(14, url, 1, "next", params).isEmpty());
        assertEquals(1, stored(14, url).step());
    }

    @Test
    void unfinishedDraftIsSavedAndListed() throws Exception {
        String url = start(14);
        step(14, url, 1, "save", "title", "Недовршена идеја");
        assertTrue(page(14, "STUDENT", "/student/requests?status=drafts").contains("Недовршена идеја"));
        assertTrue(page(14, "STUDENT", url).contains("Недовршена идеја"));
    }

    @Test
    void outdatedDraftFormDoesNotOverwriteTheNewerText() throws Exception {
        String url = start(14);
        step(14, url, 1, "save", "title", "Понова верзија");
        var result = mvc.perform(
                post(url).with(user("14").roles("STUDENT")).with(csrf()).param("n", "1").param("op", "save")
                        .param("revision", "0").param("title", "Застарена верзија")).andReturn();
        assertEquals("Оваа верзија е застарена. Провери го последниот нацрт.", result.getFlashMap().get("problem"));
        assertEquals("Понова верзија", stored(14, url).name());
    }

    @Test
    void adaptedIdeaDoesNotReserveTheOriginalTopic() throws Exception {
        String source = value("select min(id)::text from topics where status='IDEA'");
        String url = start(14, "topic", source, "mentor", "2");
        step(14, url, 1, "next", "title", "Мој пристап", "idea", IDEA);
        step(14, url, 2, "next", "mentor", "2");
        assertEquals("", step(14, url, 3, "send"));
        long id = Long.parseLong(
                value("select id::text from requests where student_id=14 and source_topic_id=?", Long.valueOf(source)));
        act(2, "MENTOR", id, "review");
        act(2, "MENTOR", id, "accept");
        assertEquals("ACTIVE", request(id).get("agreement"));
        assertNull(request(id).get("topic_id"));
        assertEquals("IDEA", value("select status from topics where id=?", Long.valueOf(source)));
        assertTrue(guest("/topics/" + source).contains("select-mentor"), "Изворната идеја останува достапна");
    }

    @Test
    void unchangedPublishedTopicNeedsAnOwnContribution() throws Exception {
        String url = start(14, "topic", "2", "mentor", "2");
        step(14, url, 1, "next", "idea", IDEA);
        step(14, url, 2, "next", "mentor", "2");
        assertEquals("Измени го насловот или образложи го сопствениот пристап во мотивацијата.",
                step(14, url, 3, "send"));
        assertEquals("0", value("select count(*) from requests where student_id=14 and source_topic_id=2"));
    }

    @Test
    void draftSurvivesArchivingOfTheOriginalTopic() throws Exception {
        String url = start(14, "topic", "2", "mentor", "2");
        step(14, url, 1, "next", "title", "Самостојна варијанта", "idea", IDEA);
        submitAndFollow(2, "MENTOR", "/mentor/topics", "action", "archive", "key", "2",
                "version", value("select version from topics where id=2"));
        assertEquals("ARCHIVED", value("select status from topics where id=2"));
        String text = page(14, "STUDENT", url);
        assertTrue(text.contains("Изворната тема повеќе не е јавно достапна."));
        step(14, url, 2, "next", "mentor", "2");
        assertEquals("", step(14, url, 3, "send"));
        assertEquals("SUBMITTED",
                value("select status from requests where student_id=14 and title='Самостојна варијанта'"));
    }

    @Test
    void publicProfileStaysInTheDraftButCannotReceiveIt() throws Exception {
        String professor = value("select id::text from mentors where contact='ivan.kitanovski@finki.ukim.mk'");
        String url = start(14, "mentor", professor);
        step(14, url, 1, "next", "title", "Предлог", "area", "1", "kind", "PRACTICAL", "idea", IDEA);
        step(14, url, 2, "next", "mentor", professor);
        assertEquals("Избраниот профил не прима барања преку ThesisHub.", step(14, url, 3, "send"));
        assertEquals("0", value("select count(*) from requests where mentor_id=?", Long.valueOf(professor)));
        mvc.perform(get(url + "/pdf").with(user("14").roles("STUDENT"))).andExpect(status().isOk());
    }

    @ParameterizedTest(name = "скриен параметар {0}")
    @CsvSource({"requestId,4", "sourceTopic,1", "studentId,8", "topicId,1"})
    void protectedFieldsCannotBeInjected(String field, String value) throws Exception {
        String url = start(14);
        mvc.perform(post(url).with(user("14").roles("STUDENT")).with(csrf()).param("n", "1").param("op", "save")
                .param("revision", "0").param(field, value)).andExpect(status().isForbidden());
        assertEquals(0, stored(14, url).revision());
    }

    @Test
    void guestDraftMovesToTheAccountAfterLogin() throws Exception {
        var session = new MockHttpSession();
        String url = mvc.perform(post("/thesis-builder/start").session(session).with(csrf())).andReturn().getResponse()
                .getRedirectedUrl();
        mvc.perform(post(url).session(session).with(csrf()).param("n", "1").param("op", "save").param("revision", "0")
                .param("title", "Гостинска идеја")).andExpect(redirectedUrl("/login"));
        var login = post("/login").session(session).with(csrf()).param("username", "student8@thesishub.example")
                .param("password", "StudentDemo123!");
        mvc.perform(login).andExpect(redirectedUrl(url));
        assertEquals("Гостинска идеја", stored(14, url).name());
    }
}
