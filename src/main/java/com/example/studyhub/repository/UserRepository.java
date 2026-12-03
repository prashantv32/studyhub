package com.example.studyhub.repository;

import com.example.studyhub.model.Role;
import com.example.studyhub.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findTop20ByRoleAndEnabledTrueOrderByPointsDesc(Role role);
    List<User> findAllByOrderByCreatedAtDesc();
}
