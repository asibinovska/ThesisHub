package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.*;

import mk.thesishub.service.Hub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;

@SpringBootTest(properties = {"spring.flyway.schemas=qa_race", "thesishub.sample-workflows=true",
        "spring.jpa.properties.hibernate.default_schema=qa_race", "spring.datasource.hikari.schema=qa_race"})
class ReservationIT extends IsolatedDatabaseIT {
    @Autowired
    Hub hub;
    @Autowired
    JdbcTemplate db;

    boolean run(long id, String action, String version) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("reviewRevision", version);
        try {
            hub.write("2", action, id, form);
            return true;
        } catch (IllegalArgumentException stale) {
            return false;
        }
    }

    @Test
    void twoMentorTabs() throws Exception {
        assertTrue(run(4, "review", "0"));
        assertTrue(run(5, "review", "0"));
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return run(4, "accept", "1");
            });
            var b = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return run(5, "accept", "1");
            });
            assertNotEquals(a.get(30, TimeUnit.SECONDS), b.get(30, TimeUnit.SECONDS));
        }
        assertEquals(1, db.queryForObject("select count(*) from requests where topic_id=1 and agreement='ACTIVE'",
                Integer.class));
        assertEquals(1,
                db.queryForObject("select count(*) from proposal_events where request_id in (4,5) and status='CLOSED'",
                        Integer.class));
        assertEquals("ASSIGNED", db.queryForObject("select status from topics where id=1", String.class));
    }
}
