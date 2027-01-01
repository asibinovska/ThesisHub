package mk.thesishub.model;

import java.util.List;

/** A dated snapshot of public academic information, independent of demo accounts. */
public record Academic(
        String verified,
        String edited,
        String interests,
        String hours,
        String consultationUrl,
        String directoryUrl,
        String reportUrl,
        String decisionUrl,
        List<Milestone> timeline,
        List<Teaching> teaching,
        List<Course> unclassified) {

    public record Milestone(int year, String description, String url) {
    }

    public record Course(String title, String url) {
    }

    public record Teaching(String year, String url, List<Course> winter, List<Course> summer) {
    }
}
