package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** What the user reads: guidance, history wording, headings and form hints. */
class PresentationIT extends WebFlowIT {
    static final String PROCEDURE = "https://finki.ukim.mk/procedura-za-diplomska-rabota/";

    static String agreementPanel(String page) {
        int from = page.indexOf("agreement-panel");
        assertTrue(from > 0, "Нема панел за согласност");
        return page.substring(from, page.indexOf("</section>", from));
    }

    static String history(String page) {
        return page.substring(page.indexOf("proposal-history-section"));
    }

    @Test
    @DisplayName("D-02: официјалната постапка останува видлива по завршена согласност")
    void officialProcedureStaysVisibleAfterCompletion() throws Exception {
        act(2, "MENTOR", 4, "review");
        act(2, "MENTOR", 4, "accept");
        assertTrue(agreementPanel(page(7, "STUDENT", "/student/requests/4")).contains(PROCEDURE));
        act(7, "STUDENT", 4, "confirmReady");
        act(2, "MENTOR", 4, "confirmReady");
        assertEquals("COMPLETED", value("select agreement from requests where id=4"));
        for (String role : List.of("STUDENT", "MENTOR")) {
            String panel = agreementPanel(
                    page(role.equals("STUDENT") ? 7 : 2, role, "/" + role.toLowerCase() + "/requests/4"));
            assertTrue(panel.contains(PROCEDURE), role + ": недостига линк");
            assertTrue(panel.contains("Што следува?"), role + ": недостига насока");
            assertTrue(panel.contains("Ова не е официјално одобрение од факултетот."), role);
        }
    }

    @Test
    @DisplayName("D-02: откажана согласност не нуди официјално пријавување")
    void cancelledAgreementDoesNotSuggestRegistration() throws Exception {
        act(2, "MENTOR", 4, "review");
        act(2, "MENTOR", 4, "accept");
        act(7, "STUDENT", 4, "cancel", "feedback", "Промена");
        assertFalse(agreementPanel(page(7, "STUDENT", "/student/requests/4")).contains(PROCEDURE));
    }

    @Test
    @DisplayName("D-03: историјата нема внатрешни статуси, ниту кај старите записи")
    void historyHidesInternalStatuses() throws Exception {
        act(2, "MENTOR", 4, "review");
        act(2, "MENTOR", 4, "accept");
        String text = history(page(7, "STUDENT", "/student/requests/4"));
        assertTrue(text.contains("Менторот започна со разгледување на предлогот."));
        assertTrue(text.contains("Менторот го прифати предлогот."));
        assertFalse(text.contains(">ACCEPTED<"), "Внатрешен статус во историјата");
        assertEquals("0", value("select count(*) from proposal_events where request_id=4 and message=status"));

        // Rows written before this correction keep their stored message.
        db.update("insert into proposal_events(request_id,actor_id,status,message) values(4,2,'ACCEPTED','ACCEPTED')");
        text = history(page(2, "MENTOR", "/mentor/requests/4"));
        assertEquals(2, count(text, "Менторот го прифати предлогот."));
        assertFalse(text.contains(">ACCEPTED<"), "Внатрешен статус во историјата");
    }

    @Test
    @DisplayName("D-04: записите од миграцијата имаат разбирлив опис и точен статус")
    void migratedHistoryIsReadable() throws Exception {
        assertEquals("Миграција V19 · претходна состојба PENDING",
                value("select message from proposal_events where request_id=4 order by id limit 1"));
        String text = history(page(7, "STUDENT", "/student/requests/4"));
        assertFalse(text.contains("Миграција"));
        assertFalse(text.contains("PENDING ") || text.contains("PENDING<"));
        assertTrue(text.contains("Барањето е пренесено од претходната верзија на ThesisHub."));
        assertTrue(text.contains("<strong>Поднесено</strong>"), "Непрегледано барање не е „Во разгледување“");
    }

    @Test
    @DisplayName("D-07: бројот на верзија се прикажува еднаш")
    void requestCardShowsVersionOnce() throws Exception {
        db.update("delete from thesis_drafts where request_id=13");
        String text = page(12, "STUDENT", "/student/requests").replaceAll("\\s+", " ");
        int cards = count(text, "request-tag-version");
        assertTrue(cards > 0);
        assertEquals(cards, count(text.toLowerCase(), "поднесена верзија"));
    }

    @Test
    @DisplayName("D-08: Thesis Builder најавува исти чекори како што има")
    void builderLandingMatchesTheRealSteps() throws Exception {
        String text = guest("/thesis-builder");
        for (String step : List.of("Дефинирај ја твојата тема", "Избери потенцијален ментор", "Преглед на предлогот")) {
            assertTrue(text.contains(step), step);
        }
        assertTrue(text.contains("03") && !text.contains(">04<"), "Точно три чекори");
    }

    @ParameterizedTest(name = "D-10: {0}")
    @ValueSource(strings = {"не е адреса", "http://finki.ukim.mk/x", "https://example.org/x", "ht tp://x", "https://"})
    void invalidSourceHasMacedonianMessage(String source) throws Exception {
        String profile = value("select min(id) from mentors where source is not null and academic is not null");
        String text = submitAndFollow(1, "ADMIN", "/admin/catalog", "type", "profile", "key", profile,
                "description", "Опис", "interests", "Интерес", "profileSource", source);
        assertTrue(text.contains("Внеси конкретен HTTPS извор од ФИНКИ."));
    }

    @Test
    @DisplayName("D-11: почетната и „За платформата“ не прикажуваат различен број под ист назив")
    void areaCountsAgree() throws Exception {
        var number = Pattern.compile("<b>(\\d+)</b>\\s*Академски области");
        var seen = new java.util.HashSet<String>();
        for (String path : List.of("/", "/about")) {
            var found = number.matcher(guest(path));
            while (found.find()) {
                seen.add(found.group(1));
            }
        }
        assertTrue(seen.size() <= 1, "Различни бројки: " + seen);
    }

    @ParameterizedTest(name = "D-12: {0} {1}")
    @CsvSource({"0,/login", "0,/register", "0,/", "0,/about", "0,/topics", "0,/topics/2", "0,/mentors",
            "0,/thesis-match",
            "0,/thesis-builder", "7,/student/dashboard", "7,/student/profile", "7,/student/requests",
            "7,/student/requests/4",
            "7,/student/topics/2/apply", "2,/mentor/dashboard", "2,/mentor/profile", "2,/mentor/topics",
            "2,/mentor/topics/new",
            "2,/mentor/requests", "2,/mentor/agreements", "1,/admin/dashboard", "1,/admin/profile", "1,/admin/users",
            "1,/admin/users/new", "1,/admin/users/7", "1,/admin/users/7/edit", "1,/admin/areas",
            "1,/admin/technologies",
            "1,/admin/catalog"})
    void pageHasOneMainHeadingAndItsOwnTitle(int actor, String path) throws Exception {
        String text =
                actor == 0 ? guest(path) : page(actor, actor == 7 ? "STUDENT" : actor == 2 ? "MENTOR" : "ADMIN", path);
        assertEquals(1, count(text, "<h1"), "Број на h1");
        String title = text.substring(text.indexOf("<title>") + 7, text.indexOf("</title>"));
        assertTrue(title.contains("ThesisHub"), title);
        if (!path.equals("/")) {
            assertNotEquals("ThesisHub · Дипломски теми и ментори", title);
        }
        assertTrue(text.contains("href=\"#content\"") && text.contains("id=\"content\""), "Прескокни до содржината");
    }

    @Test
    @DisplayName("D-12: полињата за сметка се препознатливи за менаџер на лозинки")
    void accountFieldsHaveAutocomplete() throws Exception {
        String login = guest("/login");
        assertTrue(login.contains("autocomplete=\"username\"") && login.contains("autocomplete=\"current-password\""));
        assertEquals(2, count(guest("/register"), "autocomplete=\"new-password\""));
        String profile = page(7, "STUDENT", "/student/profile");
        assertEquals(1, count(profile, "autocomplete=\"current-password\""));
        assertEquals(2, count(profile, "autocomplete=\"new-password\""));
    }

    @Test
    @DisplayName("D-12: тековната страница во каталогот е означена")
    void pagerMarksTheCurrentPage() throws Exception {
        assertEquals(1, count(guest("/topics?p=2"), "aria-current=\"page\""));
    }

    @Test
    void mentorFeedbackKeepsItsLineBreaksInTheDraft() throws Exception {
        act(2, "MENTOR", 13, "review");
        act(2, "MENTOR", 13, "correct", "feedback", "Прво\nВторо");
        String draft = value("select id::text from thesis_drafts where request_id=13");
        assertTrue(page(12, "STUDENT", "/thesis-builder/" + draft).matches(
                "(?s).*<p class=\"topic-note multiline\">[^\n]*Прво\nВторо</p>.*"));
    }

    @Test
    @DisplayName("Секој настан од согласноста има свој назив и најновиот е прв")
    void historyNamesEveryEventDifferently() throws Exception {
        act(2, "MENTOR", 4, "review");
        act(2, "MENTOR", 4, "accept");
        act(7, "STUDENT", 4, "confirmReady");
        act(2, "MENTOR", 4, "confirmReady");
        String text = history(page(7, "STUDENT", "/student/requests/4"));
        int previous = -1;
        for (String title : List.of("Завршена прелиминарна согласност", "Студентот потврди подготвеност",
                "Прифатен предлог", "Започнато разгледување", "Поднесено")) {
            int at = text.indexOf("<strong>" + title + "</strong>");
            assertTrue(at > previous, title);
            previous = at;
        }
    }

    @Test
    @DisplayName("Откажана согласност не се прикажува како прифатен предлог")
    void cancelledAgreementHasItsOwnEvent() throws Exception {
        act(2, "MENTOR", 4, "review");
        act(2, "MENTOR", 4, "accept");
        act(7, "STUDENT", 4, "cancel", "feedback", "Промена на темата");
        String text = history(page(2, "MENTOR", "/mentor/requests/4"));
        assertTrue(text.contains("<strong>Откажана согласност</strong>"));
        assertTrue(text.contains("Промена на темата"));
    }

    @Test
    @DisplayName("Активен филтер се отстранува со врска што ги задржува другите")
    void activeFiltersAreRemovableLinks() throws Exception {
        String text = mvc.perform(get(java.net.URI.create("/topics?area=1&level=ADVANCED&q=Java%20%26%20SQL")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(text.contains("href=\"/topics?level=ADVANCED&amp;q=Java%20%26%20SQL\""),
                "Областа не се отстранува сама");
        assertTrue(text.contains("„Java &amp; SQL“"));
    }

    @Test
    @DisplayName("Филтерот по ментор не открива име на студент")
    void mentorFilterDoesNotRevealStudents() throws Exception {
        String student = value("select first_name from users where id=7");
        assertFalse(guest("/topics?mentor=7").contains(student));
        assertTrue(guest("/topics?mentor=2").contains(value("select last_name from users where id=2")));
    }

    @Test
    @DisplayName("Почетната дозволува препораки без избрана технологија")
    void homeMatchAcceptsNoTechnology() throws Exception {
        var session = new org.springframework.mock.web.MockHttpSession();
        mvc.perform(post("/thesis-match").session(session).with(csrf()).param("area", "1").param("tech", "")
                        .param("kind", "PRACTICAL").param("level", "INTERMEDIATE").param("time", "6"))
                .andExpect(status().is3xxRedirection());
        String text = mvc.perform(get("/thesis-match/results").session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(text.contains("Твоите персонализирани препораки"));
        assertTrue(text.contains("Без искуство со технологии"));
    }

    @Test
    @DisplayName("„Чекаат одлука“ ги содржи само неодлучените предлози")
    void waitingFilterShowsUndecidedRequests() throws Exception {
        assertTrue(page(2, "MENTOR", "/mentor/requests?status=waiting").contains("/mentor/requests/4\""));
        act(2, "MENTOR", 4, "review");
        act(2, "MENTOR", 4, "correct", "feedback", "Дополни ја целта");
        assertFalse(page(2, "MENTOR", "/mentor/requests?status=waiting").contains("/mentor/requests/4\""));
    }

    @Test
    @DisplayName("Образложението на менторот не го менува називот на настанот")
    void feedbackTextDoesNotRenameTheEvent() throws Exception {
        act(2, "MENTOR", 4, "review");
        act(2, "MENTOR", 4, "reject", "feedback", "Нема услов за Завршена прелиминарна согласност.");
        String text = history(page(7, "STUDENT", "/student/requests/4"));
        assertTrue(text.contains("<strong>Одбиен предлог</strong>"));
        assertFalse(text.contains("<strong>Завршена прелиминарна согласност</strong>"));
    }

    @Test
    @DisplayName("Книгата на почетната ги прикажува вистинските теми, и без JavaScript")
    void homeBookShowsRealTopics() throws Exception {
        String text = guest("/");
        String book = text.substring(text.indexOf("class=\"folio"), text.indexOf("</section>"));
        int topics = count(book, "class=\"sheet\"");
        assertTrue(topics > 1 && topics <= 8, "Теми: " + topics);
        assertTrue(book.contains("01 / 0" + topics));
        assertEquals(topics, count(book, ">Погледни тема<"));
        assertEquals(topics, count(book, ">Опис на темата<"));
        assertTrue(book.contains("<li>Spring Boot</li>"), "Технологиите се одделни ознаки");
        assertEquals(topics, count(book.substring(book.indexOf("<noscript>")), "<a href=\"/topics/"));
        assertTrue(book.contains("Илустративна идеја") && book.contains("Прима апликации"), "Видот на темата се гледа");
        var ids = Pattern.compile("data-topic=\"(\\d+)\"").matcher(book);
        while (ids.find()) {
            long id = Long.parseLong(ids.group(1));
            assertTrue(book.contains(org.springframework.web.util.HtmlUtils.htmlEscape(
                    db.queryForObject("select title from topics where id=?", String.class, id))));
            assertNotEquals("DRAFT", db.queryForObject("select status from topics where id=?", String.class, id));
        }
    }

    @Test
    @DisplayName("Корицата го носи името само на најавен студент")
    void homeBookCarriesTheStudentName() throws Exception {
        String name = db.queryForObject("select first_name||' '||last_name from users where id=7", String.class);
        assertTrue(page(7, "STUDENT", "/").contains("class=\"b-name\">" + name));
        assertTrue(guest("/").contains("class=\"b-name\">Твоето име"));
        assertTrue(page(2, "MENTOR", "/").contains("class=\"b-name\">Твоето име"));
    }

    @Test
    @DisplayName("Областите на менторот се по македонска азбука, исти при секое освежување")
    void mentorAreasKeepTheMacedonianOrder() throws Exception {
        db.update("delete from mentor_areas where mentor_id=2");
        for (String name : List.of("Ќелии", "Ѓеодезија", "Училишта", "Кодови", "Темели", "Датотеки", "Јазици",
                "Европа", "Испити")) {
            db.update("insert into areas(name,description,active) values (?,'',true)", name);
            db.update("insert into mentor_areas select 2,id from areas where name=?", name);
        }
        String mentor = value("select last_name from users where id=2");
        for (int refresh = 1; refresh <= 3; refresh++) {
            assertTrue(plain("/mentors/2").contains(
                    "Датотеки Ѓеодезија Европа Испити Јазици Кодови Темели Ќелии Училишта"), "Профил, " + refresh);
            assertTrue(plain("/mentors?mode=demo&q=" + mentor).contains("Датотеки, Ѓеодезија, Европа и уште 6"),
                    "Листа, " + refresh);
            assertTrue(plain("/topics/35/select-mentor?q=" + mentor).contains(
                            "Датотеки, Ѓеодезија, Европа, Испити, Јазици, Кодови, Темели, Ќелии, Училишта"),
                    "Избор на ментор, " + refresh);
        }
    }

    @Test
    @DisplayName("„А–Ш“ ги реди темите по македонска азбука")
    void topicTitlesFollowTheMacedonianOrder() throws Exception {
        List<String> expected = List.of("Датотеки", "Ѓеодезија", "Европа", "Јазици", "Кодови", "Темели", "Ќелии",
                "Училишта");
        List<String> ids = db.queryForList("select id from topics where status='IDEA' order by id limit 8",
                String.class);
        for (int i = 0; i < ids.size(); i++) {
            // 3 and 8 have no common divisor, so the titles are stored out of order.
            db.update("update topics set title=? where id=?", "Азбучник " + expected.get(i * 3 % 8),
                    Long.valueOf(ids.get(i)));
        }
        em.clear();
        var titles = Pattern.compile("Азбучник (\\p{L}+)</a>").matcher(guest("/topics?q=Азбучник&sort=az"));
        assertEquals(expected, titles.results().map(title -> title.group(1)).toList());
    }

    /** The visible text of a page, with single spaces. */
    private String plain(String url) throws Exception {
        em.clear();
        return guest(url).replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").replace(" , ", ", ");
    }
}
