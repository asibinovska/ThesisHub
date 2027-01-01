package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.*;
import java.util.*;

import mk.thesishub.service.*;
import mk.thesishub.service.DraftService.Draft;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(
        properties = {
                "spring.flyway.schemas=hub_v9_test",
                "thesishub.sample-workflows=true",
                "spring.jpa.properties.hibernate.default_schema=hub_v9_test",
                "spring.datasource.hikari.schema=hub_v9_test"
        })
@AutoConfigureMockMvc
@Transactional
class GuideIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @Autowired
    DraftService service;
    @Autowired
    RecommendationService engine;
    @Autowired
    Hub hub;
    Map<String, String> labels = Map.of("PRACTICAL", "Практична");

    Draft draft() {
        Map<String, String> a = new HashMap<>();
        for (var f : Proposal.fields(a)) {
            if (f.min() > 0) {
                a.put(f.key(), "Проверка на пристапност на студентски портали.");
            }
        }
        a.putAll(
                Map.of(
                        "area",
                        "1",
                        "kind",
                        "PRACTICAL",
                        "type",
                        "Веб-апликација",
                        "tech",
                        "Java",
                        "time",
                        "4",
                        "outputs",
                        "Прототип",
                        "mentor",
                        "2",
                        "title",
                        "Достапност на портали"));
        return new Draft(UUID.randomUUID(), a, 3, LocalDateTime.now(), 0, null);
    }

    @Test
    void orderedAvailable() {
        var c = hub.read("7");
        var rows = engine.rank(c, service.preferences(7L));
        assertTrue(rows.size() > 3);
        for (int i = 0; i < rows.size(); i++) {
            var r = rows.get(i);
            var t = r.topic();
            if (!t.idea() && !t.official()) {
                assertTrue(c.open(t.mentorId) && t.status.equals("AVAILABLE") && !c.applied(t.id));
            }
            if (i > 0) {
                assertTrue(rows.get(i - 1).raw() >= r.raw());
            }
        }
        assertEquals(
                89, rows.stream().filter(r -> r.topic().id == 9L).findFirst().orElseThrow().percent());
        var activeRows = engine.rank(hub.read("8"), service.preferences(7L));
        assertTrue(activeRows.stream().noneMatch(r -> r.topic().visible()));
        assertTrue(activeRows.stream().anyMatch(r -> r.topic().idea()));
    }

    @Test
    void routes() throws Exception {
        for (String url :
                List.of(
                        "/thesis-match",
                        "/thesis-builder",
                        "/thesis-match?reset=true",
                        "/student/drafts",
                        "/thesis-match/results",
                        "/topics/9",
                        "/student/profile",
                        "/student/dashboard")) {
            mvc.perform(get(url).with(user("7").roles("STUDENT"))).andExpect(status().isOk());
        }
        mvc.perform(get("/thesis-builder").with(user("2").roles("MENTOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/thesis-match").with(user("1").roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(post("/thesis-builder/start")).andExpect(status().isForbidden());
    }

    @Test
    void lifecycle() throws Exception {
        var student = user("7").roles("STUDENT");
        String url =
                mvc.perform(post("/thesis-builder/start").with(student).with(csrf()))
                        .andExpect(status().is3xxRedirection())
                        .andReturn()
                        .getResponse()
                        .getRedirectedUrl();
        var id = UUID.fromString(url.substring(url.lastIndexOf('/') + 1));
        mvc.perform(
                        post(url)
                                .with(student)
                                .with(csrf())
                                .param("revision", "0")
                                .param("n", "1")
                                .param("op", "save")
                                .param("title", "Идеја"))
                .andExpect(status().is3xxRedirection());
        var d = service.owned(7L, id);
        assertEquals("Идеја", d.name());
        assertTrue(d.percent() < 100);
        mvc.perform(get(url).with(student))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Идеја")));
        mvc.perform(get(url).with(user("8").roles("STUDENT"))).andExpect(status().isNotFound());
        mvc.perform(get(url + "/pdf").with(user("8").roles("STUDENT")))
                .andExpect(status().isNotFound());
        service.save(7L, d.change(Map.of("title", "Нова идеја"), 2));
        assertEquals("Нова идеја", service.owned(7L, id).name());
        service.remove(7L, id, 2);
        assertThrows(ResponseStatusException.class, () -> service.owned(7L, id));
    }

    @Test
    void document() throws Exception {
        var a = draft().answers();
        a.put("problem", "Проблем со пристапност. ".repeat(100));
        var doc = Proposal.document(a, hub.read("7"), labels);
        assertTrue(doc.stream().anyMatch(section -> section.heading().equals("Проблем")));
        assertEquals(100, Proposal.complete(a));
        byte[] data = new ProposalPdf().render("Ангела Сибиновска · 233033", doc);
        try (var pdf = org.apache.pdfbox.Loader.loadPDF(data)) {
            assertTrue(pdf.getNumberOfPages() > 1);
            var text = new org.apache.pdfbox.text.PDFTextStripper().getText(pdf);
            assertTrue(text.contains("Достапност на портали"));
            assertTrue(text.contains("Ангела Сибиновска"));
            assertTrue(text.contains("неофицијален"));
        }
    }

    void review(String actor, Long id, String action, String message) {
        var fields = new org.springframework.util.LinkedMultiValueMap<String, String>();
        fields.add("reviewRevision", Integer.toString(hub.read(actor).own(id).reviewRevision));
        fields.add("feedback", message);
        hub.write(actor, action, id, fields);
    }

    @Test
    void submit() throws Exception {
        var d = draft();
        service.create(7L, d);
        var id = service.send(7L, d.id(), 0, labels);
        var sent = service.owned(7L, d.id());
        assertEquals(id, sent.requestId());
        var original = hub.read("2").own(id).proposal;
        assertEquals("SUBMITTED", hub.read("2").own(id).status);
        assertTrue(original.contains("Краток опис"));
        assertThrows(IllegalArgumentException.class, () -> review("2", id, "accept", ""));
        assertThrows(ResponseStatusException.class, () -> review("3", id, "review", ""));
        assertThrows(IllegalArgumentException.class, () -> service.save(7L, sent.change(Map.of(), 1)));
        assertThrows(ResponseStatusException.class, () -> service.send(7L, d.id(), 0, labels));
        review("2", id, "review", "");
        assertThrows(IllegalArgumentException.class, () -> review("2", id, "correct", ""));
        review("2", id, "correct", "Прецизирај ја методологијата.");
        mvc.perform(get("/student/requests/" + id).with(user("7").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Уреди предлог")));
        var changed = new HashMap<>(sent.answers());
        changed.put("method", "Прецизирана методологија за процена на пристапноста.");
        service.save(7L, sent.change(changed, 3));
        assertEquals(original, hub.read("2").own(id).proposal);
        assertEquals(id, service.send(7L, d.id(), 2, labels));
        assertTrue(hub.read("2").own(id).proposal.contains("Прецизирана методологија"));
        var competing = draft();
        competing.answers().put("title", "Алтернативна тема за пристапност");
        service.create(7L, competing);
        Long other = service.send(7L, competing.id(), 0, labels);
        review("2", id, "review", "");
        int count = hub.read("2").topics.size();
        review("2", id, "accept", "Се согласувам со предложениот план.");
        var c = hub.read("7");
        assertEquals(id, c.active(7L).id);
        assertNull(c.active(7L).topicId);
        assertEquals("CLOSED", c.own(other).status);
        assertEquals("CLOSED", service.history(other).getLast().get("status"));
        assertEquals(count, c.topics.size());
        assertEquals(6, service.history(id).size());
        assertEquals(2, service.history(id).stream()
                .filter(e -> "SUBMITTED".equals(e.get("status")) && e.get("snapshot") != null).count());
        mvc.perform(get("/student/requests/" + id).with(user("7").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Твојот предлог е прифатен!")));
        mvc.perform(get("/mentor/requests/" + id + "/pdf").with(user("2").roles("MENTOR")))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));
        mvc.perform(get("/mentor/requests/" + id + "/pdf").with(user("3").roles("MENTOR")))
                .andExpect(status().isForbidden());
        review("2", id, "cancel", "Промена");
        assertNull(hub.read("7").active(7L));
    }

    @Test
    void selectionPrefillsOneDraftWithoutSubmitting() throws Exception {
        var topic = hub.read("7").published().stream().filter(t -> t.idea()).findFirst().orElseThrow();
        var student = user("7").roles("STUDENT");
        mvc.perform(get("/topics/" + topic.id + "/select-mentor").with(student)).andExpect(status().isOk());
        int count = hub.read("7").requests.size();
        var response = mvc.perform(post("/thesis-builder/start").with(student).with(csrf())
                        .param("topic", topic.id.toString()).param("mentor", "2"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse();
        var url = response.getRedirectedUrl();
        var id = UUID.fromString(url.substring(url.lastIndexOf('/') + 1));
        var draft = service.owned(7L, id);
        assertEquals(topic.title, draft.name());
        assertEquals(topic.id.toString(), draft.answers().get("sourceTopic"));
        assertEquals("2", draft.answers().get("mentor"));
        assertEquals(count, hub.read("7").requests.size());
        mvc.perform(get(url).with(student)).andExpect(status().isOk());
        mvc.perform(get("/thesis-builder/select-topic").param("mentor", "2").with(student))
                .andExpect(status().isOk());
    }

    @Test
    void rejectionAndWithdrawalAreTerminal() throws Exception {
        var rejected = draft();
        service.create(7L, rejected);
        Long id = service.send(7L, rejected.id(), 0, labels);
        review("2", id, "review", "");
        review("2", id, "reject", "Идејата е преширока.");
        mvc.perform(post("/student/requests/" + id + "/copy").with(user("7").roles("STUDENT")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        var withdrawn = draft();
        service.create(7L, withdrawn);
        Long other = service.send(7L, withdrawn.id(), 0, labels);
        review("7", other, "withdraw", "");
        assertEquals("REJECTED", hub.read("7").own(id).status);
        assertEquals("WITHDRAWN", hub.read("7").own(other).status);
        assertThrows(IllegalArgumentException.class, () -> review("2", other, "review", ""));
    }

    @Test
    void incomplete() {
        var d = draft();
        d.answers().remove("idea");
        service.create(7L, d);
        assertThrows(IllegalArgumentException.class, () -> service.send(7L, d.id(), 0, labels));
    }

    @Test
    void referenceBlocked() {
        var d = draft();
        d.answers().put("mentor", hub.read("7").professors().getFirst().id.toString());
        service.create(7L, d);
        assertThrows(IllegalArgumentException.class, () -> service.send(7L, d.id(), 0, labels));
    }
}
