package com.example.studyhub.repository;

import com.example.studyhub.model.Note;
import com.example.studyhub.model.Report;
import com.example.studyhub.model.ReportStatus;
import com.example.studyhub.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByStatusOrderByCreatedAtDesc(ReportStatus status);
    List<Report> findByNote(Note note);
    boolean existsByNoteAndReporterAndStatus(Note note, User reporter, ReportStatus status);
    long countByStatus(ReportStatus status);
}
