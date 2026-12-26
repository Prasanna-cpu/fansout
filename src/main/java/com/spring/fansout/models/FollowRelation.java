package com.spring.fansout.models;


import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Entity
@Table(name = "follow_relations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FollowRelation extends BaseEntity implements Serializable {

    @EmbeddedId
    private FollowRelationId id;

    @JoinColumn(name = "follower_id", nullable = false)
    @MapsId("followerId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User follower;

    @JoinColumn(name = "target_user_id", nullable = false)
    @MapsId("targetUserId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User targetUser;

    public FollowRelation(User follower, User targetUser) {
        this.id = new FollowRelationId(follower.getId(), targetUser.getId());
        this.follower = follower;
        this.targetUser = targetUser;
    }

}
