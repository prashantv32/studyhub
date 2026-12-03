package com.example.studyhub.repository;

import com.example.studyhub.model.GroupSharedNote;
import com.example.studyhub.model.Note;
import com.example.studyhub.model.StudyGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupSharedNoteRepository extends JpaRepository<GroupSharedNote, Long> {
    List<GroupSharedNote> findByGroupOrderByIdDesc(StudyGroup group);
    boolean existsByGroupAndNote(StudyGroup group, Note note);
}
