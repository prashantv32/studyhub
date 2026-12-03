package com.example.studyhub.repository;

import com.example.studyhub.model.Note;
import com.example.studyhub.model.Subject;
import com.example.studyhub.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long>, JpaSpecificationExecutor<Note> {
    List<Note> findByRemovedFalse();
    List<Note> findByUploaderAndRemovedFalseOrderByCreatedAtDesc(User uploader);
    long countBySubject(Subject subject);
}
