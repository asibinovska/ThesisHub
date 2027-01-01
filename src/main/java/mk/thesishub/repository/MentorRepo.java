package mk.thesishub.repository;

import mk.thesishub.model.Mentor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorRepo extends JpaRepository<Mentor, Long> {
}
