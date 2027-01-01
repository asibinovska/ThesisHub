package mk.thesishub;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import mk.thesishub.model.*;
import mk.thesishub.service.*;
import org.junit.jupiter.api.*;

class RecommendationTest {
    RecommendationService service = new RecommendationService();
    Topic t = new Topic();
    Map<String, String> p =
            new HashMap<>(
                    Map.of(
                            "area",
                            "1",
                            "tech",
                            "Java,SQL",
                            "time",
                            "4",
                            "kind",
                            "PRACTICAL",
                            "level",
                            "BEGINNER"));

    @BeforeEach
    void init() {
        t.areaId = 1L;
        t.tech = "Java,SQL";
        t.estimatedMonths = 4;
        t.kind = "PRACTICAL";
        t.difficulty = "BEGINNER";
    }

    RecommendationService.Result score() {
        return service.score(p, t);
    }

    @Test
    void full() {
        assertEquals(100, score().percent());
    }

    @Test
    void example() {
        t.tech = "Java,Spring Boot,PostgreSQL,Docker";
        t.difficulty = "INTERMEDIATE";
        p.put("tech", "Java,Spring Boot,PostgreSQL");
        assertEquals(88.75, score().raw());
        assertEquals(89, score().percent());
        assertTrue(score().parts().get(1).note().contains("За учење — Docker"));
    }

    @Test
    void zero() {
        t.areaId = 2L;
        t.tech = "JavaScript";
        t.kind = "RESEARCH";
        t.estimatedMonths = 6;
        t.difficulty = "ADVANCED";
        assertEquals(0, score().percent());
    }

    @Test
    void severalAreas() {
        p.put("area", "2,1,3");
        assertEquals(100, score().percent());
    }

    @Test
    void none() {
        p.put("tech", "");
        assertEquals(75, score().percent());
    }

    @Test
    void missing() {
        t.tech = null;
        assertEquals(75, score().total());
        assertEquals(100, score().percent());
    }

    @Test
    void noKind() {
        p.put("kind", "ANY");
        t.kind = "MIXED";
        assertEquals(80, score().total());
        assertEquals(100, score().percent());
    }

    @Test
    void flexible() {
        p.put("time", "FLEX");
        t.estimatedMonths = 8;
        assertEquals(90, score().total());
        assertEquals(100, score().percent());
    }

    @Test
    void normalise() {
        p.put("level", "ANY");
        t.kind = "MIXED";
        assertEquals(89, score().percent());
    }

    @Test
    void duplicates() {
        t.tech = "Java,java, SQL,SQL";
        p.put("tech", "Java,Java");
        assertEquals(87.5, score().raw());
    }

    @Test
    void casing() {
        p.put("tech", " JAVA ,sql ");
        assertEquals(100, score().percent());
    }

    @Test
    void oneExtraMonth() {
        t.estimatedMonths = 5;
        assertEquals(95, score().percent());
    }

    @Test
    void theory() {
        p.put("kind", "THEORETICAL");
        t.kind = "MIXED";
        assertEquals(80, score().percent());
    }

    @Test
    void empty() {
        var r = service.score(Map.of(), new Topic());
        assertEquals(0, r.total());
        assertEquals(0, r.percent());
    }
}
