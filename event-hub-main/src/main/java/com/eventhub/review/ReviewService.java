package com.eventhub.review;

import com.eventhub.booking.BookingService;
import com.eventhub.event.Event;
import com.eventhub.event.EventService;
import com.eventhub.review.dto.*;
import com.eventhub.review.exception.ReviewNotAllowedException;
import com.eventhub.review.exception.ReviewServiceException;

import feign.FeignException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ReviewService
{
    private final ReviewClient reviewClient;
    private final EventService eventService;
    private final BookingService bookingService;

    public ReviewService(ReviewClient reviewClient, EventService eventService, BookingService bookingService)
    {
        this.reviewClient = reviewClient;
        this.eventService = eventService;
        this.bookingService = bookingService;
    }

    public EventReviews getEventReviews(Event event, UUID userId)
    {
        try
        {
            List<ReviewResponse> reviews = reviewClient.getReviewsForEvent(event.getId());
            ReviewSummaryResponse summary = reviewClient.getSummaryForEvent(event.getId());

            boolean alreadyReviewed = reviews.stream().anyMatch(review -> review.getUserId().equals(userId));
            boolean canReview = !alreadyReviewed && canReview(event, userId);

            return EventReviews.builder()
                    .reviews(reviews)
                    .summary(summary)
                    .available(true)
                    .canReview(canReview)
                    .build();
        }
        catch(FeignException ex)
        {
            log.warn("Reviews of event '{}' ({}) could not be loaded: review service returned status {}",
                    event.getTitle(), event.getId(), ex.status());

            return EventReviews.builder()
                    .reviews(List.of())
                    .available(false)
                    .build();
        }
    }

    public void createReview(UUID eventId, UUID userId, String username, ReviewFormRequest form)
    {
        Event event = eventService.getEventById(eventId);

        if(!canReview(event, userId))
        {
            log.warn("Review of event '{}' ({}) refused: user '{}' ({}) has no confirmed booking or the event has not ended",
                    event.getTitle(), eventId, username, userId);
            throw new ReviewNotAllowedException("You can only review events you attended, after they have ended.");
        }

        ReviewCreateRequest request = ReviewCreateRequest.builder()
                .eventId(eventId)
                .userId(userId)
                .username(username)
                .rating(form.getRating())
                .comment(form.getComment())
                .build();

        try
        {
            reviewClient.createReview(request);
        }
        catch(FeignException ex)
        {
            log.warn("Review of event '{}' ({}) by user '{}' ({}) failed: review service returned status {}",
                    event.getTitle(), eventId, username, userId, ex.status());
            throw new ReviewServiceException("Your review could not be saved. Please try again later.");
        }

        log.info("Review of event '{}' ({}) created by user '{}' ({}) with rating {}",
                event.getTitle(), eventId, username, userId, form.getRating());
    }

    public void deleteReview(UUID reviewId, UUID userId, String username)
    {
        try
        {
            reviewClient.deleteReview(reviewId, userId);
        }
        catch(FeignException ex)
        {
            log.warn("Deleting review ({}) by user '{}' ({}) failed: review service returned status {}",
                    reviewId, username, userId, ex.status());
            throw new ReviewServiceException("Your review could not be deleted. Please try again later.");
        }

        log.info("Review ({}) deleted by user '{}' ({})", reviewId, username, userId);
    }

    private boolean canReview(Event event, UUID userId)
    {
        return event.getEndTime().isBefore(LocalDateTime.now())
                && bookingService.hasConfirmedBooking(userId, event.getId());
    }
}
