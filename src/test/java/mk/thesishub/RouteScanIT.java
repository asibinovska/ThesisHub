package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

import mk.thesishub.service.Hub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.HtmlUtils;

/** Read-only scan of local rendered navigation. Never fetch external URLs or submit forms. */
@SpringBootTest(properties = {"spring.flyway.schemas=rules21", "spring.jpa.properties.hibernate.default_schema=rules21",
        "spring.datasource.hikari.schema=rules21", "thesishub.sample-workflows=true"})
@AutoConfigureMockMvc
class RouteScanIT extends IsolatedDatabaseIT {
    @Autowired
    MockMvc mvc;
    @Autowired
    Hub hub;
    static final Pattern LINK = Pattern.compile("<a\\b[^>]*?\\bhref=\"(/(?!/)[^\"]*)\"", Pattern.CASE_INSENSITIVE);
    static final Pattern INTERNAL = Pattern.compile(
            "\\b(PENDING|SUBMITTED|UNDER_REVIEW|REVISION_REQUESTED|ACCEPTED|REJECTED"
                    +
                    "|WITHDRAWN|CLOSED|ACTIVE|COMPLETED|CANCELLED|AVAILABLE|ASSIGNED|ARCHIVED|DRAFT|IDEA|OFFICIAL|PRACTICAL|RESEARCH"
                    +
                    "|THEORETICAL|MIXED|BEGINNER|INTERMEDIATE|ADVANCED|STUDENT|MENTOR|ADMIN|TOPIC_APPLICATION|CUSTOM_PROPOSAL)\\b|Миграција V\\d+");

    @Test
    void guest() throws Exception {
        var catalog = hub.read(null);
        var roots = new ArrayList<>(List.of("/", "/about", "/topics", "/mentors", "/login", "/register",
                "/thesis-builder", "/thesis-match", "/topics/compare?ids=1,2", "/topics?q=qa-no-results"));
        catalog.published().forEach(t -> roots.add("/topics/" + t.id));
        catalog.directory().forEach(m -> roots.add("/mentors/" + m.id));
        scan("GUEST", null, roots);
    }

    @Test
    void student() throws Exception {
        scan("STUDENT", "7", List.of("/about", "/student/dashboard", "/student/profile", "/student/requests",
                "/student/drafts", "/thesis-builder", "/thesis-match", "/topics/2", "/student/topics/2/apply"));
    }

    @Test
    void mentor() throws Exception {
        scan("MENTOR", "2", List.of("/about", "/mentor/dashboard", "/mentor/profile", "/mentor/requests",
                "/mentor/topics", "/mentor/topics/new", "/mentor/agreements"));
    }

    @Test
    void admin() throws Exception {
        scan("ADMIN", "1", List.of("/about", "/admin/dashboard", "/admin/users", "/admin/users/new",
                "/admin/profile", "/admin/catalog", "/admin/areas", "/admin/technologies"));
    }

    void scan(String role, String id, List<String> roots) throws Exception {
        Path directory = Files.createDirectories(Path.of("target", "route-scan"));
        var paths = new LinkedHashSet<>(roots);
        var errors = new ArrayList<String>();
        try (var out = Files.newBufferedWriter(directory.resolve(role + ".tsv"))) {
            out.write("status\tpath\tredirect\n");
            for (int depth = 0; depth <= 1; depth++) {
                var next = new LinkedHashSet<String>();
                for (String path : paths) {
                    var req = get(URI.create(path));
                    if (id != null) {
                        req.with(user(id).roles(role));
                    }
                    var response = mvc.perform(req).andReturn().getResponse();
                    int code = response.getStatus();
                    String redirect = Objects.toString(response.getRedirectedUrl(), "");
                    out.write(code + "\t" + path + "\t" + redirect + "\n");
                    if (code == 302) {
                        String dest = URI.create(redirect).getPath();
                        String expected = id == null && path.matches("/student/topics/[0-9]+/apply") ? "/login"
                                : path.equals("/dashboard") ?
                                (id == null ? "/login" : "/" + role.toLowerCase(Locale.ROOT) + "/dashboard")
                                : path.equals("/thesis-match/results") ? "/thesis-match" : null;
                        if (!dest.equals(expected)) {
                            errors.add(path + " -> " + redirect);
                        }
                        continue;
                    }
                    if (code != 200) {
                        errors.add(path + " -> " + code);
                        continue;
                    }
                    if (path.endsWith("/pdf")) {
                        if (!"application/pdf".equals(response.getContentType())) {
                            errors.add(path + " invalid PDF type");
                        }
                        continue;
                    }
                    String html = response.getContentAsString(StandardCharsets.UTF_8);
                    if (!html.contains("<main") || html.contains("Whitelabel Error Page")) {
                        errors.add(path + " invalid layout");
                    }
                    // Internal codes belong in attributes and values, never in the text a person reads.
                    String text = html.replaceAll("(?s)<script.*?</script>|<style.*?</style>|<[^>]+>", " ");
                    var internal = INTERNAL.matcher(text);
                    if (internal.find()) {
                        errors.add(path + " shows internal code " + internal.group());
                    }
                    if (depth == 0) {
                        var matches = LINK.matcher(html);
                        while (matches.find()) {
                            String url = HtmlUtils.htmlUnescape(matches.group(1)).split("#", 2)[0];
                            if (!roots.contains(url)) {
                                next.add(url);
                            }
                        }
                    }
                }
                if (depth == 0) {
                    assertFalse(next.isEmpty(), "No navigation links found for " + role);
                }
                paths = next;
            }
        }
        assertTrue(errors.isEmpty(), errors.toString());
    }
}
