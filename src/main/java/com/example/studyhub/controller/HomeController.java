package com.example.studyhub.controller;

import com.example.studyhub.model.GroupMembership;
import com.example.studyhub.model.MemberStatus;
import com.example.studyhub.model.Note;
import com.example.studyhub.model.User;
import com.example.studyhub.repository.GroupMembershipRepository;
import com.example.studyhub.service.NoteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.util.List;

@Controller
public class HomeController extends BaseController {

    private final NoteService noteService;
    private final GroupMembershipRepository memberships;

    public HomeController(NoteService noteService, GroupMembershipRepository memberships) {
        this.noteService = noteService;
        this.memberships = memberships;
    }

    @GetMapping("/")
    public String home(Principal principal, Model model) {
        User me = current(principal);
        List<Note> mine = noteService.uploadsOf(me);
        List<GroupMembership> myGroups = memberships.findByUserAndStatus(me, MemberStatus.ACTIVE);
        model.addAttribute("uploadCount", mine.size());
        model.addAttribute("downloadCount", mine.stream().mapToInt(Note::getDownloads).sum());
        model.addAttribute("groupCount", myGroups.size());
        model.addAttribute("myGroups", myGroups);
        model.addAttribute("trending", noteService.trending());
        model.addAttribute("active", "home");
        return "home";
    }
}
