package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Two open tabs: the second one submits a form that no longer matches the stored state. */
@SpringBootTest(properties = {
    "spring.flyway.schemas=stale_forms", "spring.jpa.properties.hibernate.default_schema=stale_forms",
    "spring.datasource.hikari.schema=stale_forms", "thesishub.sample-workflows=true"
})
@AutoConfigureMockMvc
@Transactional
class StaleFormIT extends IsolatedDatabaseIT {
  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate db;
  @Autowired jakarta.persistence.EntityManager em;

  /** Submits a form and opens the page the browser is redirected to, with its flash messages. */
  private String submitAndFollow(long actor, String role, String url, String... params) throws Exception {
    var form = post(url).with(user(String.valueOf(actor)).roles(role)).with(csrf());
    for (int i = 0; i < params.length; i += 2) form.param(params[i], params[i + 1]);
    var redirect = mvc.perform(form).andExpect(status().is3xxRedirection()).andReturn();
    em.flush();
    em.clear();
    return mvc.perform(get(redirect.getResponse().getRedirectedUrl())
            .with(user(String.valueOf(actor)).roles(role)).flashAttrs(redirect.getFlashMap()))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  }

  private Map<String, Object> request(long id) {
    return db.queryForMap("select * from requests where id=?", id);
  }

  private long events(long id) {
    return db.queryForObject("select count(*) from proposal_events where request_id=?", Long.class, id);
  }

  @Test
  @DisplayName("D-01: започнување разгледување од застарен таб")
  void staleReviewStartShowsMessageInsteadOfServerError() throws Exception {
    String revision = request(4).get("review_revision").toString();
    String url = "/mentor/requests/4";
    submitAndFollow(2, "MENTOR", url, "action", "review", "key", "4", "reviewRevision", revision);
    var stored = request(4);
    long history = events(4);
    assertEquals("UNDER_REVIEW", stored.get("status"));

    String page = submitAndFollow(2, "MENTOR", url, "action", "review", "key", "4", "reviewRevision", revision);

    assertTrue(page.contains("Барањето во меѓувреме е изменето. Прикажана е последната состојба."), "Недостига порака");
    assertTrue(page.contains("value=\"accept\""), "Се прикажува тековната состојба");
    assertEquals(stored, request(4));
    assertEquals(history, events(4));
  }

  private String revision(long id) {
    em.flush();
    return request(id).get("review_revision").toString();
  }

  private void act(long actor, String role, long id, String action, String... more) throws Exception {
    var params = new java.util.ArrayList<>(java.util.List.of("action", action, "key", String.valueOf(id),
        "reviewRevision", revision(id)));
    params.addAll(java.util.List.of(more));
    submitAndFollow(actor, role, "/" + role.toLowerCase() + "/requests/" + id, params.toArray(String[]::new));
  }

  @ParameterizedTest(name = "застарено дејство: {0}")
  @CsvSource({"review,MENTOR", "correct,MENTOR", "reject,MENTOR", "accept,MENTOR", "withdraw,STUDENT",
      "resubmit,STUDENT", "cancel,MENTOR", "cancel,STUDENT", "confirmReady,STUDENT"})
  void staleActionNeverChangesTheRequest(String action, String role) throws Exception {
    // Bring request 4 (student 7, mentor 2, topic 1) to the state in which the action is offered.
    if (!java.util.Set.of("review", "withdraw").contains(action)) act(2, "MENTOR", 4, "review");
    if (action.equals("resubmit")) act(2, "MENTOR", 4, "correct", "feedback", "Дополни");
    if (java.util.Set.of("cancel", "confirmReady").contains(action)) act(2, "MENTOR", 4, "accept");
    var stored = request(4);
    long history = events(4);
    String stale = String.valueOf(((Number) stored.get("review_revision")).intValue() - 1);

    String page = submitAndFollow(role.equals("MENTOR") ? 2 : 7, role, "/" + role.toLowerCase() + "/requests/4",
        "action", action, "key", "4", "reviewRevision", stale,
        "feedback", "Текст", "motivation", "Мотив", "experience", "Java");

    assertTrue(page.contains("Барањето во меѓувреме е изменето."), "Недостига порака");
    assertEquals(stored, request(4));
    assertEquals(history, events(4));
  }

  @Test
  void applyingForATopicAssignedMeanwhileReturnsToTheTopic() throws Exception {
    act(2, "MENTOR", 5, "review");
    act(2, "MENTOR", 5, "accept");
    String page = submitAndFollow(14, "STUDENT", "/student/topics/1/apply",
        "action", "apply", "key", "1", "motivation", "Мотив", "experience", "Java");
    assertTrue(page.contains("Темата моментално не прима апликации."), "Недостига порака");
    assertEquals(0, db.queryForObject("select count(*) from requests where student_id=14 and topic_id=1", Long.class));
  }

  @Test
  void applyingForATopicArchivedMeanwhileReturnsToTheCatalogue() throws Exception {
    submitAndFollow(2, "MENTOR", "/mentor/topics", "action", "archive", "key", "1", "reason", "Измена",
        "version", db.queryForObject("select version from topics where id=1", String.class));
    String page = submitAndFollow(14, "STUDENT", "/student/topics/1/apply",
        "action", "apply", "key", "1", "motivation", "Мотив", "experience", "Java");
    assertTrue(page.contains("Темата моментално не прима апликации."), "Недостига порака");
  }

  @Test
  void savingATopicThatReceivedAnApplicationReturnsToTheTopicList() throws Exception {
    var stored = db.queryForMap("select * from topics where id=1");
    String page = submitAndFollow(2, "MENTOR", "/mentor/topics/1/edit", "action", "save", "key", "1",
        "version", stored.get("version").toString(), "title", "Променет наслов", "area", "1");
    assertTrue(page.contains("Темата има активни апликации."), "Недостига порака");
    assertEquals(stored, db.queryForMap("select * from topics where id=1"));
  }

  @Test
  void savingAnOutdatedTopicFormKeepsTheNewerVersion() throws Exception {
    db.update("update topics set version=version+1, title='Понова верзија' where id=2");
    em.clear();
    var stored = db.queryForMap("select * from topics where id=2");
    String page = submitAndFollow(2, "MENTOR", "/mentor/topics/2/edit", "action", "save", "key", "2",
        "version", "0", "title", "Застарен наслов", "area", stored.get("area_id").toString());
    assertTrue(page.contains("Темата во меѓувреме е изменета."), "Недостига порака");
    assertEquals(stored, db.queryForMap("select * from topics where id=2"));
  }

  @Test
  void sendingADraftTwiceOpensTheExistingRequest() throws Exception {
    var id = java.util.UUID.randomUUID();
    db.update("insert into thesis_drafts(id,student_id,answers,step,request_id) select ?,student_id,'{}',3,id from requests where id=13 "
        + "and not exists(select 1 from thesis_drafts where request_id=13)", id);
    String draft = db.queryForObject("select id::text from thesis_drafts where request_id=13", String.class);
    var stored = request(13);
    String page = submitAndFollow(12, "STUDENT", "/thesis-builder/" + draft, "op", "send", "n", "3", "revision", "0");
    assertTrue(page.contains("Предлогот веќе е поднесен."), "Недостига порака");
    assertEquals(stored, request(13));
    assertEquals(1, db.queryForObject("select count(*) from requests where student_id=12 and mentor_id=2", Long.class));
  }
}
