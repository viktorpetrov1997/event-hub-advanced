package com.eventhub.event;

import com.eventhub.event.dto.EventFormRequest;

public class EventMapper
{
    public static EventFormRequest toFormRequest(Event event)
    {
        return EventFormRequest.builder()
                .title(event.getTitle())
                .description(event.getDescription())
                .startTime(event.getStartTime())
                .endTime(event.getEndTime())
                .price(event.getPrice())
                .capacity(event.getCapacity())
                .published(event.isPublished())
                .venueId(event.getVenue().getId())
                .build();
    }
}
