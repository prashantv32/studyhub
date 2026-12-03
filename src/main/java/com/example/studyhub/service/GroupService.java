package com.example.studyhub.service;

import com.example.studyhub.dto.GroupForm;
import com.example.studyhub.model.*;
import com.example.studyhub.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

/** Study group rules: joining, approval, posts, shared notes and sessions. */
@Service
public class GroupService {

    private final StudyGroupRepository groups;
    private final GroupMembershipRepository memberships;
    private final GroupPostRepository posts;
    private final GroupSharedNoteRepository shared;
    private final GroupSessionRepository sessions;
    private final SubjectRepository subjects;
    private final NoteRepository notes;

    public GroupService(StudyGroupRepository groups, GroupMembershipRepository memberships,
                        GroupPostRepository posts, GroupSharedNoteRepository shared,
                        GroupSessionRepository sessions, SubjectRepository subjects, NoteRepository notes) {
        this.groups = groups;
        this.memberships = memberships;
        this.posts = posts;
        this.shared = shared;
        this.sessions = sessions;
        this.subjects = subjects;
        this.notes = notes;
    }

    public StudyGroup get(Long id) {
        return groups.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
    }

    /** OWNER, MEMBER, PENDING or NONE. */
    public String stateOf(StudyGroup g, User u) {
        return memberships.findByGroupAndUser(g, u)
                .map(m -> m.getStatus() == MemberStatus.PENDING ? "PENDING"
                        : (m.getRole() == GroupRole.OWNER ? "OWNER" : "MEMBER"))
                .orElse("NONE");
    }

    @Transactional
    public StudyGroup create(User owner, GroupForm f) {
        Subject s = subjects.findById(f.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Choose a valid subject"));
        StudyGroup g = new StudyGroup();
        g.setName(f.getName().trim());
        g.setSubject(s);
        g.setDescription(f.getDescription() == null ? "" : f.getDescription().trim());
        g.setPublicGroup(f.isPublicGroup());
        g.setMaxMembers(f.getMaxMembers());
        g.setOwner(owner);
        groups.save(g);
        memberships.save(new GroupMembership(g, owner, GroupRole.OWNER, MemberStatus.ACTIVE));
        return g;
    }

    /** Returns the message to show the student. */
    @Transactional
    public String join(Long groupId, User u) {
        StudyGroup g = get(groupId);
        if (memberships.findByGroupAndUser(g, u).isPresent()) {
            throw new IllegalArgumentException("You are already in this group or have a pending request");
        }
        if (g.isPublicGroup()) {
            if (memberships.countByGroupAndStatus(g, MemberStatus.ACTIVE) >= g.getMaxMembers()) {
                throw new IllegalArgumentException("This group is full");
            }
            memberships.save(new GroupMembership(g, u, GroupRole.MEMBER, MemberStatus.ACTIVE));
            return "You joined " + g.getName();
        }
        memberships.save(new GroupMembership(g, u, GroupRole.MEMBER, MemberStatus.PENDING));
        return "Request sent. The group owner will review it.";
    }

    @Transactional
    public void leave(Long groupId, User u) {
        StudyGroup g = get(groupId);
        GroupMembership m = memberships.findByGroupAndUser(g, u)
                .orElseThrow(() -> new IllegalArgumentException("You are not in this group"));
        if (m.getRole() == GroupRole.OWNER) {
            throw new IllegalArgumentException("Owners can't leave their own group");
        }
        memberships.delete(m);
    }

    @Transactional
    public void approve(Long groupId, Long membershipId, User me) {
        StudyGroup g = get(groupId);
        requireOwner(g, me);
        GroupMembership m = membershipOf(g, membershipId);
        if (memberships.countByGroupAndStatus(g, MemberStatus.ACTIVE) >= g.getMaxMembers()) {
            throw new IllegalArgumentException("This group is full");
        }
        m.setStatus(MemberStatus.ACTIVE);
        memberships.save(m);
    }

    /** Removes a member, or rejects a pending request. */
    @Transactional
    public void removeMember(Long groupId, Long membershipId, User me) {
        StudyGroup g = get(groupId);
        requireOwner(g, me);
        GroupMembership m = membershipOf(g, membershipId);
        if (m.getRole() == GroupRole.OWNER) {
            throw new IllegalArgumentException("The owner can't be removed");
        }
        memberships.delete(m);
    }

    @Transactional
    public void post(Long groupId, User me, String text) {
        StudyGroup g = get(groupId);
        requireActive(g, me);
        String t = text == null ? "" : text.trim();
        if (t.isEmpty() || t.length() > 800) {
            throw new IllegalArgumentException("Posts must be 1 to 800 characters");
        }
        GroupPost p = new GroupPost();
        p.setGroup(g);
        p.setAuthor(me);
        p.setText(t);
        posts.save(p);
    }

    @Transactional
    public void shareNote(Long groupId, User me, Long noteId) {
        StudyGroup g = get(groupId);
        requireActive(g, me);
        Note n = notes.findById(noteId)
                .filter(x -> !x.isRemoved())
                .orElseThrow(() -> new IllegalArgumentException("Choose a note to share"));
        if (shared.existsByGroupAndNote(g, n)) {
            throw new IllegalArgumentException("That note is already shared in this group");
        }
        GroupSharedNote s = new GroupSharedNote();
        s.setGroup(g);
        s.setNote(n);
        s.setSharedBy(me);
        shared.save(s);
    }

    @Transactional
    public void createSession(Long groupId, User me, String title, LocalDateTime startsAt, String location) {
        StudyGroup g = get(groupId);
        requireOwner(g, me);
        String t = title == null ? "" : title.trim();
        String loc = location == null ? "" : location.trim();
        if (t.length() < 3 || t.length() > 80) {
            throw new IllegalArgumentException("Session title must be 3 to 80 characters");
        }
        if (loc.isEmpty() || loc.length() > 120) {
            throw new IllegalArgumentException("Add a place or meeting link (up to 120 characters)");
        }
        if (startsAt == null) {
            throw new IllegalArgumentException("Pick a date and time");
        }
        GroupSession s = new GroupSession();
        s.setGroup(g);
        s.setTitle(t);
        s.setStartsAt(startsAt);
        s.setLocation(loc);
        s.setCreatedBy(me);
        sessions.save(s);
    }

    @Transactional
    public void toggleAttend(Long groupId, Long sessionId, User me) {
        StudyGroup g = get(groupId);
        requireActive(g, me);
        GroupSession s = sessions.findById(sessionId)
                .filter(x -> x.getGroup().getId().equals(g.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
        if (s.isAttending(me.getId())) {
            s.getAttendees().removeIf(x -> x.getId().equals(me.getId()));
        } else {
            s.getAttendees().add(me);
        }
        sessions.save(s);
    }

    // ---------- guards ----------

    private void requireActive(StudyGroup g, User u) {
        boolean ok = memberships.findByGroupAndUser(g, u)
                .map(m -> m.getStatus() == MemberStatus.ACTIVE).orElse(false);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Join this group first");
        }
    }

    private void requireOwner(StudyGroup g, User u) {
        if (!g.getOwner().getId().equals(u.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the group owner can do this");
        }
    }

    private GroupMembership membershipOf(StudyGroup g, Long membershipId) {
        GroupMembership m = memberships.findById(membershipId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
        if (!m.getGroup().getId().equals(g.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found");
        }
        return m;
    }
}
