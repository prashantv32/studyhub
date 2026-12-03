package com.example.studyhub.service;

import com.example.studyhub.dto.NoteForm;
import com.example.studyhub.model.*;
import com.example.studyhub.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** All note rules live here: upload, search, rating, points, bookmarks, reports. */
@Service
public class NoteService {

    public static final int POINTS_UPLOAD = 10;
    public static final int POINTS_DOWNLOAD = 2;
    public static final int POINTS_FIVE_STAR = 5;
    public static final int PAGE_SIZE = 9;

    private final NoteRepository notes;
    private final SubjectRepository subjects;
    private final UserRepository users;
    private final NoteRatingRepository ratings;
    private final NoteCommentRepository comments;
    private final BookmarkRepository bookmarks;
    private final ReportRepository reports;
    private final StorageService storage;

    public NoteService(NoteRepository notes, SubjectRepository subjects, UserRepository users,
                       NoteRatingRepository ratings, NoteCommentRepository comments,
                       BookmarkRepository bookmarks, ReportRepository reports, StorageService storage) {
        this.notes = notes;
        this.subjects = subjects;
        this.users = users;
        this.ratings = ratings;
        this.comments = comments;
        this.bookmarks = bookmarks;
        this.reports = reports;
        this.storage = storage;
    }

    // ---------- reading ----------

    public Note getVisible(Long id, User viewer) {
        Note n = notes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
        if (n.isRemoved() && !viewer.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This note has been removed");
        }
        return n;
    }

    public Page<Note> search(String q, Long subjectId, Integer semester, String sort, int page) {
        Specification<Note> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isFalse(root.<Boolean>get("removed")));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), like),
                        cb.like(cb.lower(root.<String>get("tags")), like),
                        cb.like(cb.lower(root.<String>get("description")), like)));
            }
            if (subjectId != null) {
                p.add(cb.equal(root.get("subject").get("id"), subjectId));
            }
            if (semester != null) {
                p.add(cb.equal(root.get("semester"), semester));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Sort s;
        if ("top".equals(sort)) {
            s = Sort.by(Sort.Order.desc("avgRating"), Sort.Order.desc("ratingCount"));
        } else if ("downloads".equals(sort)) {
            s = Sort.by(Sort.Order.desc("downloads"));
        } else {
            s = Sort.by(Sort.Order.desc("createdAt"));
        }
        return notes.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE, s));
    }

    /** Trending = good ratings + downloads + a small bonus for fresh notes. */
    public List<Note> trending() {
        LocalDateTime now = LocalDateTime.now();
        return notes.findByRemovedFalse().stream()
                .sorted(Comparator.comparingDouble((Note n) -> score(n, now)).reversed())
                .limit(6)
                .toList();
    }

    private double score(Note n, LocalDateTime now) {
        long days = Math.max(0, Duration.between(n.getCreatedAt(), now).toDays());
        return n.getAvgRating() * Math.min(n.getRatingCount(), 10)
                + n.getDownloads() * 0.5
                + Math.max(0, 14 - days);
    }

    public Integer myStars(Note note, User me) {
        return ratings.findByNoteAndUser(note, me).map(NoteRating::getStars).orElse(null);
    }

    public boolean isBookmarked(Note note, User me) {
        return bookmarks.findByNoteAndUser(note, me).isPresent();
    }

    public List<NoteComment> commentsFor(Note note) {
        return comments.findByNoteOrderByCreatedAtDesc(note);
    }

    public List<Note> uploadsOf(User me) {
        return notes.findByUploaderAndRemovedFalseOrderByCreatedAtDesc(me);
    }

    public List<Note> savedBy(User me) {
        return bookmarks.findByUserOrderByIdDesc(me).stream()
                .map(Bookmark::getNote)
                .filter(n -> !n.isRemoved())
                .toList();
    }

    // ---------- writing ----------

    @Transactional
    public Note create(User uploader, NoteForm f, MultipartFile file) {
        Subject subject = subjects.findById(f.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Choose a valid subject"));
        String stored = storage.store(file);
        String ext = StorageService.extensionOf(file.getOriginalFilename());

        Note n = new Note();
        n.setTitle(f.getTitle().trim());
        n.setDescription(f.getDescription().trim());
        n.setSubject(subject);
        n.setSemester(f.getSemester());
        n.setTags(f.getTags() == null ? "" : f.getTags().trim());
        n.setFileName(file.getOriginalFilename());
        n.setStoredName(stored);
        n.setContentType(StorageService.contentTypeFor(ext));
        n.setFileSize(file.getSize());
        n.setUploader(uploader);
        notes.save(n);
        award(uploader, POINTS_UPLOAD);
        return n;
    }

    @Transactional
    public void registerDownload(Note n, User viewer) {
        n.setDownloads(n.getDownloads() + 1);
        notes.save(n);
        if (!n.getUploader().getId().equals(viewer.getId())) {
            award(n.getUploader(), POINTS_DOWNLOAD);
        }
    }

    @Transactional
    public void rate(User me, Long noteId, int stars) {
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Pick between 1 and 5 stars");
        }
        Note n = getVisible(noteId, me);
        if (n.getUploader().getId().equals(me.getId())) {
            throw new IllegalArgumentException("You can't rate your own note");
        }
        Optional<NoteRating> existing = ratings.findByNoteAndUser(n, me);
        if (existing.isPresent()) {
            NoteRating r = existing.get();
            n.setRatingSum(n.getRatingSum() - r.getStars() + stars);
            r.setStars(stars);
            ratings.save(r);
        } else {
            NoteRating r = new NoteRating();
            r.setNote(n);
            r.setUser(me);
            r.setStars(stars);
            ratings.save(r);
            n.setRatingSum(n.getRatingSum() + stars);
            n.setRatingCount(n.getRatingCount() + 1);
            if (stars == 5) {
                award(n.getUploader(), POINTS_FIVE_STAR);
            }
        }
        n.setAvgRating(n.getRatingCount() == 0 ? 0 : (double) n.getRatingSum() / n.getRatingCount());
        notes.save(n);
    }

    @Transactional
    public void addComment(User me, Long noteId, String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty() || t.length() > 500) {
            throw new IllegalArgumentException("Comments must be 1 to 500 characters");
        }
        Note n = getVisible(noteId, me);
        NoteComment c = new NoteComment();
        c.setNote(n);
        c.setAuthor(me);
        c.setText(t);
        comments.save(c);
    }

    /** Returns true if the note is now saved, false if it was un-saved. */
    @Transactional
    public boolean toggleBookmark(User me, Long noteId) {
        Note n = getVisible(noteId, me);
        Optional<Bookmark> existing = bookmarks.findByNoteAndUser(n, me);
        if (existing.isPresent()) {
            bookmarks.delete(existing.get());
            return false;
        }
        Bookmark b = new Bookmark();
        b.setNote(n);
        b.setUser(me);
        bookmarks.save(b);
        return true;
    }

    @Transactional
    public void report(User me, Long noteId, String reason) {
        String r = reason == null ? "" : reason.trim();
        if (r.length() < 5 || r.length() > 300) {
            throw new IllegalArgumentException("Explain the problem in 5 to 300 characters");
        }
        Note n = getVisible(noteId, me);
        if (reports.existsByNoteAndReporterAndStatus(n, me, ReportStatus.OPEN)) {
            throw new IllegalArgumentException("You already reported this note");
        }
        Report rep = new Report();
        rep.setNote(n);
        rep.setReporter(me);
        rep.setReason(r);
        reports.save(rep);
    }

    /** Uploader or admin can remove a note. Open reports on it are closed. */
    @Transactional
    public void remove(User me, Long noteId) {
        Note n = getVisible(noteId, me);
        if (!me.isAdmin() && !n.getUploader().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only remove your own notes");
        }
        n.setRemoved(true);
        notes.save(n);
        for (Report r : reports.findByNote(n)) {
            if (r.getStatus() == ReportStatus.OPEN) {
                r.setStatus(ReportStatus.ACTIONED);
                reports.save(r);
            }
        }
    }

    private void award(User u, int points) {
        u.setPoints(u.getPoints() + points);
        users.save(u);
    }
}
