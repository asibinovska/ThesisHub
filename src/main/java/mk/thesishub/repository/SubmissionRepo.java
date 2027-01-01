package mk.thesishub.repository;

import mk.thesishub.model.Submission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepo extends JpaRepository<Submission, Long> {
    java.util.List<Submission> findByStudentId(Long studentId);

    java.util.List<Submission> findByMentorId(Long mentorId);
}
