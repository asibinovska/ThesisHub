package mk.thesishub.model;

import jakarta.persistence.*;

import java.util.*;

@Entity
@Table(name = "students")
public class Student {
    @Id
    public Long id;
    public String studentIndex;
    public String program;
    public String interests;
}
