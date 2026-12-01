package com.eventhub.review.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class ReviewCreateRequest
{
    private UUID eventId;
    private UUID userId;
    private String username;
    private Integer rating;
    private String comment;
}
