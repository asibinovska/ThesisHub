package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.openqa.selenium.support.ui.ExpectedConditions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

import mk.thesishub.service.Hub;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.flyway.schemas=qa_browser", "spring.jpa.properties.hibernate.default_schema=qa_browser",
        "spring.datasource.hikari.schema=qa_browser", "thesishub.sample-workflows=true",
        "server.address=127.0.0.1"
})
class BrowserWorkflowIT extends IsolatedDatabaseIT {
    private static final String IDEA = "Резервации за лабораториски вежби";
    private static final String SAMPLE_PASSWORD = "StudentDemo123!";
    private static final String DETAILS = "Планирам проверлива анализа и евалуација со репрезентативни примери.";
    @LocalServerPort
    int port;
    @Autowired
    Hub hub;
    private ChromeDriver browser;
    private WebDriverWait wait;

    @BeforeEach
    void openBrowser() {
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
        browser.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(25));
        wait = new WebDriverWait(browser, Duration.ofSeconds(10));
    }

    @AfterEach
    void closeBrowser(TestInfo info) throws IOException {
        if (browser == null) {
            return;
        }
        try {
            screenshot(info.getTestMethod().orElseThrow().getName());
        } finally {
            browser.quit();
        }
    }

    private void screenshot(String name) throws IOException {
        Path folder = Path.of(System.getProperty("thesishub.tests.screenshots", "target/qa-screenshots"));
        Files.createDirectories(folder);
        Files.write(folder.resolve(name + ".png"), browser.getScreenshotAs(OutputType.BYTES));
    }

    @Test
    void publishedTopicResponsiveApplication() throws Exception {
        login("student", SAMPLE_PASSWORD);
        open("/topics/2");
        for (int width : new int[]{1440, 1024, 768, 390}) {
            browser.manage().window().setSize(new Dimension(width, 960));
            assertEquals(Boolean.TRUE,
                    browser.executeScript("return document.documentElement.scrollWidth<=innerWidth+1"));
            screenshot("published-" + width);
        }
        click("a[href='/student/topics/2/apply']");
        assertEquals("2", attr("input[name=key]", "value"));
        assertTrue(all("select[name=mentor]").isEmpty());
        assertTrue(find("button[value=apply]").isDisplayed());
    }

    @Test
    void topicFirstSearchFilterChooseMentorAndReachReview() {
        open("/");
        click("nav a[href='/topics']");
        fill("q", IDEA);
        option("status", "IDEA");
        submitFilters(IDEA, "IDEA");
        assertEquals(IDEA, value("q"));
        assertEquals("IDEA", value("status"));
        assertEquals(1, all("article.topic").size(), "Expected exactly the requested illustrative idea");
        assertText("article.topic h3", IDEA);
        var detailLink = wait.until(elementToBeClickable(By.cssSelector("article.topic a[href^='/topics/']")));
        String chosenTopic = detailLink.getAttribute("href");
        assertEquals("/topics/" + ideaId(), java.net.URI.create(chosenTopic).getPath());
        click(detailLink);
        wait.until(urlToBe(chosenTopic));
        wait.until(visibilityOfElementLocated(By.cssSelector(".topic-intro")));
        assertEquals(chosenTopic, browser.getCurrentUrl());
        assertText(".topic-intro", IDEA);
        assertTrue(find(".topic-description").getLocation().y < find(".topic-match").getLocation().y);
        click(".topic-actions button.primary");
        assertEquals(IDEA, value("title"));
        completeDraft(IDEA);
        assertTrue(find(".document").isDisplayed());
        assertEquals(3, all(".builder-progress li").size());
        assertText(".builder-progress [aria-current=step]", "Преглед на предлогот");
        assertText(".document", IDEA);
    }

    @Test
    void professorFirstPreservesSelectionAndOffersRelevantIdeas() {
        open("/");
        click("nav a[href='/mentors']");
        fill("q", "Иван Китановски");
        submitFilters("Иван Китановски", null);
        click("article a.outline[href^='/mentors/']");
        assertText("h1", "Иван Китановски");
        assertEquals(1, all("a.primary[href^='/thesis-builder/select-topic']").size());
        assertFalse(all(".related-ideas article").isEmpty());
        String chosenMentor = browser.getCurrentUrl().substring(browser.getCurrentUrl().lastIndexOf('/') + 1);
        click("a.primary[href^='/thesis-builder/select-topic']");
        stepper(List.of("01", "✓", "03", "04"), "01");
        String title = find(".topic-selection-card h3").getText();
        click(".topic-selection-card button");
        assertEquals(title, value("title"));
        completeDraft(title, chosenMentor);
        assertTrue(find(".document").isDisplayed());
        assertEquals(3, all(".builder-progress li").size());
        assertText(".builder-progress [aria-current=step]", "Преглед на предлогот");
        assertFalse(all("button[value=send]").stream().anyMatch(WebElement::isDisplayed));
        assertTrue(find(".topic-note a[href^='mailto:']").isDisplayed());
        assertText(".document", "Иван Китановски");
        assertTrue(find("a[href$='/pdf']").isDisplayed());
    }

    @Test
    void thesisMatchQuestionnaireThenUseRecommendedTopic() {
        open("/thesis-match?reset=true");
        click("#match [name=area][value='1']");
        click("#next");
        click("#match [name=none]");
        click("#next");
        click("#match [name=kind][value=PRACTICAL]");
        click("#next");
        click("#match [name=time][value='4']");
        click("#next");
        click("#match [name=level][value=BEGINNER]");
        click("#next");
        click("#finish");
        wait.until(urlContains("/thesis-match/results"));
        assertText("main", "препораки");
        assertFalse(all("article .rating").isEmpty());
        click("article form[action='/thesis-builder/start'] button");
        assertFalse(value("title").isBlank());
    }

    @Test
    void ownIdeaValidationSaveAndFinalReview() {
        login("student", SAMPLE_PASSWORD);
        open("/thesis-builder");
        click("form[action='/thesis-builder/start'] button.primary");
        click("button[value=save]");
        assertText("main", "Нацртот е зачуван");
        assertTrue(find("[name=area]").isDisplayed());
        String title = "Сопствена QA идеја";
        completeDraft(title);
        assertText(".document", title);
        assertText(".document", "Ќе се избере подоцна");
        click("button[value=save]");
        assertText("main", "Нацртот е зачуван");
        open("/student/requests?status=drafts");
        assertText("main", title);
    }

    @Test
    void registerLoginEditProfileAndLogout() {
        open("/register");
        fill("first", "QA");
        fill("last", "Студент");
        fill("index", "983210");
        fill("email", "qa-browser@example.test");
        fill("program", "ПИТ");
        fill("password", "BrowserPass123!");
        fill("confirm", "BrowserPass123!");
        click("[value=register]");
        wait.until(urlContains("/login"));
        credentials("qa-browser@example.test", "BrowserPass123!");
        open("/student/profile");
        fill("first", "Променето име");
        fill("interests", "Тестирање и квалитет на софтвер");
        click("[value=profile]");
        wait.until(refreshed(textToBePresentInElementValue(By.name("first"), "Променето име")));
        assertEquals("Променето име", value("first"));
        assertEquals("Тестирање и квалитет на софтвер", value("interests"));
        click("nav details summary", "Променето име");
        click("form[action='/logout'] button");
        // Leaving before the logout redirect lands would race with the next navigation.
        wait.until(visibilityOfElementLocated(By.cssSelector("nav a[href='/login']")));
        open("/student/profile");
        wait.until(urlContains("/login"));
    }

    @Test
    void authorizedMentorReviewCorrectionsAndAcceptance() throws IOException {
        login("student", SAMPLE_PASSWORD);
        open("/topics/" + ideaId() + "/select-mentor?mentor=2");
        click("#mentor-selection-form button.primary");
        completeDraft("Интерен QA предлог");
        confirm("button[value=send]");
        wait.until(urlMatches(".*/student/requests/[0-9]+$"));
        String id = browser.getCurrentUrl().replaceFirst(".*/", "");
        login("mentor", "MentorDemo123!");
        open("/mentor/requests/" + id);
        click("[value=review]");
        screenshot("11-mentor-review");
        fill("feedback", "Дополни ја методологијата со практичен пример.");
        click("[value=correct]");
        login("student", SAMPLE_PASSWORD);
        open("/student/requests/" + id);
        assertText("main", "Дополни ја методологијата");
        click("a.primary", "Уреди предлог");
        click(".document a[href$='?step=1']");
        fill("method", "Корегирана методологија со практични примери и мерливи критериуми.");
        next();
        next();
        confirm("button[value=send]");
        login("mentor", "MentorDemo123!");
        open("/mentor/requests/" + id);
        assertText("main", "Корегирана методологија");
        click("[value=review]");
        confirm("[value=accept]");
        assertText("main", "Постигната е првична согласност");
        login("student", SAMPLE_PASSWORD);
        open("/student/requests/" + id);
        assertEquals(List.of("Избор", "Предлог", "Разгледување"),
                all(".path .done b").stream().map(WebElement::getText).toList());
        assertEquals("Согласност", find(".path [aria-current=step] b").getText());
    }

    @Test
    void administratorManagesTestAreaTechnologyAndAcademicLink() {
        login("admin", "AdminDemo123!");
        open("/admin/areas");
        fill("name", "QA академска област");
        click("[value=area]");
        assertText("main", "QA академска област");
        open("/admin/technologies");
        fill("name", "QA технологија");
        fill("category", "Тестирање");
        click("form.stack button");
        assertText("main", "QA технологија");
        open("/admin/catalog");
        click("details summary", IDEA);
        var form = find("details[open] form:has(input[value=link])");
        new Select(form.findElement(By.name("mentorId"))).selectByIndex(1);
        form.findElement(By.name("reason")).sendKeys("QA проверка на академската врска");
        click(form.findElement(By.tagName("button")));
        assertText("[role=status]", "Записот е ажуриран.");
        click("details summary", IDEA);
        assertText("details[open] .relevance-editor", "QA проверка на академската врска");
    }

    @Test
    void uiStepperCardsPaginationAndResponsiveLayout() throws IOException {
        var mentor = hub.read(null).professors().stream()
                .filter(m -> m.source.contains("ivan-kitanovski")).findFirst().orElseThrow();
        for (int width : new int[]{1440, 1024, 768, 390}) {
            browser.executeCdpCommand("Emulation.setDeviceMetricsOverride",
                    Map.of("width", width, "height", 960, "deviceScaleFactor", 1, "mobile", false));
            open("/thesis-builder/select-topic?mentor=" + mentor.id);
            assertEquals((long) width, js("return window.innerWidth"));
            stepper(List.of("01", "✓", "03", "04"), "01");
            var cards = all(".topic-selection-card");
            assertTrue(cards.size() > 4);
            Rectangle first = cards.getFirst().getRect();
            int perRow = width >= 1024 ? 4 : width == 768 ? 2 : 1;
            assertEquals(perRow, cards.stream().filter(c -> c.getRect().y == first.y).count());
            for (var card : cards) {
                assertEquals(first.width, card.getRect().width, 1);
                assertEquals(first.height, card.getRect().height, 1);
                var button = card.findElement(By.tagName("button")).getRect();
                var firstButton = cards.getFirst().findElement(By.tagName("button")).getRect();
                assertEquals(firstButton.y - first.y, button.y - card.getRect().y, 1);
            }
            screenshot("topic-cards-" + width);
            js("arguments[0].scrollIntoView({block:'center',behavior:'instant'})", cards.getFirst());
            new Actions(browser).moveToElement(cards.getFirst()).perform();
            assertEquals(Boolean.TRUE, js("return arguments[0].matches(':hover')", cards.getFirst()));
            assertEquals(first, cards.getFirst().getRect());
            noOverflow();
            open("/mentors/" + mentor.id);
            assertEquals(1, all("a.primary[href^='/thesis-builder/select-topic']").size());
            noOverflow();
            open("/topics/" + ideaId() + "/select-mentor");
            noOverflow();
        }
        browser.executeCdpCommand("Emulation.clearDeviceMetricsOverride", Map.of());
        open("/topics/" + ideaId() + "/select-mentor");
        assertEquals(8, all(".mentor-picker-card").size());
        String mentorId = chooseFirstMentor();
        String name = find("#selected-mentor-name").getText();
        var firstPage = find("#mentor-selection-form");
        click("a[aria-label='Следна страница']");
        wait.until(stalenessOf(firstPage));
        assertTrue(all(".mentor-picker-card").size() <= 8);
        assertText("#selected-mentor-name", name);
        var secondPage = find("#mentor-selection-form");
        click("a[aria-label='Претходна страница']");
        wait.until(stalenessOf(secondPage));
        assertEquals(mentorId, attr(".mentor-picker-radio:checked", "value"));
        fill("q", "qa-no-results");
        var filter = find("form.filters");
        click("form.filters button");
        wait.until(stalenessOf(filter));
        assertText("#selected-mentor-name", name);
        assertTrue(all(".mentor-picker-card").isEmpty());
        click("#mentor-selection-form button.primary");
        assertEquals(IDEA, value("title"));
    }

    @Test
    void guestReviewSurvivesLoginAndMatchesResponsiveEvidence() throws IOException {
        open("/");
        screenshot("01-home");
        open("/topics");
        screenshot("02-topic-catalog");
        open("/topics/" + ideaId());
        screenshot("03-topic-detail");
        open("/mentors");
        screenshot("04-professors");
        fill("q", "Иван Китановски");
        submitFilters("Иван Китановски", null);
        click("article a.outline[href^='/mentors/']");
        screenshot("05-professor-profile");
        String professor = browser.getCurrentUrl().replaceFirst(".*/", "");
        open("/thesis-match");
        screenshot("06-thesis-match");
        click("#match [name=area][value='1']");
        click("#next");
        click("#match [name=none]");
        click("#next");
        click("#match [name=kind][value=PRACTICAL]");
        click("#next");
        click("#match [name=time][value=FLEX]");
        click("#next");
        click("#match [name=level][value=BEGINNER]");
        click("#next");
        click("#finish");
        assertText("h1", "Твоите персонализирани препораки");
        assertEquals(5, all("article .rating").size());
        screenshot("07-match-results");
        open("/thesis-builder?mentor=" + professor);
        click("form[action='/thesis-builder/start'] button.primary");
        screenshot("08-builder");
        completeDraft("Гостински предлог за преглед");
        assertText(".document", "Иван Китановски");
        screenshot("09-final-review");
        String draftUrl = browser.getCurrentUrl();
        click("button[value=save]");
        wait.until(urlContains("/login"));
        fill("username", "student@thesishub.example");
        fill("password", SAMPLE_PASSWORD);
        click("main form button.primary");
        wait.until(urlToBe(draftUrl));
        assertText(".document", "Гостински предлог за преглед");
        assertText(".document", "Иван Китановски");
        open("/student/requests?status=drafts");
        assertText("main", "Гостински предлог за преглед");
        screenshot("10-student-workspace");
        for (int width : new int[]{1440, 1024, 768, 390}) {
            browser.executeCdpCommand("Emulation.setDeviceMetricsOverride",
                    Map.of("width", width, "height", 960, "deviceScaleFactor", 1, "mobile", false));
            for (String page : List.of("/", "/topics", "/mentors/" + professor, "/thesis-match",
                    draftUrl.substring(draftUrl.indexOf("/thesis-builder/")), "/student/dashboard")) {
                open(page);
                noOverflow();
            }
        }
        open("/");
        screenshot("12-mobile");
    }

    private void completeDraft(String title) {
        completeDraft(title, null);
    }

    private void completeDraft(String title, String expectedMentor) {
        fill("title", title);
        if (value("area").isBlank()) {
            option("area", "1");
        }
        option("kind", "PRACTICAL");
        if (value("idea").isBlank()) {
            fill("idea", DETAILS);
        }
        next();
        assertText("h1", "Избери потенцијален ментор");
        if (expectedMentor != null) {
            assertEquals(expectedMentor, attr("#draft input[name=mentor]:checked", "value"));
        }
        next();
        assertText("h1", "Преглед на предлогот");
    }

    private void stepper(List<String> markers, String current) {
        assertEquals(markers, all(".selection-steps .step-number").stream().map(WebElement::getText).toList());
        var active = all(".selection-steps [aria-current=step] .step-number");
        assertEquals(current == null ? List.of() : List.of(current), active.stream().map(WebElement::getText).toList());
        assertEquals(0L, js("""
                return Array.from(document.querySelectorAll('.selection-steps li'))
                  .filter(el => ['::before', '::after'].some(pseudo =>
                    !['normal', 'none', String.fromCharCode(34, 34)].includes(getComputedStyle(el, pseudo).content))).length
                """));
    }

    private Long ideaId() {
        return hub.read(null).published().stream().filter(t -> t.idea() && IDEA.equals(t.title))
                .findFirst().orElseThrow().id;
    }

    private String chooseFirstMentor() {
        click(".mentor-picker-card label");
        return attr(".mentor-picker-radio:checked", "value");
    }

    private void login(String alias, String password) {
        open("/");
        browser.manage().deleteAllCookies();
        open("/login");
        credentials(alias + "@thesishub.example", password);
    }

    private void credentials(String email, String password) {
        fill("username", email);
        fill("password", password);
        click("main form button.primary");
        wait.until(urlMatches(".*/(student|mentor|admin)/dashboard$"));
    }

    // Native GET submissions replace the document. The old page also has matching cards.
    private void submitFilters(String query, String status) {
        String path = java.net.URI.create(browser.getCurrentUrl()).getPath();
        click("form.filters button.primary");
        wait.until(driver -> Boolean.TRUE.equals(js("""
                const params = new URLSearchParams(location.search);
                return document.readyState === 'complete' && location.pathname === arguments[0]
                  && params.get('q') === arguments[1]
                  && (arguments[2] === null || params.get('status') === arguments[2])
                  && !!document.querySelector('form.filters');
                """, path, query, status)));
    }

    private void next() {
        int step = Integer.parseInt(value("n"));
        int revision = Integer.parseInt(value("revision"));
        String path = java.net.URI.create(browser.getCurrentUrl()).getPath();
        click("#draft button[value=next]");
        // POST/redirect/GET can return the same URL. Read all markers in a single
        // browser operation without retaining any element from the previous page.
        wait.until(driver -> Boolean.TRUE.equals(js("""
                const form = document.querySelector('form#draft');
                return document.readyState === 'complete' && location.pathname === arguments[0]
                  && !!form && form.elements.namedItem('n')?.value === arguments[1]
                  && form.elements.namedItem('revision')?.value === arguments[2]
                  && !!document.querySelector('.builder-progress li:nth-child(' + arguments[1] + ')[aria-current="step"]');
                """, path, String.valueOf(step + 1), String.valueOf(revision + 1))));
        assertEquals(String.valueOf(step + 1), value("n"));
        assertEquals(String.valueOf(revision + 1), value("revision"));
    }

    private void open(String path) {
        browser.get("http://127.0.0.1:" + port + path);
    }

    private List<WebElement> all(String selector) {
        return browser.findElements(By.cssSelector(selector));
    }

    private WebElement find(String selector) {
        return wait.until(presenceOfElementLocated(By.cssSelector(selector)));
    }

    private void option(String name, String value) {
        new Select(find("[name=" + name + "]")).selectByValue(value);
    }

    private String value(String name) {
        return wait.until(refreshed(d -> find("[name=" + name + "]").getDomProperty("value")));
    }

    private String attr(String selector, String name) {
        return wait.until(refreshed(d -> find(selector).getAttribute(name)));
    }

    private void fill(String name, String value) {
        var input = find("[name=" + name + "]:not([type=hidden])");
        input.clear();
        input.sendKeys(value);
    }

    private void click(String selector) {
        click(wait.until(elementToBeClickable(By.cssSelector(selector))));
    }

    private void click(String selector, String text) {
        click(wait.<WebElement>until(refreshed(d -> all(selector).stream()
                .filter(e -> e.isDisplayed() && e.getText().contains(text)).findFirst().orElse(null))));
    }

    private void click(WebElement element) {
        js("arguments[0].scrollIntoView({block:'center',behavior:'instant'})", element);
        element.click();
    }

    private void confirm(String selector) {
        click(selector);
        // app.js asks for confirmation in its own dialog instead of window.confirm.
        wait.until(visibilityOfElementLocated(By.cssSelector("#th-confirm[open] button[value=confirm]"))).click();
    }

    private void assertText(String selector, String text) {
        wait.until(textToBePresentInElementLocated(By.cssSelector(selector), text));
    }

    private Object js(String script, Object... args) {
        return browser.executeScript(script, args);
    }

    private void noOverflow() {
        assertEquals(Boolean.TRUE, js("return document.documentElement.scrollWidth <= innerWidth"));
    }
}
