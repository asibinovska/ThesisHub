package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpSession;

/** Authentication, roles, ownership and malformed input. */
class AccessIT extends WebFlowIT {
    static final Map<String, String> IDS = Map.of("STUDENT", "7", "MENTOR", "2", "ADMIN", "1");

    @ParameterizedTest(name = "{0} само за {1}")
    @CsvSource({"/student/dashboard,STUDENT", "/student/profile,STUDENT", "/student/requests,STUDENT",
            "/student/requests/4,STUDENT", "/student/drafts,STUDENT", "/student/topics/2/apply,STUDENT",
            "/mentor/dashboard,MENTOR", "/mentor/profile,MENTOR", "/mentor/topics,MENTOR", "/mentor/topics/new,MENTOR",
            "/mentor/topics/2/edit,MENTOR", "/mentor/requests,MENTOR", "/mentor/requests/4,MENTOR",
            "/mentor/agreements,MENTOR",
            "/admin/dashboard,ADMIN", "/admin/users,ADMIN", "/admin/users/7,ADMIN", "/admin/users/new,ADMIN",
            "/admin/areas,ADMIN", "/admin/technologies,ADMIN", "/admin/catalog,ADMIN", "/admin/profile,ADMIN"})
    void routeBelongsToOneRole(String path, String owner) throws Exception {
        mvc.perform(get(path)).andExpect(redirectedUrlPattern("**/login"));
        for (var entry : IDS.entrySet()) {
            mvc.perform(get(path).with(user(entry.getValue()).roles(entry.getKey())))
                    .andExpect(status().is(entry.getKey().equals(owner) ? 200 : 403));
        }
    }

    @ParameterizedTest(name = "без CSRF: {0}")
    @ValueSource(strings = {"/register", "/login", "/logout", "/password", "/student/profile", "/student/requests/4",
            "/student/requests/4/copy", "/mentor/requests/4", "/mentor/topics", "/mentor/topics/new", "/admin/users",
            "/admin/areas", "/admin/technologies", "/admin/catalog", "/thesis-match", "/thesis-match/save",
            "/thesis-builder/start"})
    void everyMutationNeedsACsrfToken(String path) throws Exception {
        String role = path.startsWith("/mentor") ? "MENTOR" : path.startsWith("/admin") ? "ADMIN" : "STUDENT";
        mvc.perform(post(path).with(user(IDS.get(role)).roles(role)).param("action", "profile"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginAcceptsTheEmailInAnyCaseAndLogoutEndsTheSession() throws Exception {
        var login = mvc.perform(formLogin().user(" Student@ThesisHub.example ").password("StudentDemo123!"))
                .andExpect(authenticated().withUsername("7")).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession();
        mvc.perform(get("/student/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/"));
        assertTrue(session.isInvalid());
        mvc.perform(get("/student/dashboard")).andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest(name = "најава: {0}")
    @CsvSource({"student@thesishub.example,wrong", "nepostoi@example.test,StudentDemo123!", "'',''",
            "ivan.kitanovski@finki.ukim.mk,StudentDemo123!"})
    void invalidLoginIsRefusedWithTheSameAnswer(String email, String password) throws Exception {
        mvc.perform(formLogin().user(email).password(password))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        assertTrue(guest("/login?error=").contains("Неточни податоци или недостапна сметка."));
    }

    String register(String email, String index, String password, String confirm) throws Exception {
        var result = mvc.perform(post("/register").with(csrf()).param("action", "register").param("first", "Тест")
                        .param("last", "Студент").param("program", "ПИТ").param("index", index).param("email", email)
                        .param("password", password).param("confirm", confirm)).andExpect(status().is3xxRedirection())
                .andReturn();
        return String.valueOf(result.getFlashMap().getOrDefault("problem", "OK"));
    }

    @ParameterizedTest(name = "регистрација: {4}")
    @CsvSource({
            "STUDENT@thesishub.example,970001,TestPass1!,TestPass1!,Адресата веќе се користи.",
            "nov@example.test,290007,TestPass1!,TestPass1!,Индексот е веќе регистриран.",
            "nov@example.test,12a456,TestPass1!,TestPass1!,Индексот треба да има шест цифри.",
            "ne-e-adresa,970001,TestPass1!,TestPass1!,Внеси валидна електронска адреса.",
            "nov@example.test,970001,TestPass1!,TestPass2!,Лозинките не се совпаѓаат.",
            "nov@example.test,970001,kratka,kratka,Лозинката мора да содржи најмалку 8 знаци и најмногу 72 бајти."})
    void invalidRegistrationExplainsTheProblem(String email, String index, String password, String confirm,
            String message)
            throws Exception {
        assertEquals(message, register(email, index, password, confirm));
    }

    @Test
    void registrationAlwaysCreatesAStudent() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("action", "register").param("first", "Тест").param("last", "Т")
                        .param("program", "ПИТ").param("index", "970002").param("email", "uloga@example.test")
                        .param("role", "ADMIN")
                        .param("password", "TestPass1!").param("confirm", "TestPass1!"))
                .andExpect(flash().attributeExists("success"));
        assertEquals("STUDENT", value("select role from users where email='uloga@example.test'"));
    }

    @ParameterizedTest(name = "{0} не постои")
    @ValueSource(strings = {"/topics/999999", "/mentors/999999", "/thesis-builder/00000000-0000-0000-0000-000000000000",
            "/topics/999999/select-mentor"})
    void unknownPublicRecordIsNotFound(String path) throws Exception {
        mvc.perform(get(path).with(user("7").roles("STUDENT"))).andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "неисправен идентификатор {0}")
    @ValueSource(strings = {"/topics/abc", "/mentors/99999999999999999999", "/thesis-builder/abc",
            "/topics/1/select-mentor?mentor=abc"})
    void malformedIdentifierIsABadRequest(String path) throws Exception {
        mvc.perform(get(path).with(user("7").roles("STUDENT"))).andExpect(status().isBadRequest());
    }

    @Test
    void foreignRecordsStayPrivate() throws Exception {
        mvc.perform(get("/student/requests/999999").with(user("7").roles("STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/student/requests/5/pdf").with(user("7").roles("STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/mentor/topics/3").with(user("2").roles("MENTOR"))).andExpect(status().isForbidden());
        mvc.perform(post("/student/requests/13/copy").with(user("7").roles("STUDENT")).with(csrf()))
                .andExpect(status().isForbidden());
        String draft = value("select id::text from thesis_drafts where student_id=12 limit 1");
        mvc.perform(get("/thesis-builder/" + draft).with(user("7").roles("STUDENT"))).andExpect(status().isNotFound());
        mvc.perform(post("/thesis-builder/" + draft).with(user("7").roles("STUDENT")).with(csrf())
                .param("op", "save").param("n", "1").param("revision", "0")).andExpect(status().isNotFound());
    }

    @Test
    void draftTopicIsVisibleOnlyToItsAuthor() throws Exception {
        db.update("update topics set status='DRAFT' where id=2");
        mvc.perform(get("/topics/2")).andExpect(status().isNotFound());
        mvc.perform(get("/student/topics/2/apply").with(user("7").roles("STUDENT"))).andExpect(status().isNotFound());
        mvc.perform(get("/mentor/topics/2").with(user("2").roles("MENTOR"))).andExpect(status().isOk());
    }

    @ParameterizedTest(name = "дуплиран параметар {1} на {0}")
    @CsvSource({"/mentor/requests/4,action,MENTOR", "/mentor/requests/4,reviewRevision,MENTOR",
            "/mentor/requests/4,key,MENTOR",
            "/student/profile,first,STUDENT", "/mentor/topics,version,MENTOR", "/thesis-match,kind,STUDENT",
            "/mentor/requests/4,tech,MENTOR"})
    void repeatedScalarParameterIsRejected(String path, String name, String role) throws Exception {
        mvc.perform(post(path).with(user(IDS.get(role)).roles(role)).with(csrf()).param(name, "1", "2"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requestActionIsMandatory() throws Exception {
        mvc.perform(post("/mentor/requests/4").with(user("2").roles("MENTOR")).with(csrf()).param("key", "4"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/mentor/requests/4").with(user("2").roles("MENTOR")).with(csrf()).param("key", "4")
                .param("action", "obrisi")).andExpect(status().isForbidden());
        assertEquals("0", value("select review_revision::text from requests where id=4"));
    }

    @Test
    void deactivatedAccountLosesAccessImmediately() throws Exception {
        db.update("update users set active=false where id=14");
        mvc.perform(formLogin().user("student8@thesishub.example").password("StudentDemo123!"))
                .andExpect(unauthenticated());
        mvc.perform(get("/student/dashboard").with(user("14").roles("STUDENT"))).andExpect(status().isForbidden());
    }
}
