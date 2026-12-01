package com.eventhub.review;

import com.eventhub.review.dto.ReviewCreateRequest;
import com.eventhub.review.dto.ReviewResponse;
import com.eventhub.review.dto.ReviewSummaryResponse;
import com.eventhub.review.exception.ReviewAccessDeniedException;
import com.eventhub.review.exception.ReviewAlreadyExistsException;
import com.eventhub.review.exception.ReviewNotFoundException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ReviewService
{
    private final ReviewRepository reviewRepository;

    public ReviewService(ReviewRepository reviewRepository)
    {
        this.reviewRepository = reviewRepository;
    }

    public List<ReviewResponse> getReviewsForEvent(UUID eventId)
    {
        return reviewRepository.findAllByEventIdOrderByCreatedAtDesc(eventId)
                .stream()
                .map(ReviewMapper::toReviewResponse)
                .toList();
    }

    public ReviewSummaryResponse getSummaryForEvent(UUID eventId)
    {
        Double average = reviewRepository.findAverageRatingByEventId(eventId);

        double roundedAverage = average == null ? 0 : Math.round(average * 10) / 10.0;

        return ReviewSummaryResponse.builder()
                .averageRating(roundedAverage)
                .reviewCount(reviewRepository.countByEventId(eventId))
                .build();
    }

    public ReviewResponse createReview(ReviewCreateRequest request)
    {
        if(reviewRepository.existsByEventIdAndUserId(request.getEventId(), request.getUserId()))
        {
            log.warn("Review of event {} refused: user '{}' ({}) has already reviewed it",
                    request.getEventId(), request.getUsername(), request.getUserId());
            throw new ReviewAlreadyExistsException("You have already reviewed this event.");
        }

        Review review = reviewRepository.save(ReviewMapper.toReviewEntity(request));

        log.info("Review ({}) of event {} created by user '{}' ({}) with rating {}",
                review.getId(), review.getEventId(), review.getUsername(), review.getUserId(), review.getRating());

        return ReviewMapper.toReviewResponse(review);
    }

    public void deleteReview(UUID reviewId, UUID userId)
    {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found"));

        if(!review.getUserId().equals(userId))
        {
            log.warn("Deleting review ({}) denied: user {} is not its author '{}' ({})",
                    reviewId, userId, review.getUsername(), review.getUserId());
            throw new ReviewAccessDeniedException("You can only delete your own reviews.");
        }

        reviewRepository.delete(review);

        log.info("Review ({}) of event {} deleted by its author '{}' ({})",
                reviewId, review.getEventId(), review.getUsername(), userId);
    }
}
