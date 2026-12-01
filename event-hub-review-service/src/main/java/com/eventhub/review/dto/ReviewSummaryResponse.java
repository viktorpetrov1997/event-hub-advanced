package com.eventhub.review.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReviewSummaryResponse
{
    private double averageRating;
    private long reviewCount;
}
