package com.spring.fansout.repository;

import com.spring.fansout.models.FollowRelation;
import com.spring.fansout.models.FollowRelationId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FollowRelationRepository extends JpaRepository<FollowRelation, FollowRelationId> {

    @Query("SELECT fr FROM FollowRelation fr WHERE fr.follower.id = :followerId")
    List<FollowRelation> findByFollower_Id(String followerId);

    @Query("SELECT fr FROM FollowRelation fr WHERE fr.targetUser.id = :targetUserId")
    List<FollowRelation> findByTargetUser_Id(String targetUserId);

    @Query("SELECT COUNT(fr) FROM FollowRelation fr WHERE fr.follower.id = :followerId")
    Long countByFollower_Id(String followerId);
}
