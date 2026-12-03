package com.example.studyhub.config;

import com.example.studyhub.model.*;
import com.example.studyhub.repository.*;
import com.example.studyhub.service.StorageService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Fills an empty database with demo users, notes, groups and activity. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository users;
    private final SubjectRepository subjects;
    private final NoteRepository notes;
    private final NoteRatingRepository ratings;
    private final NoteCommentRepository comments;
    private final StudyGroupRepository groups;
    private final GroupMembershipRepository memberships;
    private final GroupPostRepository posts;
    private final GroupSharedNoteRepository shared;
    private final GroupSessionRepository sessions;
    private final PasswordEncoder encoder;
    private final StorageService storage;

    public DataSeeder(UserRepository users, SubjectRepository subjects, NoteRepository notes,
                      NoteRatingRepository ratings, NoteCommentRepository comments,
                      StudyGroupRepository groups, GroupMembershipRepository memberships,
                      GroupPostRepository posts, GroupSharedNoteRepository shared,
                      GroupSessionRepository sessions, PasswordEncoder encoder, StorageService storage) {
        this.users = users;
        this.subjects = subjects;
        this.notes = notes;
        this.ratings = ratings;
        this.comments = comments;
        this.groups = groups;
        this.memberships = memberships;
        this.posts = posts;
        this.shared = shared;
        this.sessions = sessions;
        this.encoder = encoder;
        this.storage = storage;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;

        // ----- subjects -----
        String[] names = {"Mathematics", "Physics", "Chemistry", "Data Structures", "Operating Systems",
                "DBMS", "Computer Networks", "Electronics", "English Communication"};
        Subject[] s = new Subject[names.length];
        for (int i = 0; i < names.length; i++) s[i] = subjects.save(new Subject(names[i]));

        // ----- users -----
        users.save(person("Admin", "admin@studyhub.edu", "admin123", Role.ADMIN));
        User aarav = users.save(person("Aarav Sharma", "aarav@studyhub.edu", "student123", Role.STUDENT));
        User priya = users.save(person("Priya Nair", "priya@studyhub.edu", "student123", Role.STUDENT));
        User rohan = users.save(person("Rohan Gupta", "rohan@studyhub.edu", "student123", Role.STUDENT));
        User meera = users.save(person("Meera Iyer", "meera@studyhub.edu", "student123", Role.STUDENT));

        // ----- notes: uploader, subject, semester, title, description, tags, downloads, daysAgo -----
        Note n1 = note(aarav, s[3], 3, "Trees and Graphs: one-page cheat sheet",
                "BFS, DFS, traversals, shortest paths and when to use which structure. Made for last-minute revision.",
                "trees, graphs, revision", 42, 2);
        Note n2 = note(priya, s[5], 4, "DBMS normalization explained with examples",
                "1NF to BCNF step by step with worked examples and the common exam traps.",
                "normalization, sql, exam", 31, 5);
        Note n3 = note(rohan, s[0], 2, "Linear algebra: eigenvalues made simple",
                "Intuition first, then the calculation. Includes five practice problems with answers.",
                "eigenvalues, matrices", 18, 9);
        Note n4 = note(meera, s[4], 5, "Operating Systems: process scheduling summary",
                "FCFS, SJF, Round Robin and priority scheduling with Gantt chart examples.",
                "scheduling, cpu, os", 25, 1);
        Note n5 = note(aarav, s[6], 5, "Computer Networks: TCP vs UDP and the OSI model",
                "Side by side comparison tables and a quick mnemonic for the seven layers.",
                "tcp, udp, osi", 12, 12);
        Note n6 = note(priya, s[1], 1, "Physics: kinematics formula sheet",
                "All equations of motion, projectile motion and circular motion on a single page.",
                "kinematics, formulas", 9, 20);
        Note n7 = note(rohan, s[3], 3, "Sorting algorithms: complexity at a glance",
                "Best, average and worst case for every common sort, plus stability notes.",
                "sorting, complexity", 20, 3);
        Note n8 = note(meera, s[7], 4, "Electronics: diode and transistor basics",
                "Biasing, characteristics and simple circuits. Includes diagrams you can follow.",
                "diode, transistor", 7, 15);

        // ----- ratings (reviewer, stars) -----
        rate(n1, priya, 5); rate(n1, rohan, 5); rate(n1, meera, 4);
        rate(n2, aarav, 5); rate(n2, rohan, 4); rate(n2, meera, 5);
        rate(n3, aarav, 4); rate(n3, priya, 4);
        rate(n4, aarav, 5); rate(n4, priya, 5); rate(n4, rohan, 5);
        rate(n5, priya, 4); rate(n5, meera, 3);
        rate(n6, rohan, 4);
        rate(n7, aarav, 5); rate(n7, priya, 4); rate(n7, meera, 5);
        rate(n8, aarav, 3);

        comment(n1, priya, "The graph traversal table saved me. Thank you!");
        comment(n1, rohan, "Could you add Dijkstra's algorithm in the next version?");
        comment(n2, aarav, "Clear examples. The BCNF section finally made sense.");
        comment(n4, rohan, "Round Robin Gantt charts are exactly what I needed.");

        // award points: uploads, downloads received and five-star ratings
        for (Note n : notes.findAll()) {
            User up = n.getUploader();
            int five = (int) ratings.findAll().stream()
                    .filter(r -> r.getNote().getId().equals(n.getId()) && r.getStars() == 5).count();
            up.setPoints(up.getPoints() + 10 + n.getDownloads() * 2 + five * 5);
            users.save(up);
        }

        // ----- groups -----
        StudyGroup g1 = group("DSA Interview Prep Squad", s[3], aarav, true, 15,
                "Daily problem solving, mock interviews and weekly revision of core data structures.");
        join(g1, priya); join(g1, rohan);
        post(g1, aarav, "Welcome everyone. This week we cover trees and graphs. Share any problems you get stuck on.");
        post(g1, priya, "I uploaded a cheat sheet in the notes tab. Add anything I missed.");
        post(g1, rohan, "Can we do a mock interview on Friday?");
        share(g1, n1, aarav); share(g1, n7, rohan);
        session(g1, aarav, "Graphs problem-solving hour", LocalDate.now().plusDays(2).atTime(18, 0),
                "Library, Discussion Room 2", priya, rohan);

        StudyGroup g2 = group("DBMS Exam Crunch", s[5], priya, true, 10,
                "Exam-focused group: normalization, transactions, SQL practice and past papers.");
        join(g2, meera); join(g2, aarav);
        post(g2, priya, "Past paper walkthrough on Sunday. Bring your doubts.");
        share(g2, n2, priya);
        session(g2, priya, "Past paper walkthrough", LocalDate.now().plusDays(4).atTime(16, 30),
                "https://meet.example.com/dbms-crunch", meera);

        StudyGroup g3 = group("Math Olympiad Circle", s[0], rohan, false, 8,
                "Invite-only group for hard problems. Request to join and the owner will review it.");
        memberships.save(new GroupMembership(g3, aarav, GroupRole.MEMBER, MemberStatus.PENDING));
        post(g3, rohan, "First problem set goes up on Monday.");
    }

    // ---------- helpers ----------

    private User person(String name, String email, String password, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        return u;
    }

    private Note note(User up, Subject sub, int sem, String title, String desc, String tags, int downloads, int daysAgo) {
        Note n = new Note();
        n.setTitle(title);
        n.setDescription(desc);
        n.setSubject(sub);
        n.setSemester(sem);
        n.setTags(tags);
        byte[] pdf = samplePdf(title);
        n.setStoredName(storage.storeBytes("pdf", pdf));
        n.setFileName(title.replaceAll("[^A-Za-z0-9]+", "-").toLowerCase() + ".pdf");
        n.setContentType("application/pdf");
        n.setFileSize(pdf.length);
        n.setUploader(up);
        n.setDownloads(downloads);
        n.setCreatedAt(LocalDateTime.now().minusDays(daysAgo));
        return notes.save(n);
    }

    private void rate(Note n, User by, int stars) {
        NoteRating r = new NoteRating();
        r.setNote(n);
        r.setUser(by);
        r.setStars(stars);
        ratings.save(r);
        n.setRatingSum(n.getRatingSum() + stars);
        n.setRatingCount(n.getRatingCount() + 1);
        n.setAvgRating((double) n.getRatingSum() / n.getRatingCount());
        notes.save(n);
    }

    private void comment(Note n, User by, String text) {
        NoteComment c = new NoteComment();
        c.setNote(n);
        c.setAuthor(by);
        c.setText(text);
        comments.save(c);
    }

    private StudyGroup group(String name, Subject sub, User owner, boolean isPublic, int max, String desc) {
        StudyGroup g = new StudyGroup();
        g.setName(name);
        g.setSubject(sub);
        g.setOwner(owner);
        g.setPublicGroup(isPublic);
        g.setMaxMembers(max);
        g.setDescription(desc);
        groups.save(g);
        memberships.save(new GroupMembership(g, owner, GroupRole.OWNER, MemberStatus.ACTIVE));
        return g;
    }

    private void join(StudyGroup g, User u) {
        memberships.save(new GroupMembership(g, u, GroupRole.MEMBER, MemberStatus.ACTIVE));
    }

    private void post(StudyGroup g, User by, String text) {
        GroupPost p = new GroupPost();
        p.setGroup(g);
        p.setAuthor(by);
        p.setText(text);
        posts.save(p);
    }

    private void share(StudyGroup g, Note n, User by) {
        GroupSharedNote sn = new GroupSharedNote();
        sn.setGroup(g);
        sn.setNote(n);
        sn.setSharedBy(by);
        shared.save(sn);
    }

    private void session(StudyGroup g, User by, String title, LocalDateTime at, String where, User... attending) {
        GroupSession gs = new GroupSession();
        gs.setGroup(g);
        gs.setTitle(title);
        gs.setStartsAt(at);
        gs.setLocation(where);
        gs.setCreatedBy(by);
        gs.getAttendees().add(by);
        for (User u : attending) gs.getAttendees().add(u);
        sessions.save(gs);
    }

    /** Tiny valid-enough PDF so the preview works for demo notes. */
    private byte[] samplePdf(String title) {
        String safe = title.replaceAll("[^A-Za-z0-9 :,.'-]", "").replace("(", "").replace(")", "");
        String stream = "BT /F1 16 Tf 30 90 Td (" + safe + ") Tj 0 -28 Td /F1 11 Tf (StudyHub demo note) Tj ET";
        String pdf = "%PDF-1.4\n"
                + "1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n"
                + "2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n"
                + "3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 520 160]/Contents 4 0 R"
                + "/Resources<</Font<</F1 5 0 R>>>>>>endobj\n"
                + "4 0 obj<</Length " + stream.length() + ">>stream\n" + stream + "\nendstream endobj\n"
                + "5 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj\n"
                + "trailer<</Root 1 0 R/Size 6>>\n%%EOF";
        return pdf.getBytes(StandardCharsets.ISO_8859_1);
    }
}
