package mk.thesishub.service;

import static org.springframework.http.HttpStatus.*;

import java.util.*;
import java.util.stream.*;

import mk.thesishub.model.*;
import org.springframework.web.server.ResponseStatusException;

public class Catalog {
    public Map<Long, Account> users;
    public Map<Long, Mentor> mentors;
    public Map<Long, Student> students;
    public Map<Long, Topic> topics;
    public Map<Long, Area> areas;
    public Map<Long, Submission> requests;
    public Account me;

    public record Relevance(Long topicId, Long mentorId, String reason) {
    }

    public List<Relevance> relevance = List.of();

    public List<Relevance> topicLinks(Long topicId) {
        return relevance.stream().filter(link -> link.topicId().equals(topicId)).toList();
    }

    public List<Relevance> mentorLinks(Long mentorId) {
        return relevance.stream().filter(link -> link.mentorId().equals(mentorId))
                .filter(link -> topics.containsKey(link.topicId()) && publicTopic(topics.get(link.topicId())))
                .toList();
    }

    public boolean sampleWorkflows;

    public String base() {
        return me == null ? "" : "/" + me.role.toLowerCase(Locale.ROOT);
    }

    public boolean role(String role) {
        return me != null && role.equals(me.role);
    }

    public Long id() {
        return me == null ? null : me.id;
    }

    public Long canonical(Long id) {
        var m = id == null ? null : mentors.get(id);
        return m == null || m.profileId == null ? id : m.profileId;
    }

    public String intake(Long id) {
        var account = recipient(id);
        if (open(account)) {
            return mentors.get(account).sample ? "Демо · Прима барања" : "Прима барања во ThesisHub";
        }
        if (mentors.get(id).source != null && account.equals(id)) {
            return "Јавен профил · Само контакт и PDF";
        }
        return accountEnabled(account) ? "Приемот е паузиран" : "Сметката е неактивна";
    }

    public boolean accepting(Topic t) {
        return "AVAILABLE".equals(t.status) && publicTopic(t) && open(t.mentorId)
                && t.difficulty != null && t.estimatedMonths != null;
    }

    public String denial(Topic t) {
        if (!accepting(t)) {
            return "Темата моментално не прима апликации.";
        }
        if (me != null && !role("STUDENT")) {
            return "Потребна е студентска сметка.";
        }
        if (active(id()) != null) {
            return "Веќе имаш првична согласност.";
        }
        if (applied(t.id)) {
            return "Веќе имаш поднесено барање.";
        }
        return "";
    }

    public boolean canApply(Topic t) {
        return denial(t).isEmpty();
    }

    public Long recipient(Long profile) {
        if (profile == null) {
            return null;
        }
        return mentors.values().stream().filter(m -> profile.equals(m.profileId) && accountEnabled(m.id))
                .map(m -> m.id).findFirst().orElse(profile);
    }

    public boolean open(Long key) {
        if (key == null) {
            return false;
        }
        var m = mentors.get(key);
        return m != null && m.source == null && m.accepting && accountEnabled(key);
    }

    public boolean accountEnabled(Long key) {
        var u = users.get(key);
        var m = mentors.get(key);
        return u != null && u.active && (m == null || (m.source == null && (!m.sample || sampleWorkflows)));
    }

    public boolean publicTopic(Topic t) {
        return (areas == null || areas.get(t.areaId) == null || areas.get(t.areaId).active) && (t.idea()
                || (t.official()
                && mentors.containsKey(t.mentorId)
                && mentors.get(t.mentorId).source != null)
                || (t.visible() && accountEnabled(t.mentorId)));
    }

    public long origins(String status) {
        return topics.values().stream().filter(this::publicTopic).filter(t -> status.equals(t.status)).count();
    }

    public long publicCount(Long area) {
        return topics.values().stream().filter(this::publicTopic).filter(t -> area.equals(t.areaId)).count();
    }

    public List<Area> topicAreas() {
        return options().stream().filter(area -> publicCount(area.id) > 0).toList();
    }

    public List<String> topicTags() {
        return published().stream().flatMap(topic -> topic.tags().stream()).distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public long ideas(Long area) {
        return topics.values().stream().filter(t -> t.idea() && area.equals(t.areaId)).count();
    }

    public boolean potential(Long key) {
        if (key == null) {
            return false;
        }
        var mentor = mentors.get(key);
        return mentor != null && (mentor.source != null || open(key));
    }

    public String title(Submission r) {
        return r.title != null ? r.title : topics.get(r.topicId).title;
    }

    public boolean busy(Long key) {
        return requests.values().stream()
                .anyMatch(
                        r ->
                                (key.equals(r.studentId) || key.equals(r.mentorId))
                                        && (r.inProgress() || "ACTIVE".equals(r.agreement)));
    }

    public Submission active(Long student) {
        return requests.values().stream()
                .filter(r -> r.studentId.equals(student) && r.reserves())
                .findFirst()
                .orElse(null);
    }

    public long count(Long mentor, Long area) {
        return topics.values().stream()
                .filter(
                        t ->
                                accepting(t)
                                        && (mentor == null || canonical(mentor).equals(canonical(t.mentorId)))
                                        && (area == null || area.equals(t.areaId)))
                .count();
    }

    public long pending(Long topic) {
        return requests.values().stream().filter(r -> r.inProgress() && topic.equals(r.topicId)).count();
    }

    public String requestLink(Topic t) {
        var agreement = active(id());
        if (agreement != null) {
            return "/student/requests/" + agreement.id;
        }
        return inbox().stream().filter(r -> t.id.equals(r.topicId) && r.inProgress())
                .map(r -> "/student/requests/" + r.id).findFirst().orElse("/student/requests");
    }

    public boolean applied(Long topic) {
        return requests.values().stream()
                .anyMatch(r -> r.inProgress() && topic.equals(r.topicId) && r.studentId.equals(id()));
    }

    public static void allow(boolean ok) {
        if (!ok) {
            throw new ResponseStatusException(FORBIDDEN);
        }
    }

    public static <T> T need(T item) {
        if (item == null) {
            throw new ResponseStatusException(NOT_FOUND);
        }
        return item;
    }

    public Submission own(Long key) {
        allow(requests.containsKey(key));
        var r = requests.get(key);
        allow(role("MENTOR") && r.mentorId.equals(id()) || role("STUDENT") && r.studentId.equals(id()));
        return r;
    }

    public Topic mine(Long key) {
        var t = need(topics.get(key));
        allow(role("MENTOR") && Objects.equals(t.mentorId, id()));
        return t;
    }

    public List<Area> options() {
        return areas.values().stream().filter(a -> a.active).toList();
    }

    public List<Mentor> professors() {
        return directory().stream().filter(m -> m.source != null).toList();
    }

    public List<Mentor> directory() {
        return mentors.values().stream()
                .filter(m -> m.source != null || (m.profileId == null && accountEnabled(m.id)))
                .toList();
    }

    public List<Topic> published() {
        return topics.values().stream()
                .filter(this::publicTopic)
                .sorted(Comparator.comparing((Topic t) -> t.published).reversed().thenComparing(t -> t.id))
                .toList();
    }

    public List<Submission> inbox() {
        return requests.values().stream()
                .filter(r -> role("ADMIN") || r.studentId.equals(id()) || r.mentorId.equals(id()))
                .sorted(Comparator.comparing((Submission r) -> r.submittedAt == null ? r.created : r.submittedAt)
                        .reversed())
                .toList();
    }

    public String initials(Long key) {
        var u = users.get(key);
        return u.firstName.substring(0, 1) + u.lastName.substring(0, 1);
    }
}
