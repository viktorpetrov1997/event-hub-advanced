package com.eventhub.review;

import com.eventhub.review.dto.ReviewCreateRequest;
import com.eventhub.review.dto.ReviewResponse;
import com.eventhub.review.dto.ReviewSummaryResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "review-service", url = "${eventhub.review-service.url}")
public interface ReviewClient
{
    @GetMapping("/api/v1/reviews")
    List<ReviewResponse> getReviewsForEvent(@RequestParam("eventId") UUID eventId);

    @GetMapping("/api/v1/reviews/summary")
    ReviewSummaryResponse getSummaryForEvent(@RequestParam("eventId") UUID eventId);

    @PostMapping("/api/v1/reviews")
    ReviewResponse createReview(@RequestBody ReviewCreateRequest request);

    @DeleteMapping("/api/v1/reviews/{id}")
    void deleteReview(@PathVariable("id") UUID id, @RequestParam("userId") UUID userId);
}
