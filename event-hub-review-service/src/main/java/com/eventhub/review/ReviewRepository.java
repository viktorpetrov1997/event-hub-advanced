package com.eventhub.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID>
{
    List<Review> findAllByEventIdOrderByCreatedAtDesc(UUID eventId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.eventId = :eventId")
    Double findAverageRatingByEventId(@Param("eventId") UUID eventId);

    long countByEventId(UUID eventId);

    boolean existsByEventIdAndUserId(UUID eventId, UUID userId);
}
