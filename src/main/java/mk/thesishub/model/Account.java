package mk.thesishub.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "users")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String firstName;
    public String lastName;
    public String email;
    public String passwordHash;
    public String role;
    public boolean active;
    public LocalDateTime created;

    public String name() {
        return firstName + " " + lastName;
    }
}
