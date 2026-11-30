package com.eventhub.event.dto;

import com.eventhub.event.Event;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Builder
public class DashboardStats
{
    private List<Event> events;
    private Map<UUID, Integer> bookedSeatsByEvent;
    private Map<UUID, Boolean> hasActiveBookingsByEvent;
    private int totalEvents;
    private long publishedEvents;
    private int soldSeats;
    private BigDecimal revenue;
}
