package com.example.studyhub.controller;

import com.example.studyhub.dto.GroupCard;
import com.example.studyhub.dto.GroupForm;
import com.example.studyhub.model.*;
import com.example.studyhub.repository.*;
import com.example.studyhub.service.GroupService;
import com.example.studyhub.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class GroupController extends BaseController {

    private final GroupService groupService;
    private final NoteService noteService;
    private final StudyGroupRepository groupRepo;
    private final GroupMembershipRepository memberships;
    private final GroupPostRepository posts;
    private final GroupSharedNoteRepository shared;
    private final GroupSessionRepository sessions;
    private final SubjectRepository subjects;

    public GroupController(GroupService groupService, NoteService noteService, StudyGroupRepository groupRepo,
                           GroupMembershipRepository memberships, GroupPostRepository posts,
                           GroupSharedNoteRepository shared, GroupSessionRepository sessions,
                           SubjectRepository subjects) {
        this.groupService = groupService;
        this.noteService = noteService;
        this.groupRepo = groupRepo;
        this.memberships = memberships;
        this.posts = posts;
        this.shared = shared;
        this.sessions = sessions;
        this.subjects = subjects;
    }

    @GetMapping("/groups")
    public String list(@RequestParam(name = "q", defaultValue = "") String q, Principal principal, Model model) {
        User me = current(principal);
        List<GroupCard> cards = new ArrayList<>();
        for (StudyGroup g : groupRepo.findByNameContainingIgnoreCaseOrderByCreatedAtDesc(q.trim())) {
            cards.add(new GroupCard(g,
                    memberships.countByGroupAndStatus(g, MemberStatus.ACTIVE),
                    groupService.stateOf(g, me)));
        }
        model.addAttribute("cards", cards);
        model.addAttribute("q", q);
        model.addAttribute("active", "groups");
        return "groups/list";
    }

    @GetMapping("/groups/new")
    public String newForm(Model model) {
        model.addAttribute("form", new GroupForm());
        model.addAttribute("subjects", subjects.findAllByOrderByNameAsc());
        model.addAttribute("active", "groups");
        return "groups/new";
    }

    @PostMapping("/groups")
    public String create(@Valid @ModelAttribute("form") GroupForm form, BindingResult br,
                         Principal principal, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                StudyGroup g = groupService.create(current(principal), form);
                ra.addFlashAttribute("flashOk", "Group created. Invite classmates to join.");
                return "redirect:/groups/" + g.getId();
            } catch (IllegalArgumentException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        model.addAttribute("subjects", subjects.findAllByOrderByNameAsc());
        model.addAttribute("active", "groups");
        return "groups/new";
    }

    @GetMapping("/groups/{id}")
    public String detail(@PathVariable("id") Long id,
                         @RequestParam(name = "tab", defaultValue = "discussion") String tab,
                         Principal principal, Model model) {
        User me = current(principal);
        StudyGroup g = groupService.get(id);
        String state = groupService.stateOf(g, me);
        boolean owner = "OWNER".equals(state);
        boolean member = owner || "MEMBER".equals(state);
        boolean canView = member || g.isPublicGroup();

        model.addAttribute("group", g);
        model.addAttribute("state", state);
        model.addAttribute("isOwner", owner);
        model.addAttribute("isMember", member);
        model.addAttribute("canView", canView);
        model.addAttribute("tab", tab);
        model.addAttribute("active", "groups");

        List<GroupMembership> members = memberships.findByGroupAndStatusOrderByIdAsc(g, MemberStatus.ACTIVE);
        model.addAttribute("members", members);
        model.addAttribute("memberCount", members.size());

        if (canView) {
            model.addAttribute("posts", posts.findByGroupOrderByCreatedAtDesc(g));
            model.addAttribute("sharedNotes", shared.findByGroupOrderByIdDesc(g));
            model.addAttribute("sessions", sessions.findByGroupOrderByStartsAtAsc(g));
        }
        if (owner) {
            model.addAttribute("pending", memberships.findByGroupAndStatusOrderByIdAsc(g, MemberStatus.PENDING));
        }
        if (member) {
            Map<Long, Note> options = new LinkedHashMap<>();
            for (Note n : noteService.uploadsOf(me)) options.put(n.getId(), n);
            for (Note n : noteService.savedBy(me)) options.putIfAbsent(n.getId(), n);
            model.addAttribute("shareable", options.values());
        }
        return "groups/detail";
    }

    @PostMapping("/groups/{id}/join")
    public String join(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        try {
            ra.addFlashAttribute("flashOk", groupService.join(id, current(principal)));
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("flashErr", e.getMessage());
        }
        return "redirect:/groups/" + id;
    }

    @PostMapping("/groups/{id}/leave")
    public String leave(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "You left the group", "/groups", () -> groupService.leave(id, me));
    }

    @PostMapping("/groups/{id}/members/{mid}/approve")
    public String approve(@PathVariable("id") Long id, @PathVariable("mid") Long mid,
                          Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Member approved", "/groups/" + id + "?tab=members", () -> groupService.approve(id, mid, me));
    }

    @PostMapping("/groups/{id}/members/{mid}/remove")
    public String remove(@PathVariable("id") Long id, @PathVariable("mid") Long mid,
                         Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Removed from the group", "/groups/" + id + "?tab=members",
                () -> groupService.removeMember(id, mid, me));
    }

    @PostMapping("/groups/{id}/posts")
    public String post(@PathVariable("id") Long id, @RequestParam("text") String text,
                       Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Posted", "/groups/" + id + "?tab=discussion", () -> groupService.post(id, me, text));
    }

    @PostMapping("/groups/{id}/share")
    public String share(@PathVariable("id") Long id, @RequestParam(name = "noteId", required = false) Long noteId,
                        Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Note shared with the group", "/groups/" + id + "?tab=notes",
                () -> groupService.shareNote(id, me, noteId));
    }

    @PostMapping("/groups/{id}/sessions")
    public String createSession(@PathVariable("id") Long id,
                                @RequestParam("title") String title,
                                @RequestParam(name = "startsAt", required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,
                                @RequestParam("location") String location,
                                Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Session scheduled", "/groups/" + id + "?tab=sessions",
                () -> groupService.createSession(id, me, title, startsAt, location));
    }

    @PostMapping("/groups/{id}/sessions/{sid}/attend")
    public String attend(@PathVariable("id") Long id, @PathVariable("sid") Long sid,
                         Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Attendance updated", "/groups/" + id + "?tab=sessions",
                () -> groupService.toggleAttend(id, sid, me));
    }
}
