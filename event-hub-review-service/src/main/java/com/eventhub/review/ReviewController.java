package com.eventhub.review;

import com.eventhub.review.dto.ReviewCreateRequest;
import com.eventhub.review.dto.ReviewResponse;
import com.eventhub.review.dto.ReviewSummaryResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController
{
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService)
    {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<List<ReviewResponse>> getReviewsForEvent(@RequestParam UUID eventId)
    {
        return ResponseEntity.ok(reviewService.getReviewsForEvent(eventId));
    }

    @GetMapping("/summary")
    public ResponseEntity<ReviewSummaryResponse> getSummaryForEvent(@RequestParam UUID eventId)
    {
        return ResponseEntity.ok(reviewService.getSummaryForEvent(eventId));
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> createReview(@Valid @RequestBody ReviewCreateRequest request)
    {
        ReviewResponse review = reviewService.createReview(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(review);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReview(@PathVariable UUID id, @RequestParam UUID userId)
    {
        reviewService.deleteReview(id, userId);

        return ResponseEntity.noContent().build();
    }
}
