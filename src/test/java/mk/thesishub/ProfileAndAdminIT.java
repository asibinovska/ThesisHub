package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Account settings, catalogue administration and the rules about named academic profiles. */
class ProfileAndAdminIT extends WebFlowIT {
    static final String SAVED = "Промените се успешно зачувани.";

    @Test
    void studentEditsTheirProfile() throws Exception {
        String text = submitAndFollow(7, "STUDENT", "/student/profile", "action", "profile", "first", "Мила",
                "last", "Нова", "program", "Софтверско инженерство", "interests", "Тестирање\nБази", "index", "111111",
                "role", "ADMIN");
        assertTrue(text.contains(SAVED) && text.contains("value=\"Нова\"") && text.contains("Тестирање"));
        assertEquals("290007 STUDENT",
                value("select student_index||' '||role from students join users using(id) where id=7"));
    }

    @Test
    void failedProfileEditKeepsTheTypedValues() throws Exception {
        String text = submitAndFollow(7, "STUDENT", "/student/profile", "action", "profile", "first", " ",
                "last", "Внесено", "program", "ПИТ");
        assertTrue(text.contains("Пополнете ги сите задолжителни полиња.") && text.contains("value=\"Внесено\""));
    }

    @Test
    void mentorEditsTheirProfileAndPausesRequests() throws Exception {
        String[] form = {"action", "profile", "first", "Теа", "last", "Јаснова", "degree", "Доцент", "bio",
                "Кратка биографија",
                "contact", "tea@example.test"};
        String saved = submit(6, "/mentor/profile", form, "1", "5");
        assertTrue(saved.contains(SAVED), saved.replaceAll("(?s).*role=\"alert\"([^<]*)<.*", "$1"));
        assertEquals("Доцент false", value("select degree||' '||accepting from mentors where id=6"));
        assertTrue(page(7, "STUDENT", "/mentors/6").contains("Кратка биографија"));
        form[11] = "ne-e-adresa";
        assertTrue(submit(6, "/mentor/profile", form, "1", "5").contains("Невалидна контактна адреса."));
    }

    @Test
    void mentorCannotDropAnAreaThatStillHasTopics() throws Exception {
        String[] form = {"action", "profile", "first", "Илина", "last", "Ветрова", "degree", "Доцент"};
        assertTrue(submit(2, "/mentor/profile", form, "1").contains(
                "Прво премести ги или архивирај ги темите од оваа област."));
        assertEquals("2", value("select count(*) from mentor_areas where mentor_id=2"));
    }

    private String submit(long actor, String url, String[] form, String... areas) throws Exception {
        var all = new java.util.ArrayList<>(java.util.List.of(form));
        for (String area : areas) {
            all.add("areas");
            all.add(area);
        }
        return submitAndFollow(actor, "MENTOR", url, all.toArray(String[]::new));
    }

    @Test
    void passwordChangeReplacesTheOldPassword() throws Exception {
        String wrong = submitAndFollow(7, "STUDENT", "/password", "action", "password", "current", "pogresna1",
                "password", "NovaLozinka1!", "confirm", "NovaLozinka1!");
        assertTrue(wrong.contains("Тековната лозинка е неточна."));
        String mismatch = submitAndFollow(7, "STUDENT", "/password", "action", "password", "current", "StudentDemo123!",
                "password", "NovaLozinka1!", "confirm", "DrugaLozinka1!");
        assertTrue(mismatch.contains("Лозинките не се совпаѓаат."));
        assertTrue(submitAndFollow(7, "STUDENT", "/password", "action", "password", "current", "StudentDemo123!",
                "password", "NovaLozinka1!", "confirm", "NovaLozinka1!").contains(SAVED));
        mvc.perform(formLogin().user("student@thesishub.example").password("StudentDemo123!"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin().user("student@thesishub.example").password("NovaLozinka1!")).andExpect(authenticated());
    }

    private String technology(String name, String... more) throws Exception {
        var form = new java.util.ArrayList<>(java.util.List.of("name", name));
        form.addAll(java.util.List.of(more));
        return submitAndFollow(1, "ADMIN", "/admin/technologies", form.toArray(String[]::new));
    }

    @Test
    void technologiesAreAddedDeactivatedAndProtectedWhileInUse() throws Exception {
        assertTrue(technology("Quarkus QA", "category", "Рамки").contains("Каталогот со технологии е ажуриран."));
        assertTrue(technology("Quarkus QA", "category", "Рамки").contains("Технологијата веќе постои."));
        assertTrue(guest("/thesis-match").contains("Quarkus QA"));
        technology("Quarkus QA", "toggle", "true");
        assertFalse(guest("/thesis-match").contains("Quarkus QA"));
        assertTrue(technology("Java", "toggle", "true").contains("Непозната технологија или технологија во употреба."));
        assertEquals("true", value("select active::text from technologies where name='Java'"));
        assertTrue(technology("А, Б", "category", "Рамки").contains("Провери го името на технологијата."));
    }

    @Test
    void linkedMentorAccountReceivesProposalsForItsPublicProfile() throws Exception {
        String professor = value("select id::text from mentors where contact='ivan.kitanovski@finki.ukim.mk'");
        submitAndFollow(1, "ADMIN", "/admin/users/new", "action", "newMentor", "first", "Тест", "last", "Ментор",
                "email", "nov-mentor@example.test", "degree", "Доцент", "areas", "1", "password", "TestPass1!");
        String account = value("select id::text from users where email='nov-mentor@example.test'");
        mvc.perform(formLogin().user("nov-mentor@example.test").password("TestPass1!"))
                .andExpect(authenticated().withRoles("MENTOR"));
        assertTrue(submitAndFollow(1, "ADMIN", "/admin/users/" + account, "action", "linkProfile", "key", account,
                "profile", professor).contains("Поврзан академски профил"));
        mvc.perform(get("/mentors/" + account)).andExpect(redirectedUrl("/mentors/" + professor));
        assertTrue(guest("/mentors?q=Китановски").contains("Прима барања во ThesisHub"));
        mvc.perform(post("/admin/users/2").with(user("1").roles("ADMIN")).with(csrf()).param("action", "linkProfile")
                .param("key", "2").param("profile", professor)).andExpect(status().isForbidden());
    }

    @Test
    void catalogueIdeaIsCreatedEditedAndValidated() throws Exception {
        String[] idea = {"type", "idea", "key", "0", "title", "QA идеја", "description", "Опис", "summary", "Кратко",
                "objective", "Цел", "requirements", "Знаења", "outcome", "Исход", "tech", "java", "kind", "RESEARCH",
                "difficulty", "ADVANCED", "months", "5", "area", "1"};
        assertTrue(submitAndFollow(1, "ADMIN", "/admin/catalog", idea).contains("Записот е ажуриран."));
        assertEquals("IDEA Java", value("select status||' '||tech from topics where title='QA идеја'"),
                "Технологијата е сведена на името од каталогот");
        assertTrue(submitAndFollow(1, "ADMIN", "/admin/catalog", idea).contains("Веќе постои тема со овој наслов."));
        String id = value("select id::text from topics where title='QA идеја'");
        assertTrue(guest("/topics/" + id).contains("Илустративна идеја"));
        idea[3] = id;
        idea[5] = "QA идеја 2";
        assertEquals("months", idea[22]);
        idea[23] = "37";
        assertTrue(
                submitAndFollow(1, "ADMIN", "/admin/catalog", idea).contains("Внеси времетраење од 1 до 36 месеци."));
        assertEquals("1", value("select count(*) from topics where title='QA идеја'"));
    }

    @Test
    void officialTopicNeedsAFacultySource() throws Exception {
        String professor = value("select min(id)::text from mentors where source is not null");
        String[] topic = {"type", "official", "key", "0", "title", "QA официјална", "description", "Опис", "summary",
                "Кратко",
                "objective", "Цел", "requirements", "Знаења", "outcome", "Исход", "tech", "Java", "kind", "RESEARCH",
                "difficulty", "ADVANCED", "months", "5", "area", "1", "author", professor, "source",
                "https://example.org/tema"};
        assertTrue(
                submitAndFollow(1, "ADMIN", "/admin/catalog", topic).contains("Внеси конкретен HTTPS извор од ФИНКИ."));
        assertEquals("0", value("select count(*) from topics where title='QA официјална'"));
    }

    @Test
    void areaIsAddedRenamedAndToggled() throws Exception {
        assertTrue(submitAndFollow(1, "ADMIN", "/admin/areas", "action", "area", "name", "QA област", "description",
                "О").contains("QA област"));
        String id = value("select id::text from areas where name='QA област'");
        assertTrue(submitAndFollow(1, "ADMIN", "/admin/areas", "action", "area", "name", "qa ОБЛАСТ").contains(
                "Областа веќе постои."));
        submitAndFollow(1, "ADMIN", "/admin/areas", "action", "toggleArea", "key", id);
        assertEquals("false", value("select active::text from areas where id=?", Long.valueOf(id)));
    }

    @Test
    void administratorCannotDeactivateThemselvesOrABusyUser() throws Exception {
        mvc.perform(post("/admin/users").with(user("1").roles("ADMIN")).with(csrf()).param("action", "toggleUser")
                        .param("key", "1"))
                .andExpect(status().isForbidden());
        assertTrue(submitAndFollow(1, "ADMIN", "/admin/users", "action", "toggleUser", "key", "7")
                .contains("Прво обработете ги барањата и активните договори."));
        assertEquals("true", value("select active::text from users where id=7"));
    }

    // ---------- Named people ----------

    @Test
    void ivanKitanovskiIsASearchablePublicMentor() throws Exception {
        String text = guest("/mentors?q=Китановски");
        assertTrue(text.contains("Иван Китановски"));
        String id = value("select id::text from mentors where contact='ivan.kitanovski@finki.ukim.mk'");
        assertTrue(text.contains("/mentors/" + id));
        assertTrue(guest("/mentors/" + id).contains("Иван Китановски"));
    }

    @ParameterizedTest(name = "Марко Петров не е ментор на {0}")
    @CsvSource({"/mentors", "/mentors?q=Петров", "/mentors?q=Марко", "/mentors?mode=demo", "/topics",
            "/thesis-builder/select-topic",
            "/topics/{idea}/select-mentor", "/topics/{idea}/select-mentor?q=Петров", "/", "/thesis-match"})
    void markoPetrovNeverAppearsAsAMentor(String path) throws Exception {
        String idea = value("select min(id)::text from topics where status='IDEA'");
        assertFalse(guest(path.replace("{idea}", idea)).contains("Марко Петров"));
    }

    @Test
    void markoPetrovIsMentionedOnlyAsAcademicSupport() throws Exception {
        assertEquals("0", value("select count(*) from users where first_name||' '||last_name='Марко Петров'"));
        String about = guest("/about");
        assertTrue(about.matches("(?s).*Академска поддршка</small>\\s*<a[^>]*>Марко Петров</a>.*"));
        assertEquals(1, count(about, "Марко Петров"));
    }
}
