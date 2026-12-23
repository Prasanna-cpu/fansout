package com.spring.fansout.models;


import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

@Embeddable
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode
public class FollowRelationId {
    @Column(name = "follower_id")
    private String followerId;

    @Column(name = "target_user_id")
    private String targetUserId;
}
