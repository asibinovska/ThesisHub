package mk.thesishub.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import mk.thesishub.model.*;
import org.junit.jupiter.api.Test;

class MatchOriginsTest {
    @Test
    void noExperienceAndOmittedSkillsAreDistinct() {
        var engine = new RecommendationService();
        var t = new Topic();
        t.areaId = 3L;
        t.tech = "Java, Python";
        t.kind = "PRACTICAL";
        t.status = "IDEA";
        t.id = 4L;
        assertEquals(35, engine.score(Map.of("area", "3"), t).total());
        assertEquals(60, engine.score(Map.of("area", "3", "tech", ""), t).total());
        assertEquals(58, engine.score(Map.of("area", "3", "tech", ""), t).percent());
        assertEquals(79, engine.score(Map.of("area", "3", "tech", "JAVA"), t).percent());
        var c = new Catalog();
        c.topics = Map.of(4L, t);
        c.requests = Map.of();
        c.sampleWorkflows = true;
        assertSame(t, engine.rank(c, Map.of("area", "3")).getFirst().topic());
        t.tech = null;
        assertEquals(35, engine.score(Map.of("area", "3", "tech", "Java"), t).total());
    }
}
