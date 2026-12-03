package com.example.studyhub.repository;

import com.example.studyhub.model.Note;
import com.example.studyhub.model.NoteRating;
import com.example.studyhub.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NoteRatingRepository extends JpaRepository<NoteRating, Long> {
    Optional<NoteRating> findByNoteAndUser(Note note, User user);
}
