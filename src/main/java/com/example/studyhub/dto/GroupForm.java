package com.example.studyhub.dto;

import jakarta.validation.constraints.*;

public class GroupForm {
    @NotBlank(message = "Name the group")
    @Size(min = 3, max = 60, message = "Name must be 3 to 60 characters")
    private String name;
    @NotNull(message = "Choose a subject")
    private Long subjectId;
    @Size(max = 500, message = "Description is too long")
    private String description;
    private boolean publicGroup = true;
    @Min(value = 2, message = "A group needs room for at least 2 members")
    @Max(value = 100, message = "Maximum is 100 members")
    private int maxMembers = 20;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isPublicGroup() { return publicGroup; }
    public void setPublicGroup(boolean publicGroup) { this.publicGroup = publicGroup; }
    public int getMaxMembers() { return maxMembers; }
    public void setMaxMembers(int maxMembers) { this.maxMembers = maxMembers; }
}
