package com.calendarapp.service;

import com.calendarapp.ical.ICalParser;
import com.calendarapp.model.CalendarEvent;

import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class CalendarService {

    private final String icsUrl;
    private final ICalParser parser = new ICalParser();
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ScheduledExecutorService scheduler;
    private final List<CalendarEvent> cachedEvents = new CopyOnWriteArrayList<>();
    private Consumer<List<CalendarEvent>> onEventsRefreshed;
    private ScheduledFuture<?> refreshTask;

    public CalendarService(String icsUrl) {
        this.icsUrl = icsUrl;
        this.scheduler = Executors.newScheduledThreadPool(1, r -> {
            Thread t = new Thread(r, "calendar-refresh");
            t.setDaemon(true);
            return t;
        });
    }

    public void setOnEventsRefreshed(Consumer<List<CalendarEvent>> callback) {
        this.onEventsRefreshed = callback;
    }

    /** Fetch calendar once, then auto-refresh every 5 minutes. */
    public CompletableFuture<List<CalendarEvent>> loadAndStartRefresh() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<CalendarEvent> events = fetchEvents();
                cachedEvents.clear();
                cachedEvents.addAll(events);
                if (onEventsRefreshed != null)
                    onEventsRefreshed.accept(Collections.unmodifiableList(cachedEvents));
                return events;
            } catch (Exception e) {
                throw new RuntimeException("Failed to load calendar: " + e.getMessage(), e);
            }
        }).whenComplete((events, err) -> {
            if (refreshTask == null || refreshTask.isDone()) {
                refreshTask = scheduler.scheduleAtFixedRate(
                    this::backgroundRefresh, 1, 1, TimeUnit.MINUTES);
            }
        });
    }

    private void backgroundRefresh() {
        try {
            List<CalendarEvent> events = fetchEvents();
            cachedEvents.clear();
            cachedEvents.addAll(events);
            if (onEventsRefreshed != null)
                onEventsRefreshed.accept(Collections.unmodifiableList(cachedEvents));
        } catch (Exception e) {
            System.err.println("Calendar refresh error: " + e.getMessage());
        }
    }

    private List<CalendarEvent> fetchEvents() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(icsUrl))
            .header("Accept", "text/calendar")
            .GET()
            .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("HTTP " + response.statusCode() + " fetching calendar URL");
        }
        return parser.parse(response.body());
    }

    public List<CalendarEvent> getEventsForDate(LocalDate date) {
        return cachedEvents.stream()
            .filter(e -> {
                LocalDate eDate = e.getStart().toLocalDate();
                LocalDate eEnd  = e.getEnd().toLocalDate();
                if (e.isAllDay()) return !eDate.isAfter(date) && !eEnd.isBefore(date);
                return eDate.equals(date);
            })
            .sorted(Comparator.comparing(CalendarEvent::getStart))
            .collect(Collectors.toList());
    }

    public Set<LocalDate> getDatesWithEvents() {
        Set<LocalDate> dates = new HashSet<>();
        for (CalendarEvent e : cachedEvents) dates.add(e.getStart().toLocalDate());
        return dates;
    }

    public List<CalendarEvent> getUpcomingEvents(int withinMinutes) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.plusMinutes(withinMinutes);
        return cachedEvents.stream()
            .filter(e -> !e.getStart().isBefore(now) && !e.getStart().isAfter(cutoff))
            .sorted(Comparator.comparing(CalendarEvent::getStart))
            .collect(Collectors.toList());
    }

    public List<CalendarEvent> getCachedEvents() {
        return Collections.unmodifiableList(cachedEvents);
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
