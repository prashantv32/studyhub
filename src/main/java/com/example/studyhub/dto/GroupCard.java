package com.example.studyhub.dto;

import com.example.studyhub.model.StudyGroup;

/** A group plus the numbers and membership state the list page needs. */
public class GroupCard {
    private final StudyGroup group;
    private final long members;
    private final String state; // OWNER, MEMBER, PENDING, NONE

    public GroupCard(StudyGroup group, long members, String state) {
        this.group = group;
        this.members = members;
        this.state = state;
    }

    public StudyGroup getGroup() { return group; }
    public long getMembers() { return members; }
    public String getState() { return state; }
}
