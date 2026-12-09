package campusfind;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class SmokeTest {
    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory("campusfind-smoke-");
        LocalDatabase database = new LocalDatabase(folder);
        if (database.hasOffice()) throw new AssertionError("unexpected office account");
        database.register("student@example.edu", "student-password-123".toCharArray(), "student");
        database.register("office@example.edu", "office-password-123".toCharArray(), "office");
        if (!database.hasOffice()) throw new AssertionError("office account missing");
        if (!"student".equals(database.authenticate("student@example.edu", "student-password-123".toCharArray())))
            throw new AssertionError("student authentication failed");
        if (!"office".equals(database.authenticate("office@example.edu", "office-password-123".toCharArray())))
            throw new AssertionError("office authentication failed");
        if (database.authenticate("student@example.edu", "wrong-password".toCharArray()) != null)
            throw new AssertionError("wrong password accepted");
        CampusFind.Report draft = new CampusFind.Report("", "", "Black umbrella", "Other", "found",
            "2026-12-09", "Library", "Small black folding umbrella", "");
        CampusFind.Report saved = database.save(draft, "student@example.edu");
        if (saved.id().isBlank()) throw new AssertionError("report ID not assigned");
        List<CampusFind.Report> all = new LocalDatabase(folder).all();
        if (all.size() != 1 || !all.get(0).name().equals("Black umbrella"))
            throw new AssertionError("report persistence failed");
        if (new CampusFind.ReportIndex(all).search("umbrella", "found", "Other").size() != 1)
            throw new AssertionError("search failed");
        if (new CampusFind.ReportIndex(List.of()).all().size() != 0)
            throw new AssertionError("demo records still appear");
        System.out.println("CampusFind SQLite, account, report, search smoke tests passed.");
    }
}
