package com.example.studyhub.controller;

import com.example.studyhub.dto.NoteForm;
import com.example.studyhub.model.Note;
import com.example.studyhub.model.User;
import com.example.studyhub.repository.SubjectRepository;
import com.example.studyhub.service.NoteService;
import com.example.studyhub.service.StorageService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.security.Principal;

@Controller
public class NoteController extends BaseController {

    private final NoteService noteService;
    private final SubjectRepository subjects;
    private final StorageService storage;

    public NoteController(NoteService noteService, SubjectRepository subjects, StorageService storage) {
        this.noteService = noteService;
        this.subjects = subjects;
        this.storage = storage;
    }

    @GetMapping("/notes")
    public String list(@RequestParam(name = "q", defaultValue = "") String q,
                       @RequestParam(name = "subject", required = false) Long subject,
                       @RequestParam(name = "semester", required = false) Integer semester,
                       @RequestParam(name = "sort", defaultValue = "new") String sort,
                       @RequestParam(name = "page", defaultValue = "0") int page,
                       Model model) {
        Page<Note> result = noteService.search(q, subject, semester, sort, page);
        model.addAttribute("notes", result.getContent());
        model.addAttribute("pageNo", result.getNumber());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalNotes", result.getTotalElements());
        model.addAttribute("subjects", subjects.findAllByOrderByNameAsc());
        model.addAttribute("q", q);
        model.addAttribute("subjectId", subject);
        model.addAttribute("semester", semester);
        model.addAttribute("sort", sort);
        model.addAttribute("active", "notes");
        return "notes/list";
    }

    @GetMapping("/notes/new")
    public String newForm(Model model) {
        model.addAttribute("form", new NoteForm());
        model.addAttribute("subjects", subjects.findAllByOrderByNameAsc());
        model.addAttribute("active", "upload");
        return "notes/upload";
    }

    @PostMapping("/notes")
    public String create(@Valid @ModelAttribute("form") NoteForm form, BindingResult br,
                         @RequestParam("file") MultipartFile file,
                         Principal principal, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Note n = noteService.create(current(principal), form, file);
                ra.addFlashAttribute("flashOk", "Note uploaded. You earned " + NoteService.POINTS_UPLOAD + " points.");
                return "redirect:/notes/" + n.getId();
            } catch (IllegalArgumentException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        model.addAttribute("subjects", subjects.findAllByOrderByNameAsc());
        model.addAttribute("active", "upload");
        return "notes/upload";
    }

    @GetMapping("/notes/{id}")
    public String detail(@PathVariable("id") Long id, Principal principal, Model model) {
        User me = current(principal);
        Note n = noteService.getVisible(id, me);
        boolean owner = n.getUploader().getId().equals(me.getId());
        model.addAttribute("note", n);
        model.addAttribute("comments", noteService.commentsFor(n));
        model.addAttribute("myStars", noteService.myStars(n, me));
        model.addAttribute("bookmarked", noteService.isBookmarked(n, me));
        model.addAttribute("isOwner", owner);
        model.addAttribute("canRemove", owner || me.isAdmin());
        model.addAttribute("active", "notes");
        return "notes/detail";
    }

    /** Download counts toward the uploader's points. */
    @GetMapping("/notes/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id, Principal principal) {
        User me = current(principal);
        Note n = noteService.getVisible(id, me);
        Resource file = storage.load(n.getStoredName());
        noteService.registerDownload(n, me);
        return fileResponse(n, file, ContentDisposition.attachment());
    }

    /** Inline preview (PDF and images). Does not count as a download. */
    @GetMapping("/notes/{id}/view")
    public ResponseEntity<Resource> view(@PathVariable("id") Long id, Principal principal) {
        Note n = noteService.getVisible(id, current(principal));
        return fileResponse(n, storage.load(n.getStoredName()), ContentDisposition.inline());
    }

    private ResponseEntity<Resource> fileResponse(Note n, Resource file, ContentDisposition.Builder disposition) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        disposition.filename(n.getFileName(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(n.getContentType()))
                .body(file);
    }

    @PostMapping("/notes/{id}/rate")
    public String rate(@PathVariable("id") Long id, @RequestParam("stars") int stars,
                       Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Thanks for rating", "/notes/" + id, () -> noteService.rate(me, id, stars));
    }

    @PostMapping("/notes/{id}/comment")
    public String comment(@PathVariable("id") Long id, @RequestParam("text") String text,
                          Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Comment posted", "/notes/" + id, () -> noteService.addComment(me, id, text));
    }

    @PostMapping("/notes/{id}/bookmark")
    public String bookmark(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        boolean saved = noteService.toggleBookmark(current(principal), id);
        ra.addFlashAttribute("flashOk", saved ? "Saved to your list" : "Removed from your saved notes");
        return "redirect:/notes/" + id;
    }

    @PostMapping("/notes/{id}/report")
    public String report(@PathVariable("id") Long id, @RequestParam("reason") String reason,
                         Principal principal, RedirectAttributes ra) {
        User me = current(principal);
        return run(ra, "Report sent to the admins", "/notes/" + id, () -> noteService.report(me, id, reason));
    }

    @PostMapping("/notes/{id}/delete")
    public String delete(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        noteService.remove(current(principal), id);
        ra.addFlashAttribute("flashOk", "Note removed");
        return "redirect:/notes";
    }

    @GetMapping("/my/uploads")
    public String myUploads(Principal principal, Model model) {
        model.addAttribute("notes", noteService.uploadsOf(current(principal)));
        model.addAttribute("heading", "My uploads");
        model.addAttribute("emptyText", "You haven't uploaded anything yet.");
        model.addAttribute("active", "uploads");
        return "notes/mine";
    }

    @GetMapping("/my/saved")
    public String saved(Principal principal, Model model) {
        model.addAttribute("notes", noteService.savedBy(current(principal)));
        model.addAttribute("heading", "Saved notes");
        model.addAttribute("emptyText", "Notes you save will show up here.");
        model.addAttribute("active", "saved");
        return "notes/mine";
    }
}
