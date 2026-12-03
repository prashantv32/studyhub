package com.example.studyhub.service;

import com.example.studyhub.dto.RegisterForm;
import com.example.studyhub.model.Role;
import com.example.studyhub.model.User;
import com.example.studyhub.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public User register(RegisterForm form) {
        String email = form.getEmail().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new IllegalArgumentException("An account with this email already exists");
        }
        if (!form.getPassword().equals(form.getConfirm())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        User u = new User();
        u.setFullName(form.getFullName().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(form.getPassword()));
        u.setRole(Role.STUDENT);
        return users.save(u);
    }
}
