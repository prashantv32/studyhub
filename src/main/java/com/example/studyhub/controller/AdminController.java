package com.example.studyhub.controller;

import com.example.studyhub.model.*;
import com.example.studyhub.repository.*;
import com.example.studyhub.service.NoteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController extends BaseController {

    private final ReportRepository reports;
    private final SubjectRepository subjects;
    private final NoteRepository notes;
    private final StudyGroupRepository groups;
    private final NoteService noteService;

    public AdminController(ReportRepository reports, SubjectRepository subjects, NoteRepository notes,
                           StudyGroupRepository groups, NoteService noteService) {
        this.reports = reports;
        this.subjects = subjects;
        this.notes = notes;
        this.groups = groups;
        this.noteService = noteService;
    }

    @GetMapping("/reports")
    public String reportList(Model model) {
        model.addAttribute("reports", reports.findByStatusOrderByCreatedAtDesc(ReportStatus.OPEN));
        model.addAttribute("active", "reports");
        return "admin/reports";
    }

    @PostMapping("/reports/{id}/dismiss")
    public String dismiss(@PathVariable("id") Long id, RedirectAttributes ra) {
        Report r = reports.findById(id).orElseThrow(() -> new IllegalArgumentException("Report not found"));
        r.setStatus(ReportStatus.DISMISSED);
        reports.save(r);
        ra.addFlashAttribute("flashOk", "Report dismissed");
        return "redirect:/admin/reports";
    }

    @PostMapping("/reports/{id}/remove-note")
    public String removeNote(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        Report r = reports.findById(id).orElseThrow(() -> new IllegalArgumentException("Report not found"));
        noteService.remove(me, r.getNote().getId());
        ra.addFlashAttribute("flashOk", "Note removed and reports closed");
        return "redirect:/admin/reports";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userRepo.findAllByOrderByCreatedAtDesc());
        model.addAttribute("active", "users");
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        User u = userRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (u.getId().equals(me.getId())) {
            ra.addFlashAttribute("flashErr", "You can't disable your own account");
        } else {
            u.setEnabled(!u.isEnabled());
            userRepo.save(u);
            ra.addFlashAttribute("flashOk", u.getFullName() + (u.isEnabled() ? " is enabled" : " is disabled"));
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/subjects")
    public String subjectList(Model model) {
        Map<Subject, Long> counts = new LinkedHashMap<>();
        for (Subject s : subjects.findAllByOrderByNameAsc()) {
            counts.put(s, notes.countBySubject(s) + groups.countBySubject(s));
        }
        model.addAttribute("counts", counts);
        model.addAttribute("active", "subjects");
        return "admin/subjects";
    }

    @PostMapping("/subjects")
    public String addSubject(@RequestParam("name") String name, RedirectAttributes ra) {
        String n = name == null ? "" : name.trim();
        if (n.length() < 2 || n.length() > 40) {
            ra.addFlashAttribute("flashErr", "Subject name must be 2 to 40 characters");
        } else if (subjects.existsByNameIgnoreCase(n)) {
            ra.addFlashAttribute("flashErr", "That subject already exists");
        } else {
            subjects.save(new Subject(n));
            ra.addFlashAttribute("flashOk", "Subject added");
        }
        return "redirect:/admin/subjects";
    }

    @PostMapping("/subjects/{id}/delete")
    public String deleteSubject(@PathVariable("id") Long id, RedirectAttributes ra) {
        Subject s = subjects.findById(id).orElseThrow(() -> new IllegalArgumentException("Subject not found"));
        if (notes.countBySubject(s) + groups.countBySubject(s) > 0) {
            ra.addFlashAttribute("flashErr", "This subject is in use, so it can't be deleted");
        } else {
            subjects.delete(s);
            ra.addFlashAttribute("flashOk", "Subject deleted");
        }
        return "redirect:/admin/subjects";
    }
}
