package com.example.studyhub.config;

import com.example.studyhub.model.User;
import com.example.studyhub.repository.UserRepository;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

/** Makes the logged-in user available to every template as ${me}. */
@ControllerAdvice
public class GlobalModelAdvice {

    private final UserRepository users;

    public GlobalModelAdvice(UserRepository users) {
        this.users = users;
    }

    @ModelAttribute("me")
    public User me(Principal principal) {
        if (principal == null) return null;
        return users.findByEmail(principal.getName()).orElse(null);
    }
}
