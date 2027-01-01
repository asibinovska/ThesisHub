package mk.thesishub.model;

import jakarta.persistence.*;

import java.text.*;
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

    private static final Collator ALPHABET = macedonianAlphabet();

    public static final Comparator<Area> BY_NAME = Comparator.comparing(area -> area.name, ALPHABET);

    // Java sorts Ѓ next to Г and Ќ next to К. In the Macedonian alphabet they follow Д and Т.
    private static Collator macedonianAlphabet() {
        var standard = (RuleBasedCollator) Collator.getInstance(Locale.forLanguageTag("mk"));
        try {
            return new RuleBasedCollator(standard.getRules() + " & Д < ѓ , Ѓ & Т < ќ , Ќ");
        } catch (ParseException e) {
            throw new IllegalStateException(e);
        }
    }
}
