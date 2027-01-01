package mk.thesishub.model;

import jakarta.persistence.*;

import java.util.*;

@Entity
@Table(name = "areas")
public class Area {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String name;
    public String description;
    public boolean active;
}
