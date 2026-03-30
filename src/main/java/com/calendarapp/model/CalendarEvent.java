package com.calendarapp.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class CalendarEvent {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d");

    private final String subject;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final String location;
    private final String bodyPreview;
    private final boolean allDay;
    private final boolean online;
    private final String onlineMeetingUrl;

    public CalendarEvent(String subject, LocalDateTime start, LocalDateTime end,
                         String location, String bodyPreview,
                         boolean allDay, boolean online, String onlineMeetingUrl) {
        this.subject = subject;
        this.start = start;
        this.end = end;
        this.location = location;
        this.bodyPreview = bodyPreview;
        this.allDay = allDay;
        this.online = online;
        this.onlineMeetingUrl = onlineMeetingUrl;
    }

    public String getTimeDisplay() {
        if (allDay) return "All Day";
        return start.format(TIME_FMT) + " – " + end.format(TIME_FMT);
    }

    public String getSubject() { return subject; }
    public LocalDateTime getStart() { return start; }
    public LocalDateTime getEnd() { return end; }
    public String getLocation() { return location; }
    public String getBodyPreview() { return bodyPreview; }
    public boolean isAllDay() { return allDay; }
    public boolean isOnline() { return online; }
    public String getOnlineMeetingUrl() { return onlineMeetingUrl; }

    @Override
    public String toString() {
        return subject + " (" + getTimeDisplay() + ")";
    }
}
