package com.example.studyhub.repository;

import com.example.studyhub.model.GroupMembership;
import com.example.studyhub.model.MemberStatus;
import com.example.studyhub.model.StudyGroup;
import com.example.studyhub.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GroupMembershipRepository extends JpaRepository<GroupMembership, Long> {
    Optional<GroupMembership> findByGroupAndUser(StudyGroup group, User user);
    List<GroupMembership> findByGroupAndStatusOrderByIdAsc(StudyGroup group, MemberStatus status);
    List<GroupMembership> findByUserAndStatus(User user, MemberStatus status);
    long countByGroupAndStatus(StudyGroup group, MemberStatus status);
}
