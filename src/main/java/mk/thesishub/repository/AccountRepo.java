package mk.thesishub.repository;

import mk.thesishub.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepo extends JpaRepository<Account, Long> {
    java.util.Optional<Account> findByEmailIgnoreCase(String email);
}
