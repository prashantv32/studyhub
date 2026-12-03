package com.example.studyhub.dto;

import jakarta.validation.constraints.*;

public class NoteForm {
    @NotBlank(message = "Give the note a title")
    @Size(min = 5, max = 100, message = "Title must be 5 to 100 characters")
    private String title;
    @NotBlank(message = "Describe what the note covers")
    @Size(min = 10, max = 1000, message = "Description must be 10 to 1000 characters")
    private String description;
    @NotNull(message = "Choose a subject")
    private Long subjectId;
    @NotNull(message = "Choose a semester")
    @Min(value = 1, message = "Semester must be 1 to 8")
    @Max(value = 8, message = "Semester must be 1 to 8")
    private Integer semester;
    @Size(max = 200, message = "Tags are too long")
    private String tags;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public Integer getSemester() { return semester; }
    public void setSemester(Integer semester) { this.semester = semester; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
}
