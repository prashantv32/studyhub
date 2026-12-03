package com.example.studyhub.repository;

import com.example.studyhub.model.Bookmark;
import com.example.studyhub.model.Note;
import com.example.studyhub.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {
    Optional<Bookmark> findByNoteAndUser(Note note, User user);
    List<Bookmark> findByUserOrderByIdDesc(User user);
}
