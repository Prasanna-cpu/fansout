package com.spring.fansout.models;


import com.spring.fansout.enums.PostCreationStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "post_creation_request", uniqueConstraints = @UniqueConstraint(name = "uk_post_creation_user_key",
        columnNames = {"user_id", "idempotency_key"}))
public class PostCreationRequest extends BaseEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private PostCreationStatus status;

    @Column(name = "post_id")
    private String postId;

    @Column(name = "post_created_at", nullable = false, updatable = false)
    private Instant postCreatedAt;

    @Column(name = "post_updated_at", nullable = false)
    private Instant postUpdatedAt;

    public PostCreationRequest(String userId, String idempotencyKey, String requestHash) {
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.status = PostCreationStatus.IN_PROGRESS;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (postCreatedAt == null) {
            postCreatedAt = now;
        }
        postUpdatedAt = now;
    }

    public void markSucceeded(String postId) {
        this.postId = postId;
        this.status = PostCreationStatus.SUCCEEDED;
        this.postUpdatedAt = Instant.now();
    }


}
