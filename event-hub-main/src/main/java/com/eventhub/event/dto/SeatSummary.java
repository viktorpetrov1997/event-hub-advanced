package com.eventhub.event.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;
import java.util.UUID;

@Getter
@Builder
public class SeatSummary
{
    private Map<UUID, Integer> bookedSeatsByEvent;
    private Map<UUID, Integer> availableSeatsByEvent;
    private Map<UUID, Integer> percentBookedByEvent;
}
