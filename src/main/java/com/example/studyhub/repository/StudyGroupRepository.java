package com.example.studyhub.repository;

import com.example.studyhub.model.StudyGroup;
import com.example.studyhub.model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyGroupRepository extends JpaRepository<StudyGroup, Long> {
    List<StudyGroup> findByNameContainingIgnoreCaseOrderByCreatedAtDesc(String name);
    long countBySubject(Subject subject);
}
