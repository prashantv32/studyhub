package com.example.studyhub.model;

import jakarta.persistence.*;

@Entity
public class Subject {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String name;

    public Subject() {}
    public Subject(String name) { this.name = name; }

    /** Index 0-5 used by the CSS to pick a colour for this subject. */
    public int getColorIndex() { return id == null ? 0 : (int) (id % 6); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
