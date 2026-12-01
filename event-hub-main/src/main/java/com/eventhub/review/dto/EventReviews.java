package com.eventhub.review.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class EventReviews
{
    private List<ReviewResponse> reviews;
    private ReviewSummaryResponse summary;
    private boolean available;
    private boolean canReview;
}
