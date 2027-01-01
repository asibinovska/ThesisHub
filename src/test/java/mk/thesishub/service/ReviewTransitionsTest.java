package mk.thesishub.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import mk.thesishub.model.Account;
import mk.thesishub.model.Submission;
import mk.thesishub.repository.SubmissionRepo;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.util.LinkedMultiValueMap;

class ReviewTransitionsTest {
    @ParameterizedTest
    @CsvSource({
            "SUBMITTED,review,UNDER_REVIEW", "UNDER_REVIEW,correct,REVISION_REQUESTED",
            "UNDER_REVIEW,reject,REJECTED", "UNDER_REVIEW,accept,ACCEPTED",
            "SUBMITTED,withdraw,WITHDRAWN", "REVISION_REQUESTED,withdraw,WITHDRAWN",
            "SUBMITTED,accept,BLOCKED", "ACCEPTED,review,BLOCKED", "REJECTED,withdraw,BLOCKED",
            "REVISION_REQUESTED,accept,BLOCKED"
    })
    void reviewTransitions(String initial, String action, String expected) {
        var hub = spy(new Hub());
        hub.em = mock(EntityManager.class);
        var query = mock(Query.class, RETURNS_SELF);
        when(hub.em.createNativeQuery(anyString())).thenReturn(query);
        var actor = new Account();
        actor.role = action.equals("withdraw") ? "STUDENT" : "MENTOR";
        actor.id = action.equals("withdraw") ? 7L : 2L;
        var request = new Submission();
        request.id = 11L;
        request.mentorId = 2L;
        request.studentId = 7L;
        request.status = initial;
        request.submittedAt = LocalDateTime.now();
        var catalog = new Catalog();
        catalog.me = actor;
        catalog.requests = Map.of(request.id, request);
        // Since V22 an acceptance also loads the student's other requests.
        hub.requests = mock(SubmissionRepo.class);
        when(hub.requests.findByStudentId(request.studentId)).thenReturn(List.of(request));
        doReturn(catalog).when(hub).read(actor.id.toString());
        var fields = new LinkedMultiValueMap<String, String>();
        fields.add("reviewRevision", "0");
        fields.add("feedback", "Тест образложение");
        if (expected.equals("BLOCKED")) {
            assertThrows(IllegalArgumentException.class,
                    () -> hub.write(actor.id.toString(), action, request.id, fields));
            assertEquals(initial, request.status);
            assertEquals(0, request.reviewRevision);
        } else {
            hub.write(actor.id.toString(), action, request.id, fields);
            assertEquals(expected, request.status);
            assertEquals(1, request.reviewRevision);
            assertEquals(expected.equals("ACCEPTED") ? "ACTIVE" : null, request.agreement);
            verify(query).executeUpdate();
        }
    }
}
