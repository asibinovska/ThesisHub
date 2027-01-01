package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.openqa.selenium.support.ui.ExpectedConditions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

/** All mutations use visible controls. SQL only observes committed state. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.flyway.schemas=journey21", "spring.jpa.properties.hibernate.default_schema=journey21",
        "spring.datasource.hikari.schema=journey21", "thesishub.sample-workflows=true", "server.address=127.0.0.1"})
class BusinessJourneyIT extends IsolatedDatabaseIT {
    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate db;
    ChromeDriver browser;
    WebDriverWait wait;
    String scenario;
    static final String SECRET = "JourneyLocal21!";
    static final String MENTOR = "mentor@thesishub.example";

    @BeforeEach
    void setup(TestInfo info) {
        scenario = info.getTestMethod().orElseThrow().getName();
        var options = new ChromeOptions();
        options.addArguments("--headless=new", "--disable-dev-shm-usage", "--window-size=1440,960");
        String binary = System.getProperty("thesishub.tests.chrome.binary");
        if (binary != null && !binary.isBlank()) {
            options.setBinary(binary);
        }
        if (Boolean.getBoolean("thesishub.tests.chrome.noSandbox")) {
            options.addArguments("--no-sandbox");
        }
        browser = new ChromeDriver(options);
        wait = new WebDriverWait(browser, Duration.ofSeconds(15));
        browser.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
    }

    @AfterEach
    void finish() throws IOException {
        if (browser != null) {
            try {
                photo("last");
            } finally {
                browser.quit();
            }
        }
    }

    void photo(String step) throws IOException {
        var folder = Path.of(System.getProperty("thesishub.tests.screenshots", "target/qa-screenshots"), scenario);
        Files.createDirectories(folder);
        Files.write(folder.resolve(step + ".png"), browser.getScreenshotAs(OutputType.BYTES));
    }

    String sql(String query, Object... params) {
        return db.queryForObject(query, String.class, params);
    }

    void open(String path) {
        browser.get("http://127.0.0.1:" + port + path);
    }

    WebElement visible(String css) {
        return wait.until(visibilityOfElementLocated(By.cssSelector(css)));
    }

    void absent(String css) {
        assertTrue(browser.findElements(By.cssSelector(css)).isEmpty(), css);
    }

    void field(String name, String value) {
        var e = visible("main [name='" + name + "']");
        e.clear();
        e.sendKeys(value);
    }

    void select(String name, String value) {
        new Select(visible("select[name='" + name + "']")).selectByValue(value);
    }

    void click(String css) {
        var e = wait.until(elementToBeClickable(By.cssSelector(css)));
        browser.executeScript("arguments[0].scrollIntoView({block:'center',behavior:'instant'})", e);
        e.click();
    }

    // A redirect can return to exactly the same URL. Do not reuse old DOM elements.
    void navigate(String selector, boolean confirm) {
        browser.executeScript("document.documentElement.dataset.beforeSubmit='yes'");
        click(selector);
        if (confirm) {
            click("#th-confirm[open] button[value=confirm]");
        }
        wait.until(d -> Boolean.TRUE.equals(browser.executeScript("""
                return document.readyState==='complete' &&
                  !document.documentElement.dataset.beforeSubmit && !!document.querySelector('main')
                """)));
    }

    void action(String op, boolean confirm) {
        navigate("main button[value='" + op + "']", confirm);
        visible("main [role=status]");
    }

    void fresh() {
        open("/");
        browser.manage().deleteAllCookies();
        browser.executeScript("sessionStorage.clear()");
    }

    void credentials(String email, String password) {
        field("username", email);
        field("password", password);
        navigate("main form button.primary", false);
    }

    void login(String email, String password, String role) {
        fresh();
        open("/login");
        credentials(email, password);
        assertTrue(browser.getCurrentUrl().endsWith("/" + role + "/dashboard"), browser.getCurrentUrl());
    }

    void mentor() {
        login(MENTOR, "MentorDemo123!", "mentor");
    }

    String register(String index) {
        fresh();
        open("/register");
        String email = "qa" + index + "@example.test";
        field("first", "Тест");
        field("last", "Студент");
        field("program", "ПИТ");
        field("index", index);
        field("email", email);
        field("password", SECRET);
        field("confirm", SECRET);
        navigate("button[value=register]", false);
        assertTrue(browser.getCurrentUrl().endsWith("/login"));
        credentials(email, SECRET);
        assertTrue(browser.getCurrentUrl().endsWith("/student/dashboard"));
        return email;
    }

    String publish(String title) {
        mentor();
        open("/mentor/topics");
        navigate("a[href='/mentor/topics/new']", false);
        field("title", title);
        select("area", "1");
        select("kind", "PRACTICAL");
        field("summary", "Анализа на тестови");
        field("description", "Евалуација на функционалните тестови за студентски систем.");
        field("objective", "Проверка на пристапот");
        field("requirements", "Програмирање");
        select("difficulty", "BEGINNER");
        field("months", "3");
        click("label:has(input[name=tech][value='Java'])");
        field("outcome", "Извештај за тестирање");
        action("savePublish", true);
        assertTrue(visible("main").getText().contains(title));
        return sql("select id from topics where title=? and mentor_id=2 and status='AVAILABLE'", title);
    }

    String apply(String topic, String email) {
        open("/topics/" + topic);
        navigate("a[href='/student/topics/" + topic + "/apply']", false);
        absent("select[name=mentor]");
        field("motivation", "Прва верзија");
        field("experience", "Java");
        action("apply", true);
        String id = sql(
                "select r.id from requests r join users u on u.id=r.student_id where u.email=? and r.topic_id=? and r.mentor_id=2 and r.kind='TOPIC_APPLICATION' and r.status='SUBMITTED'",
                email, Long.valueOf(topic));
        assertTrue(browser.getCurrentUrl().endsWith("/student/requests/" + id));
        assertTrue(visible("#submitted-content").getText().contains("Прва верзија"));
        return id;
    }

    void request(String role, String id) {
        open("/" + role + "/requests");
        navigate("article a[href='/" + role + "/requests/" + id + "']", false);
        visible("#submitted-content");
    }

    void status(String id, String expected) {
        assertEquals(expected, sql("select coalesce(agreement,status) from requests where id=?", Long.valueOf(id)));
        visible(".topic-intro .pill." + expected);
    }

    @Test
    void twoStudentsCorrectionReservationRelease() throws Exception {
        String topic = publish("QA21 Двајца кандидати");
        photo("01-published");
        String first = register("971101"), a = apply(topic, first);
        photo("02-submitted");
        String second = register("971102"), b = apply(topic, second);
        mentor();
        open("/mentor/topics");
        absent("a[href='/mentor/topics/" + topic + "/edit']");
        request("mentor", a);
        action("review", false);
        status(a, "UNDER_REVIEW");
        field("feedback", "Дополни ја мотивацијата");
        action("correct", false);
        status(a, "REVISION_REQUESTED");
        photo("03-revision");
        login(first, SECRET, "student");
        request("student", a);
        assertTrue(visible("main").getText().contains("Дополни ја мотивацијата"));
        field("motivation", "Втора верзија");
        action("resubmit", true);
        status(a, "SUBMITTED");
        mentor();
        request("mentor", a);
        assertTrue(visible("#submitted-content").getText().contains("Втора верзија"));
        action("review", false);
        action("accept", true);
        status(a, "ACTIVE");
        assertEquals("ASSIGNED", sql("select status from topics where id=?", Long.valueOf(topic)));
        assertEquals("1",
                sql("select count(*) from requests where topic_id=? and agreement='ACTIVE'", Long.valueOf(topic)));
        assertEquals(
                List.of("SUBMITTED", "UNDER_REVIEW", "REVISION_REQUESTED", "SUBMITTED", "UNDER_REVIEW", "ACCEPTED"),
                db.queryForList("select status from proposal_events where request_id=? order by id", String.class,
                        Long.valueOf(a)));
        photo("04-active");
        login(second, SECRET, "student");
        request("student", b);
        status(b, "CLOSED");
        assertTrue(visible("main").getText().contains("доделена на друг студент"));
        photo("05-closed");
        open("/topics/" + topic);
        absent("a[href$='/apply']");
        login(first, SECRET, "student");
        open("/student/requests?status=processed");
        absent("article a[href='/student/requests/" + a + "']");
        open("/student/requests?status=ACTIVE");
        navigate("article a[href='/student/requests/" + a + "']", false);
        field("feedback", "Промена на планот");
        action("cancel", true);
        status(a, "CANCELLED");
        assertTrue(visible(".proposal-history").getText().contains("Промена на планот"));
        assertEquals("AVAILABLE", sql("select status from topics where id=?", Long.valueOf(topic)));
        assertEquals("CLOSED", sql("select status from requests where id=?", Long.valueOf(b)));
        photo("06-cancelled");
        login(second, SECRET, "student");
        open("/topics/" + topic);
        visible("a[href='/student/topics/" + topic + "/apply']");
        photo("07-released");
    }

    @Test
    void rejectionWithdrawalAndArchive() throws Exception {
        String topic = publish("QA21 Историја на апликации");
        String one = register("971201"), a = apply(topic, one);
        action("withdraw", true);
        status(a, "WITHDRAWN");
        String b = apply(topic, one);
        assertNotEquals(a, b);
        mentor();
        request("mentor", b);
        action("review", false);
        field("feedback", "Недоволно предзнаење");
        action("reject", true);
        status(b, "REJECTED");
        login(one, SECRET, "student");
        request("student", b);
        assertTrue(visible("main").getText().contains("Недоволно предзнаење"));
        photo("01-rejected");
        String third = apply(topic, one);
        mentor();
        open("/mentor/topics");
        // Closing pending applications requires a reason since V22.
        visible("form:has(input[name=key][value='" + topic + "']) input[name=reason]").sendKeys("Промена на планот");
        navigate("form:has(input[name=key][value='" + topic + "']) button[value=archive]", true);
        visible("main [role=status]");
        assertEquals("ARCHIVED", sql("select status from topics where id=?", Long.valueOf(topic)));
        login(one, SECRET, "student");
        request("student", third);
        status(third, "CLOSED");
        assertTrue(visible(".proposal-history").getText().contains("архивирана"));
        assertEquals(List.of("WITHDRAWN", "REJECTED", "CLOSED"),
                db.queryForList("select status from requests where topic_id=? order by id", String.class,
                        Long.valueOf(topic)));
        photo("02-archived");
    }

    @Test
    void adminDeactivationAndReactivation() throws Exception {
        String email = register("971301");
        String id = sql("select id from users where email=?", email);
        String toggle = "form:has(input[name=key][value='" + id + "']) button[value=toggleUser]";
        login("admin@thesishub.example", "AdminDemo123!", "admin");
        open("/admin/users?q=971301");
        navigate(toggle, true);
        visible("main [role=status]");
        assertEquals("false", sql("select active::text from users where id=?", Long.valueOf(id)));
        fresh();
        open("/login");
        credentials(email, SECRET);
        visible("main .alert-danger");
        photo("01-blocked");
        login("admin@thesishub.example", "AdminDemo123!", "admin");
        open("/admin/users?q=971301");
        navigate(toggle, true);
        visible("main [role=status]");
        assertEquals("true", sql("select active::text from users where id=?", Long.valueOf(id)));
        login(email, SECRET, "student");
        photo("02-restored");
    }
}
