package com.example.studyhub.model;

import jakarta.persistence.*;

@Entity
public class GroupSharedNote {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private StudyGroup group;
    @ManyToOne(optional = false)
    private Note note;
    @ManyToOne(optional = false)
    private User sharedBy;

    public Long getId() { return id; }
    public StudyGroup getGroup() { return group; }
    public void setGroup(StudyGroup group) { this.group = group; }
    public Note getNote() { return note; }
    public void setNote(Note note) { this.note = note; }
    public User getSharedBy() { return sharedBy; }
    public void setSharedBy(User sharedBy) { this.sharedBy = sharedBy; }
}
