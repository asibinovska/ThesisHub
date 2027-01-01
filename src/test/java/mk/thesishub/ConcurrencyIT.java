package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.*;

import mk.thesishub.service.Hub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;

/** Real parallel transactions. Each test works with its own student, so order does not matter. */
@SpringBootTest(properties = {
        "spring.flyway.schemas=parallel", "spring.jpa.properties.hibernate.default_schema=parallel",
        "spring.datasource.hikari.schema=parallel", "thesishub.sample-workflows=true"
})
class ConcurrencyIT extends IsolatedDatabaseIT {
    @Autowired
    Hub hub;
    @Autowired
    JdbcTemplate db;

    boolean run(long actor, String action, long key, String... values) {
        var form = new LinkedMultiValueMap<String, String>();
        for (int i = 0; i < values.length; i += 2) {
            form.add(values[i], values[i + 1]);
        }
        try {
            hub.write("" + actor, action, key, form);
            return true;
        } catch (IllegalArgumentException refused) {
            return false;
        }
    }

    /** Starts both at the same moment and returns how many succeeded. */
    int together(Callable<Boolean> one, Callable<Boolean> two) throws Exception {
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return one.call();
            });
            var b = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return two.call();
            });
            return (a.get(30, TimeUnit.SECONDS) ? 1 : 0) + (b.get(30, TimeUnit.SECONDS) ? 1 : 0);
        }
    }

    long apply(long student, long topic) {
        assertTrue(run(student, "apply", topic, "motivation", "Мотив", "experience", "Java"));
        return db.queryForObject("select id from requests where student_id=? and topic_id=? and status='SUBMITTED'",
                Long.class, student, topic);
    }

    String revision(long id) {
        return db.queryForObject("select review_revision::text from requests where id=?", String.class, id);
    }

    @Test
    void twoMentorsCannotBothAcceptTheSameStudent() throws Exception {
        long first = apply(14, 5), second = apply(14, 7);
        assertTrue(run(4, "review", first, "reviewRevision", revision(first)));
        assertTrue(run(5, "review", second, "reviewRevision", revision(second)));
        String a = revision(first), b = revision(second);
        assertEquals(1, together(() -> run(4, "accept", first, "reviewRevision", a),
                () -> run(5, "accept", second, "reviewRevision", b)));
        assertEquals(1, db.queryForObject("select count(*) from requests where student_id=14 and agreement='ACTIVE'",
                Integer.class));
        assertEquals(1,
                db.queryForObject("select count(*) from requests where id in (?,?) and status='CLOSED'", Integer.class,
                        first, second));
        assertEquals(1, db.queryForObject("select count(*) from topics where id in (5,7) and status='ASSIGNED'",
                Integer.class));
    }

    @Test
    void refusedCancellationLeavesNoTrace() {
        long id = apply(11, 8);
        assertTrue(run(5, "review", id, "reviewRevision", revision(id)));
        assertTrue(run(5, "accept", id, "reviewRevision", revision(id)));
        var request = db.queryForMap("select * from requests where id=?", id);
        int events = db.queryForObject("select count(*) from proposal_events", Integer.class);
        assertFalse(run(5, "cancel", id, "reviewRevision", revision(id), "feedback", "  "), "Причината е задолжителна");
        assertEquals(request, db.queryForMap("select * from requests where id=?", id));
        assertEquals("ASSIGNED", db.queryForObject("select status from topics where id=8", String.class));
        assertEquals(events, db.queryForObject("select count(*) from proposal_events", Integer.class));
    }

    @Test
    void doubleClickCreatesOneApplication() throws Exception {
        Callable<Boolean> click = () -> run(13, "apply", 6, "motivation", "Мотив", "experience", "Java");
        assertEquals(1, together(click, click));
        assertEquals(1,
                db.queryForObject("select count(*) from requests where student_id=13 and topic_id=6", Integer.class));
    }

    @Test
    void simultaneousConfirmationsCompleteTheAgreementOnce() throws Exception {
        long id = 13;
        assertTrue(run(2, "review", id, "reviewRevision", revision(id)));
        assertTrue(run(2, "accept", id, "reviewRevision", revision(id)));
        String same = revision(id);
        assertEquals(2, together(() -> run(12, "confirmReady", id, "reviewRevision", same),
                () -> run(2, "confirmReady", id, "reviewRevision", same)), "Двете страни ја виделе истата страница");
        assertEquals("COMPLETED", db.queryForObject("select agreement from requests where id=13", String.class));
        assertEquals(1, db.queryForObject(
                "select count(*) from proposal_events where request_id=13 and message like '%Завршена%'",
                Integer.class));
    }
}
