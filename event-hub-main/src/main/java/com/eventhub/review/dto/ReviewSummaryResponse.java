package com.eventhub.review.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ReviewSummaryResponse
{
    private double averageRating;
    private long reviewCount;
}
