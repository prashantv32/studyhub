package com.example.studyhub.repository;

import com.example.studyhub.model.GroupPost;
import com.example.studyhub.model.StudyGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupPostRepository extends JpaRepository<GroupPost, Long> {
    List<GroupPost> findByGroupOrderByCreatedAtDesc(StudyGroup group);
}
