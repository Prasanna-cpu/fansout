package com.spring.fansout.repository;

import com.spring.fansout.models.PostCreationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PostCreationRequestRepository extends JpaRepository<PostCreationRequest, String> {
    Optional<PostCreationRequest> findByUserIdAndIdempotencyKey(String authorId, String idempotencyKey);
    String id(String id);
}
