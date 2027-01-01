package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataAccessException;

/** The database refuses invalid data by itself, without the checks in Java. */
class DatabaseRulesIT extends WebFlowIT {
    void refused(String state, String... statements) {
        for (int i = 0; i < statements.length - 1; i++) {
            db.update(statements[i]);
        }
        var error = assertThrows(DataAccessException.class, () -> {
            db.update(statements[statements.length - 1]);
            db.execute("set constraints all immediate"); // Deferred triggers normally run at commit.
        });
        assertEquals(state, ((SQLException) error.getMostSpecificCause()).getSQLState(), error.getMessage());
    }

    static final String ACCEPT = "update requests set status='ACCEPTED',agreement='ACTIVE',decided=now() where id=";

    @Test
    void studentHasOneAgreement() {
        db.update(
                "insert into requests(student_id,mentor_id,area_id,kind,status,title,description,objective,outcome,proposal,submitted_at) "
                        +
                        "select 7,3,area_id,kind,'UNDER_REVIEW','Втор предлог',description,objective,outcome,proposal,now() from requests where id=13");
        refused("23505", "update requests set status='ACCEPTED',agreement='ACTIVE' where title='Втор предлог'",
                "update topics set status='ASSIGNED' where id=1", ACCEPT + 4);
    }

    @Test
    void topicHasOneAgreement() {
        refused("23505", ACCEPT + 4, ACCEPT + 5);
    }

    @ParameterizedTest(name = "завршена согласност: {0}")
    @CsvSource(delimiter = '|', value = {
            "update requests set agreement='CANCELLED' where id=13", "update requests set note='x' where id=13",
            "delete from requests where id=13"})
    void completedAgreementIsFinal(String change) {
        refused("23514", ACCEPT + 13,
                "update requests set agreement='COMPLETED',closed=now(),student_confirmed_at=now(),"
                        + "mentor_confirmed_at=now() where id=13", change);
    }

    @Test
    void completionNeedsBothConfirmations() {
        refused("23514", ACCEPT + 13,
                "update requests set agreement='COMPLETED',closed=now(),student_confirmed_at=now() where id=13");
    }

    @Test
    void cancelledAgreementCannotBeReactivated() {
        refused("23514", ACCEPT + 13, "update requests set agreement='CANCELLED' where id=13",
                "update requests set agreement='ACTIVE' where id=13");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "update requests set status='PENDING' where id=4 | 23514",
            "update requests set status='NEPOZNAT' where id=4 | 23514",
            "update requests set review_revision=-1 where id=4 | 23514",
            "update requests set topic_id=2 where id=13 | 23514",
            "update requests set proposal='' where id=4 | 23514",
            "update requests set area_id=null where id=4 | 23514",
            "insert into requests(student_id,mentor_id,topic_id,area_id,kind,status,motivation,experience,title,proposal,submitted_at) select student_id,mentor_id,topic_id,area_id,kind,'SUBMITTED',motivation,experience,title,proposal,now() from requests where id=4 | 23505",
            "update topics set difficulty=null where id=1 | 23514",
            "update topics set tech='' where id=1 | 23514",
            "update topics set status='ASSIGNED' where id=2 | 23514",
            "update topics set status='ARCHIVED' where id=1 | 23514",
            "update areas set active=false where id=1 | 23514",
            "delete from mentor_areas where mentor_id=2 and area_id=1 | 23514",
            "insert into thesis_drafts(id,student_id,answers,step) values(gen_random_uuid(),7,'{}',4) | 23514",
            "insert into users(first_name,last_name,email,password_hash,role) values('А','Б','STUDENT@thesishub.example','x','STUDENT') | 23505",
            "update mentors set accepting=true where source is not null | 23514"})
    void invalidRowIsRefused(String change, String state) {
        refused(state, change);
    }

    @Test
    void publicProfileCannotReceiveATopicApplication() {
        refused("23514", "update mentors set accepting=false where id=2",
                "insert into requests(student_id,mentor_id,topic_id,area_id,kind,status,motivation,experience,title,proposal,submitted_at) "
                        +
                        "select 14,mentor_id,id,area_id,'TOPIC_APPLICATION','SUBMITTED','М','И',title,'П',now() from topics where id=2");
    }

    @Test
    void academicEditsKeepThePreviousValue() {
        Long id = db.queryForObject("select min(id) from mentors where source is not null", Long.class);
        String before = db.queryForObject("select bio from mentors where id=?", String.class, id);
        db.update("update mentors set bio='Нова биографија' where id=?", id);
        assertEquals(before, db.queryForObject(
                "select previous_bio from academic_history where mentor_id=? order by id desc limit 1", String.class,
                id));
    }
}
