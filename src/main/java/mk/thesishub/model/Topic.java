package mk.thesishub.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "topics")
public class Topic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Version
    public long version;
    public Long mentorId;
    public Long areaId;
    public String title;
    public String summary;
    public String description;
    public String objective;
    public String requirements;
    public String tech;
    public String outcome;
    public String kind;
    public String difficulty;
    public Integer estimatedMonths;
    public String status;
    public String source;

    public boolean idea() {
        return "IDEA".equals(status);
    }

    public boolean official() {
        return "OFFICIAL".equals(status);
    }

    public LocalDateTime published;

    public boolean visible() {
        return "AVAILABLE".equals(status) || "ASSIGNED".equals(status);
    }

    public boolean editable() {
        return "AVAILABLE".equals(status) || "DRAFT".equals(status);
    }

    public List<String> tags() {
        return tech == null ? List.of() :
                Arrays.stream(tech.split(",")).map(String::strip).filter(tag -> !tag.isEmpty()).toList();
    }
}
