package mk.thesishub.model;

import jakarta.persistence.*;

import java.util.*;

@Entity
@Table(name = "mentors")
public class Mentor {
    @Id
    public Long id;
    public Long profileId;
    public String degree;
    public String bio;
    public String contact;
    public boolean accepting;
    public boolean sample;
    public String source;

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    public Academic academic;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "mentor_areas",
            joinColumns = @JoinColumn(name = "mentor_id"),
            inverseJoinColumns = @JoinColumn(name = "area_id"))
    public Set<Area> areas = new LinkedHashSet<>();

    // Hibernate keeps the set unordered, so every list shown to the user comes from here.
    public List<Area> sortedAreas() {
        return areas.stream().sorted(Area.BY_NAME).toList();
    }

    public boolean has(Long key) {
        return areas.stream().anyMatch(a -> a.id.equals(key));
    }
}
