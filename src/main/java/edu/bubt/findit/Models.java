package edu.bubt.findit;
import java.time.LocalDate;

record User(long id, String name, String email, String role) {
    boolean admin() { return role.equals("ADMIN"); }
}
record ItemReport(long id, long owner, String type, String name, String category, String color,
                  String description, LocalDate date, String precision, String location, String status) {}
record ReportInput(String type, String name, String category, String color, String description,
                   LocalDate date, String precision, String location) {}
record ItemImage(long id, long reportId, Long claimId, String path) {}
record Match(long id, long lostId, long foundId, String lostName, String foundName, double score, String source) {}
record Claim(long id, long matchId, long claimant, String claimantName, long lostId, long foundId,
             String item, String evidence, String status, String note) {}
record Summary(long lost, long found, long suggestions, long verified, long returned) {}
