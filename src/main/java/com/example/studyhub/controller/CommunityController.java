package com.example.studyhub.controller;

import com.example.studyhub.model.MemberStatus;
import com.example.studyhub.model.Note;
import com.example.studyhub.model.Role;
import com.example.studyhub.model.User;
import com.example.studyhub.repository.GroupMembershipRepository;
import com.example.studyhub.service.NoteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Collections;
import java.util.List;

/** Leaderboard and profile pages. */
@Controller
public class CommunityController extends BaseController {

    private final NoteService noteService;
    private final GroupMembershipRepository memberships;

    public CommunityController(NoteService noteService, GroupMembershipRepository memberships) {
        this.noteService = noteService;
        this.memberships = memberships;
    }

    @GetMapping("/leaderboard")
    public String leaderboard(Model model) {
        List<User> top = userRepo.findTop20ByRoleAndEnabledTrueOrderByPointsDesc(Role.STUDENT);
        int podiumSize = Math.min(3, top.size());
        model.addAttribute("podium", top.subList(0, podiumSize));
        model.addAttribute("rest", top.size() > 3 ? top.subList(3, top.size()) : Collections.emptyList());
        model.addAttribute("active", "leaderboard");
        return "leaderboard";
    }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        User me = current(principal);
        List<Note> mine = noteService.uploadsOf(me);
        int p = me.getPoints();
        int[] thresholds = {20, 60, 150};
        String[] names = {"Contributor", "Scholar", "Top Mentor"};
        String next = null;
        int need = 0;
        for (int i = 0; i < thresholds.length; i++) {
            if (p < thresholds[i]) {
                next = names[i];
                need = thresholds[i] - p;
                break;
            }
        }
        model.addAttribute("uploadCount", mine.size());
        model.addAttribute("downloadCount", mine.stream().mapToInt(Note::getDownloads).sum());
        model.addAttribute("groupCount", memberships.findByUserAndStatus(me, MemberStatus.ACTIVE).size());
        model.addAttribute("nextBadge", next);
        model.addAttribute("pointsToNext", need);
        model.addAttribute("active", "profile");
        return "profile";
    }

    @PostMapping("/profile")
    public String updateName(@RequestParam("fullName") String fullName, Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        String name = fullName == null ? "" : fullName.trim();
        if (name.length() < 2 || name.length() > 60) {
            ra.addFlashAttribute("flashErr", "Name must be 2 to 60 characters");
        } else {
            me.setFullName(name);
            userRepo.save(me);
            ra.addFlashAttribute("flashOk", "Profile updated");
        }
        return "redirect:/profile";
    }
}
