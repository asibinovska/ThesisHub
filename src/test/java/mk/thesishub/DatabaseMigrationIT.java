package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class DatabaseMigrationIT {
    @Test
    void upgradesV13WithoutRewritingCatalogOrStudentData() throws Exception {
        var db = TestDatabase.connection();
        var staging = config(db, "qa_migration").target("13").load();
        staging.migrate();
        var tables = new String[]{"users", "students", "mentors", "topics", "thesis_drafts", "requests"};
        Map<String, String> snapshots = new LinkedHashMap<>();
        try (var con = DriverManager.getConnection(db.url(), db.username(), db.password());
             var statement = con.createStatement()) {
            long lastTopicId;
            try (var result = statement.executeQuery("select max(id) from qa_migration.topics")) {
                assertTrue(result.next());
                lastTopicId = result.getLong(1);
            }
            for (String table : tables) {
                String projection = table.equals("thesis_drafts") ? "to_jsonb(t) - 'step'" : "to_jsonb(t)";
                String restriction = table.equals("topics") ? " where id <=" + lastTopicId : "";

                try (var result = statement.executeQuery(
                        "select md5(jsonb_agg(" + projection + " order by id)::text) from qa_migration." + table +
                                " t" + restriction)) {
                    assertTrue(result.next());
                    snapshots.put(table, result.getString(1));
                }
            }
            var current = config(db, "qa_migration").target("18").load();
            current.migrate();
            current.validate();
            assertEquals("18", current.info().current().getVersion().getVersion());
            for (String table : tables) {
                String projection = table.equals("thesis_drafts") ? "to_jsonb(t) - 'step'" : "to_jsonb(t)";
                String restriction = table.equals("topics") ? " where id <=" + lastTopicId : "";

                try (var result = statement.executeQuery(
                        "select md5(jsonb_agg(" + projection + " order by id)::text) from qa_migration." + table +
                                " t" + restriction)) {
                    assertTrue(result.next());
                    assertEquals(snapshots.get(table), result.getString(1), table);
                }
            }
            try (var result = statement.executeQuery(
                    "select count(*), count(distinct topic_id), count(distinct mentor_id) from qa_migration.topic_mentor_relevance")) {
                assertTrue(result.next());
                assertEquals(54, result.getInt(1));
                assertEquals(38, result.getInt(2));
                assertTrue(result.getInt(3) > 1);
            }
            var duplicate = assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    insert into qa_migration.topic_mentor_relevance(topic_id,mentor_id,relevance_reason)
                    select topic_id,mentor_id,relevance_reason from qa_migration.topic_mentor_relevance limit 1
                    """));
            assertEquals("23505", duplicate.getSQLState());
            var missingTopic = assertThrows(SQLException.class, () -> statement.executeUpdate("""
                    insert into qa_migration.topic_mentor_relevance(topic_id,mentor_id,relevance_reason)
                    select -1,mentor_id,'QA' from qa_migration.topic_mentor_relevance limit 1
                    """));
            assertEquals("23503", missingTopic.getSQLState());
        }
    }

    @Test
    void upgrade18() throws Exception {
        var db = TestDatabase.connection();
        config(db, "qa_upgrade18").target("18").load().migrate();
        try (var con = DriverManager.getConnection(db.url(), db.username(),
                db.password()); var st = con.createStatement()) {
            st.execute("set search_path=qa_upgrade18");
            st.execute(
                    "create temporary table original as select id,student_id,mentor_id,topic_id,status,agreement from requests");
            st.execute("create temporary table accounts as select id,password_hash from users");
            st.execute("create temporary table drafts as select * from thesis_drafts");
            var current = config(db, "qa_upgrade18").load();
            current.migrate();
            current.validate();
            assertEquals("23", current.info().current().getVersion().getVersion());
            for (String q : java.util.List.of(
                    "select * from original o full join requests r using(id) where row(o.student_id,o.mentor_id,o.topic_id,o.agreement,case when o.status='PENDING' then 'SUBMITTED' else o.status end) is distinct from row(r.student_id,r.mentor_id,r.topic_id,r.agreement,r.status)",
                    "select * from accounts a full join users u using(id) where a.id is null or u.id is null or a.password_hash is distinct from u.password_hash",
                    "select * from drafts except select * from thesis_drafts",
                    "select * from original o where not exists(select 1 from proposal_events e where e.request_id=o.id)")) {
                try (var rs = st.executeQuery(q)) {
                    assertFalse(rs.next(), q);
                }
            }
            assertEquals(0, current.migrate().migrationsExecuted);
        }
    }

    private static org.flywaydb.core.api.configuration.FluentConfiguration config(
            TestDatabase.Connection db, String schema) {
        return Flyway.configure().dataSource(db.url(), db.username(), db.password()).schemas(schema)
                .locations("classpath:db/migration", "classpath:db/demo");
    }
}
