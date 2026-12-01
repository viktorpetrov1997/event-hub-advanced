package com.eventhub.review;

import com.eventhub.review.dto.ReviewCreateRequest;
import com.eventhub.review.dto.ReviewResponse;

public class ReviewMapper
{
    public static Review toReviewEntity(ReviewCreateRequest request)
    {
        return Review.builder()
                .eventId(request.getEventId())
                .userId(request.getUserId())
                .username(request.getUsername())
                .rating(request.getRating())
                .comment(request.getComment())
                .build();
    }

    public static ReviewResponse toReviewResponse(Review review)
    {
        return ReviewResponse.builder()
                .id(review.getId())
                .eventId(review.getEventId())
                .userId(review.getUserId())
                .username(review.getUsername())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
