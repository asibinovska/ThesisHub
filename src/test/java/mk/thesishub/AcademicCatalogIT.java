package mk.thesishub;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import mk.thesishub.service.*;
import mk.thesishub.service.DraftService.Draft;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(
        properties = {
                "spring.flyway.schemas=hub_public_test",
                "spring.jpa.properties.hibernate.default_schema=hub_public_test",
                "spring.datasource.hikari.schema=hub_public_test"
        })
@AutoConfigureMockMvc
@Transactional
class AcademicCatalogIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @jakarta.persistence.PersistenceContext
    jakarta.persistence.EntityManager entityManager;
    @Autowired
    Hub hub;
    @Autowired
    DraftService drafts;
    @Autowired
    RecommendationService engine;

    @Test
    void publicDirectoryAndSearch() throws Exception {
        var catalog = hub.read(null);
        assertEquals(23, catalog.professors().size());
        assertEquals(38, catalog.origins("IDEA"));
        mvc.perform(get("/mentors").param("q", "биоинформатика"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Невена Ацковска")));
        mvc.perform(get("/mentors").param("mode", "demo"))
                .andExpect(content().string(not(containsString("Илина Ветрова"))));
        mvc.perform(get("/mentors/2")).andExpect(status().isNotFound());
        mvc.perform(formLogin().user("mentor@thesishub.example").password("MentorDemo123!"))
                .andExpect(unauthenticated());
        mvc.perform(get("/about")).andExpect(content().string(containsString("Марко Петров")));
    }

    @Test
    void sampleTopicsHiddenAndIdeasCannotReceiveApplications() throws Exception {
        long before = storedRequestCount();
        assertTrue(before >= 13, "The seeded application history must be present");
        var catalog = hub.read(null);
        assertTrue(catalog.requests.isEmpty(), "Guests must not load private requests");
        var ids = catalog.published().stream().filter(t -> t.idea()).map(t -> t.id).toList();
        String idea = "/topics/" + ids.getFirst();
        mvc.perform(get("/topics/9")).andExpect(status().isNotFound());
        mvc.perform(get("/topics"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Илустративна идеја на ThesisHub")));
        mvc.perform(get(idea))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("илустративен предлог на ThesisHub")));
        mvc.perform(get("/topics/compare").param("ids", ids.get(0) + "," + ids.get(1)))
                .andExpect(status().isOk());
        mvc.perform(get("/student" + idea + "/apply").with(user("7").roles("STUDENT")))
                .andExpect(status().isNotFound());
        assertEquals(before, storedRequestCount(), "A rejected application must not change request count");
        assertTrue(hub.read(null).requests.isEmpty(), "Private history must stay outside the public model");
    }

    private long storedRequestCount() {
        return entityManager.createQuery("select count(r) from Submission r", Long.class)
                .getSingleResult();
    }

    @Test
    void combiningSubjectTechnologyLevelAndSearchReturnsOnlyAssociatedTopics() throws Exception {
        mvc.perform(get("/topics").param("subject", "F23L3S010").param("tech", "Figma")
                        .param("level", "INTERMEDIATE").param("q", "портал"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Редизајн на академски портал")))
                .andExpect(content().string(not(containsString("Употребливост на образовен квиз"))));
    }

    @Test
    void recommendationsUseRealProfilesEvenWithHistoricalAgreement() throws Exception {
        var catalog = hub.read("8");
        var preferences = drafts.preferences(7L);
        assertFalse(engine.rank(catalog, preferences).isEmpty());
        assertTrue(engine.rank(catalog, preferences).stream().allMatch(r -> r.topic().idea()));
        var suggestions = engine.mentors(catalog, preferences);
        assertFalse(suggestions.isEmpty());
        assertTrue(
                suggestions.stream().allMatch(s -> s.mentor().source != null && !s.reason().isBlank()));
        mvc.perform(get("/thesis-match/results").with(user("7").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("89% совпаѓање")));
    }

    @Test
    void selectingPublicProfessorOnlyUpdatesDraftAndPdf() throws Exception {
        var catalog = hub.read("7");
        var mentor =
                catalog.professors().stream()
                        .filter(m -> m.contact.startsWith("ivan.kitanovski"))
                        .findFirst()
                        .orElseThrow();
        var draftId = UUID.randomUUID();
        Map<String, String> answers = new HashMap<>();
        for (var f : Proposal.fields(answers)) {
            if (f.min() > 0) {
                answers.put(f.key(), "Подготвувам предлог за пристапност на студентските портали.");
            }
        }
        answers.putAll(
                Map.of(
                        "title",
                        "Пристапност на портали",
                        "kind",
                        "PRACTICAL",
                        "area",
                        "1",
                        "tech",
                        "Java",
                        "time",
                        "4",
                        "type",
                        "Веб-апликација",
                        "outputs",
                        "Прототип"));
        drafts.create(7L, new Draft(draftId, answers, 2, LocalDateTime.now(), 0, null));
        String url = "/thesis-builder/" + draftId;
        mvc.perform(
                        post(url)
                                .with(user("7").roles("STUDENT"))
                                .with(csrf())
                                .param("n", "2")
                                .param("revision", "0")
                                .param("op", "next")
                                .param("mentor", mentor.id.toString()))
                .andExpect(redirectedUrl(url));
        mvc.perform(get(url).with(user("7").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Иван Китановски")))
                .andExpect(content().string(not(containsString("Поднеси предлог за првично разгледување"))));
        var data =
                mvc.perform(get(url + "/pdf").with(user("7").roles("STUDENT")))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsByteArray();
        try (var pdf = org.apache.pdfbox.Loader.loadPDF(data)) {
            assertTrue(
                    new org.apache.pdfbox.text.PDFTextStripper()
                            .getText(pdf)
                            .contains("Иван Китановски"));
        }
        assertThrows(IllegalArgumentException.class, () -> drafts.send(7L, draftId, 1, Map.of()));
        assertNull(drafts.owned(7L, draftId).requestId());
        assertEquals(catalog.requests.size(), hub.read("7").requests.size());
    }

    @Test
    void adminCanEditIllustrativeIdeasButStudentsCannot() throws Exception {
        var idea = hub.read("1").published().stream().filter(t -> t.idea()).findFirst().orElseThrow();
        String key = idea.id.toString();
        mvc.perform(get("/admin/catalog").with(user("1").roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(post("/admin/catalog").with(user("7").roles("STUDENT")).with(csrf())
                        .param("type", "idea").param("key", key).param("title", "Недозволена промена")
                        .param("description", "Опис на идеја."))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/catalog").with(user("1").roles("ADMIN")).with(csrf())
                        .param("type", "idea").param("key", key).param("title", "Ажурирана идеја")
                        .param("description", "Ажуриран опис на илустративната идеја."))
                .andExpect(redirectedUrl("/admin/catalog"))
                .andExpect(flash().attributeExists("success"));
        entityManager.clear();
        mvc.perform(get("/topics/" + key))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Ажурирана идеја")));
    }

    @Test
    void relevanceIsBidirectionalAndIndependentOfAuthorship() throws Exception {
        var catalog = hub.read("1");
        var topic = catalog.published().stream().filter(t -> t.idea()).findFirst().orElseThrow();
        var staff = catalog.professors().stream()
                .filter(m -> catalog.topicLinks(topic.id).stream().noneMatch(r -> r.mentorId().equals(m.id)))
                .findFirst().orElseThrow();
        String key = topic.id.toString();
        String mentor = staff.id.toString();
        String reason = "Образложение за академската релевантност.";
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/admin/catalog").with(user("1").roles("ADMIN")).with(csrf())
                            .param("type", "link").param("key", key).param("mentorId", mentor).param("reason", reason))
                    .andExpect(redirectedUrl("/admin/catalog")).andExpect(flash().attributeExists("success"));
        }
        var changed = hub.read(null);
        assertEquals(1, changed.topicLinks(topic.id).stream()
                .filter(r -> r.mentorId().equals(staff.id)).count());
        assertTrue(changed.mentorLinks(staff.id).stream().anyMatch(r -> r.topicId().equals(topic.id)));
        assertNull(changed.topics.get(topic.id).mentorId);
        mvc.perform(get("/mentors/" + mentor)).andExpect(status().isOk())
                .andExpect(content().string(containsString(reason)));
        mvc.perform(post("/admin/catalog").with(user("7").roles("STUDENT")).with(csrf())
                        .param("type", "unlink").param("key", key).param("mentorId", mentor))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/catalog").with(user("1").roles("ADMIN")).with(csrf())
                        .param("type", "unlink").param("key", key).param("mentorId", mentor))
                .andExpect(redirectedUrl("/admin/catalog"));
        var removed = hub.read(null);
        assertFalse(removed.topicLinks(topic.id).stream().anyMatch(r -> r.mentorId().equals(staff.id)));
        assertFalse(removed.mentorLinks(staff.id).stream().anyMatch(r -> r.topicId().equals(topic.id)));
        mvc.perform(get("/mentors/" + mentor)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString(reason))));
    }
}
