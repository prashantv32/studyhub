package com.example.studyhub.repository;

import com.example.studyhub.model.Note;
import com.example.studyhub.model.NoteComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteCommentRepository extends JpaRepository<NoteComment, Long> {
    List<NoteComment> findByNoteOrderByCreatedAtDesc(Note note);
}
