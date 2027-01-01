package mk.thesishub.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "requests")
public class Submission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long studentId;
    public Long mentorId;
    public Long topicId;
    public Long sourceTopicId;
    public LocalDateTime submittedAt;
    public int reviewRevision;
    public Long areaId;
    public String kind;
    public String proposal, proposalKind;
    public Integer proposalMonths;
    public String status;
    public String motivation;
    public String experience;
    public String title;
    public String description;
    public String objective;
    public String tech;
    public String outcome;
    public String note;
    public String feedback;
    public LocalDateTime created;
    public LocalDateTime decided;
    public LocalDateTime closed;
    public String agreement;
    public LocalDateTime studentConfirmedAt;
    public LocalDateTime mentorConfirmedAt;

    public boolean reserves() {
        return "ACTIVE".equals(agreement) || "COMPLETED".equals(agreement);
    }

    public boolean structured() {
        return submittedAt != null;
    }

    public boolean inProgress() {
        return Set.of("PENDING", "SUBMITTED", "UNDER_REVIEW", "REVISION_REQUESTED").contains(status);
    }

    public String displayStatus() {
        return agreement == null ? status : agreement;
    }

    // Position in the five-step path shown to the student; the fifth step is outside ThesisHub.
    public int pathStep() {
        return "COMPLETED".equals(agreement) ? 5 : agreement != null ? 4
                : "REVISION_REQUESTED".equals(status) ? 2 : 3;
    }

    public boolean waiting() {
        return Set.of("SUBMITTED", "UNDER_REVIEW").contains(status);
    }

    public boolean inQueue(String filter) {
        return switch (filter) {
            case "" -> true;
            case "active" -> inProgress();
            case "waiting" -> waiting();
            case "processed" -> !inProgress() && !"ACTIVE".equals(agreement);
            case "drafts" -> false;
            case "ACCEPTED" -> "ACTIVE".equals(agreement);
            default -> filter.equals(displayStatus());
        };
    }
}
