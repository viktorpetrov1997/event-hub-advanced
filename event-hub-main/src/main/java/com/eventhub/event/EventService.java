package com.eventhub.event;

import com.eventhub.booking.BookingService;
import com.eventhub.event.dto.DashboardStats;
import com.eventhub.event.dto.EventFormRequest;
import com.eventhub.event.dto.SeatSummary;
import com.eventhub.event.exception.*;
import com.eventhub.user.User;
import com.eventhub.user.UserRepository;
import com.eventhub.user.UserRole;
import com.eventhub.user.exception.UserNotFoundException;
import com.eventhub.venue.Venue;
import com.eventhub.venue.VenueRepository;
import com.eventhub.venue.exception.VenueNotFoundException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

@Slf4j
@Service
public class EventService
{
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final UserRepository userRepository;
    private final BookingService bookingService;

    public EventService(EventRepository eventRepository, VenueRepository venueRepository, UserRepository userRepository, BookingService bookingService)
    {
        this.eventRepository = eventRepository;
        this.venueRepository = venueRepository;
        this.userRepository = userRepository;
        this.bookingService = bookingService;
    }

    public List<Event> getVisibleEventsForUser(UUID currentUserId, String currentUserRole, String search, UUID venueId)
    {
        LocalDateTime now = LocalDateTime.now();

        List<Event> events = "ADMIN".equals(currentUserRole)
                ? eventRepository.findAllByEndTimeAfterOrderByStartTimeAsc(now)
                : eventRepository.findAllByPublishedTrueAndEndTimeAfterOrderByStartTimeAsc(now);

        if("ORGANIZER".equals(currentUserRole) && currentUserId != null)
        {
            List<Event> organizerEvents = eventRepository.findAllByOrganizerIdAndEndTimeAfter(currentUserId, now);
            events = Stream.concat(events.stream(), organizerEvents.stream())
                    .distinct()
                    .sorted(Comparator.comparing(Event::getStartTime))
                    .toList();
        }

        if(search != null && !search.isBlank())
        {
            String keyword = search.toLowerCase();
            events = events.stream()
                    .filter(event ->
                            event.getTitle().toLowerCase().contains(keyword)
                                    || event.getDescription().toLowerCase().contains(keyword))
                    .toList();
        }

        if(venueId != null)
        {
            events = events.stream()
                    .filter(event -> event.getVenue() != null && event.getVenue().getId().equals(venueId))
                    .toList();
        }

        return events;
    }

    public SeatSummary getSeatSummary(List<Event> events)
    {
        Map<UUID, Integer> bookedSeatsByEvent = new HashMap<>();
        Map<UUID, Integer> availableSeatsByEvent = new HashMap<>();
        Map<UUID, Integer> percentBookedByEvent = new HashMap<>();

        for(Event event : events)
        {
            int bookedSeats = bookingService.getBookedSeatsForEvent(event.getId());
            int availableSeats = event.getCapacity() - bookedSeats;
            int percentBooked = event.getCapacity() == 0 ? 0 : (int) ((bookedSeats * 100.0) / event.getCapacity());

            bookedSeatsByEvent.put(event.getId(), bookedSeats);
            availableSeatsByEvent.put(event.getId(), availableSeats);
            percentBookedByEvent.put(event.getId(), percentBooked);
        }

        return SeatSummary.builder()
                .bookedSeatsByEvent(bookedSeatsByEvent)
                .availableSeatsByEvent(availableSeatsByEvent)
                .percentBookedByEvent(percentBookedByEvent)
                .build();
    }

    public void createEvent(EventFormRequest request, UUID organizerId)
    {
        User organizer = userRepository.findById(organizerId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        Venue venue = venueRepository.findByIdAndActiveTrue(request.getVenueId())
                .orElseThrow(() -> new VenueNotFoundException("Venue not found"));

        validateVenueConstraints(request, venue, null);

        Event event = Event.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .price(request.getPrice())
                .capacity(request.getCapacity())
                .published(request.isPublished())
                .venue(venue)
                .organizer(organizer)
                .build();

        Event savedEvent = eventRepository.save(event);

        log.info("Event '{}' ({}) created by organizer '{}' ({})", savedEvent.getTitle(), savedEvent.getId(), organizer.getUsername(), organizerId);
    }

    public Event getEventById(UUID id)
    {
        return eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException("Event not found"));
    }

    public boolean canView(Event event, UUID userId, UserRole role)
    {
        return event.isPublished()
                || role == UserRole.ADMIN
                || event.getOrganizer().getId().equals(userId)
                || bookingService.hasConfirmedBooking(userId, event.getId());
    }

    public Event getOwnedEvent(UUID id, UUID organizerId, String organizerUsername)
    {
        Event event = getEventById(id);

        if(!event.getOrganizer().getId().equals(organizerId))
        {
            log.warn("Access to event '{}' ({}) denied: user '{}' ({}) is not its organizer",
                    event.getTitle(), id, organizerUsername, organizerId);
            throw new EventAccessDeniedException("You can only manage your own events.");
        }

        return event;
    }

    public void updateEvent(UUID id, EventFormRequest request)
    {
        Event event = getEventById(id);

        if(!event.getStartTime().isAfter(LocalDateTime.now()))
        {
            log.warn("Edit of event '{}' ({}) rejected: the event has already started", event.getTitle(), id);
            throw new EventAlreadyStartedException("This event has already started and can no longer be edited.");
        }

        Venue venue = venueRepository.findByIdAndActiveTrue(request.getVenueId())
                .orElseThrow(() -> new VenueNotFoundException("Venue not found"));

        validateVenueConstraints(request, venue, id);

        int bookedSeats = bookingService.getBookedSeatsForEvent(id);

        if(request.getCapacity() < bookedSeats)
        {
            log.warn("Edit of event '{}' ({}) rejected: capacity {} is below {} booked seats", event.getTitle(), id, request.getCapacity(), bookedSeats);
            throw new EventCapacityBelowBookedSeatsException(
                    "Capacity cannot be lower than the " + bookedSeats + " seats already booked.");
        }

        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setStartTime(request.getStartTime());
        event.setEndTime(request.getEndTime());
        event.setPrice(request.getPrice());
        event.setCapacity(request.getCapacity());
        event.setPublished(request.isPublished());
        event.setVenue(venue);

        eventRepository.save(event);

        log.info("Event '{}' ({}) updated", event.getTitle(), id);
    }

    private void validateVenueConstraints(EventFormRequest request, Venue venue, UUID excludeEventId)
    {
        if(request.getCapacity() > venue.getCapacity())
        {
            log.warn("Event rejected: capacity {} exceeds the capacity {} of venue '{}' ({})", request.getCapacity(), venue.getCapacity(), venue.getName(), venue.getId());
            throw new EventCapacityExceedsVenueException(
                    "Capacity cannot exceed the venue capacity (" + venue.getCapacity() + " seats).");
        }

        List<Event> overlapping = eventRepository.findOverlappingEventsAtVenue(
                venue.getId(), request.getStartTime(), request.getEndTime(), excludeEventId);

        if(!overlapping.isEmpty())
        {
            Event conflict = overlapping.get(0);

            log.warn("Event rejected: venue '{}' ({}) is already booked by event '{}' ({})", venue.getName(), venue.getId(), conflict.getTitle(), conflict.getId());
            throw new VenueAlreadyBookedException(
                    "This venue is already taken by " + conflict.getTitle() + " from "
                            + conflict.getStartTime().format(DATE_TIME_FORMAT) + " to "
                            + conflict.getEndTime().format(DATE_TIME_FORMAT) + ".");
        }
    }

    public void togglePublished(UUID id)
    {
        Event event = getEventById(id);

        if(!event.getEndTime().isAfter(LocalDateTime.now()))
        {
            log.warn("Visibility change of event '{}' ({}) rejected: the event has already ended", event.getTitle(), id);
            throw new EventAlreadyEndedException("You cannot change the visibility of an event that has already ended.");
        }

        event.setPublished(!event.isPublished());

        eventRepository.save(event);

        log.info("Event '{}' ({}) is now {}", event.getTitle(), id, event.isPublished() ? "published" : "hidden");
    }

    @Transactional
    public void deleteEvent(UUID id)
    {
        Event event = getEventById(id);

        if(bookingService.hasActiveBookings(id))
        {
            log.warn("Deletion of event '{}' ({}) rejected: it has active bookings", event.getTitle(), id);
            throw new EventHasActiveBookingsException("An event with active bookings cannot be deleted.");
        }

        bookingService.deleteAllBookingsForEvent(id);

        eventRepository.delete(event);

        log.info("Event '{}' ({}) deleted", event.getTitle(), id);
    }

    public DashboardStats getDashboardStats(UUID organizerId)
    {
        List<Event> events = getOrganizerEvents(organizerId);

        Map<UUID, Integer> bookedSeatsByEvent = new HashMap<>();
        Map<UUID, Boolean> hasActiveBookingsByEvent = new HashMap<>();

        for(Event event : events)
        {
            bookedSeatsByEvent.put(event.getId(), bookingService.getBookedSeatsForEvent(event.getId()));
            hasActiveBookingsByEvent.put(event.getId(), bookingService.hasActiveBookings(event.getId()));
        }

        long publishedEvents = events.stream()
                .filter(Event::isPublished)
                .count();

        int soldSeats = bookedSeatsByEvent.values().stream()
                .mapToInt(Integer::intValue)
                .sum();

        BigDecimal revenue = bookingService.getRevenueForOrganizer(organizerId);

        return DashboardStats.builder()
                .events(events)
                .bookedSeatsByEvent(bookedSeatsByEvent)
                .hasActiveBookingsByEvent(hasActiveBookingsByEvent)
                .totalEvents(events.size())
                .publishedEvents(publishedEvents)
                .soldSeats(soldSeats)
                .revenue(revenue)
                .build();
    }

    public List<Event> getOrganizerEvents(UUID organizerId)
    {
        return eventRepository.findAllByOrganizerIdOrderByStartTimeAsc(organizerId);
    }

    public boolean hasUpcomingOrOngoingEvents(UUID organizerId)
    {
        return eventRepository.existsByOrganizerIdAndEndTimeAfter(organizerId, LocalDateTime.now());
    }
}
