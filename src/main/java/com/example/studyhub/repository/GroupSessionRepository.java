package com.example.studyhub.repository;

import com.example.studyhub.model.GroupSession;
import com.example.studyhub.model.StudyGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupSessionRepository extends JpaRepository<GroupSession, Long> {
    List<GroupSession> findByGroupOrderByStartsAtAsc(StudyGroup group);
}
