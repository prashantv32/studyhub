package com.example.studyhub.controller;

import com.example.studyhub.model.User;
import com.example.studyhub.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Shared helpers for controllers. */
public abstract class BaseController {

    @Autowired
    protected UserRepository userRepo;

    protected User current(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in");
        }
        return userRepo.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in"));
    }

    /**
     * Runs an action, then redirects. A friendly rule violation (IllegalArgumentException)
     * becomes a red message; access violations still surface as 403/404 pages.
     */
    protected String run(RedirectAttributes ra, String okMessage, String backTo, Runnable action) {
        try {
            action.run();
            if (okMessage != null) {
                ra.addFlashAttribute("flashOk", okMessage);
            }
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("flashErr", e.getMessage());
        }
        return "redirect:" + backTo;
    }
}
