package com.calendarapp.ical;

import com.calendarapp.model.CalendarEvent;

import java.time.*;
import java.time.format.*;
import java.util.*;

/**
 * Parses iCalendar (.ics) content into CalendarEvent objects.
 * Handles line folding, multi-value params, UTC and floating datetimes.
 */
public class ICalParser {

    private static final DateTimeFormatter DT_FORMAT    = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private static final DateTimeFormatter DT_FORMAT_Z  = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmssX");
    private static final DateTimeFormatter DATE_FORMAT  = DateTimeFormatter.ofPattern("yyyyMMdd");

    public List<CalendarEvent> parse(String icsContent) {
        List<CalendarEvent> events = new ArrayList<>();
        List<String> lines = unfold(icsContent);

        boolean inEvent = false;
        Map<String, String> props = new LinkedHashMap<>();

        for (String line : lines) {
            if (line.equalsIgnoreCase("BEGIN:VEVENT")) {
                inEvent = true;
                props.clear();
            } else if (line.equalsIgnoreCase("END:VEVENT")) {
                inEvent = false;
                CalendarEvent evt = buildEvent(props);
                if (evt != null) events.add(evt);
            } else if (inEvent) {
                int colon = line.indexOf(':');
                if (colon < 0) continue;
                String keyPart = line.substring(0, colon).toUpperCase();
                String value = line.substring(colon + 1).trim();
                // Strip parameters from key (e.g. DTSTART;TZID=... -> DTSTART)
                String baseKey = keyPart.contains(";") ? keyPart.substring(0, keyPart.indexOf(';')) : keyPart;
                // Keep the full keyPart for DTSTART;VALUE=DATE detection
                props.put(baseKey, value);
                // Also store with params for type detection
                props.put(keyPart, value);
            }
        }

        return events;
    }

    /** Unfold continuation lines (lines starting with space/tab are continuations). */
    private List<String> unfold(String content) {
        String[] rawLines = content.split("\r\n|\n|\r");
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String raw : rawLines) {
            if (raw.isEmpty()) continue;
            if ((raw.charAt(0) == ' ' || raw.charAt(0) == '\t') && current.length() > 0) {
                current.append(raw.substring(1));
            } else {
                if (current.length() > 0) lines.add(current.toString());
                current = new StringBuilder(raw);
            }
        }
        if (current.length() > 0) lines.add(current.toString());
        return lines;
    }

    private CalendarEvent buildEvent(Map<String, String> props) {
        String subject = unescape(props.getOrDefault("SUMMARY", "(No subject)"));
        String location = unescape(props.getOrDefault("LOCATION", ""));
        String description = unescape(props.getOrDefault("DESCRIPTION", ""));
        description = description.replace("\\n", "\n").trim();

        // Detect all-day event (DTSTART;VALUE=DATE has no time component)
        boolean allDay = props.containsKey("DTSTART;VALUE=DATE")
            || (!props.getOrDefault("DTSTART", "").contains("T"));

        LocalDateTime start = parseDateTime(props, "DTSTART", allDay);
        LocalDateTime end   = parseDateTime(props, "DTEND",   allDay);

        if (start == null) return null;
        if (end == null) end = start.plusHours(1);

        // Online meeting detection
        boolean online = props.containsKey("X-MICROSOFT-ONLINEMEETINGCONFLINK")
            || props.containsKey("X-MICROSOFT-SKYPETEAMSMEETINGURL")
            || description.toLowerCase().contains("teams.microsoft.com")
            || description.toLowerCase().contains("zoom.us/j/");

        String meetingUrl = "";
        if (online) {
            meetingUrl = extractUrl(description, "https://teams.microsoft.com");
            if (meetingUrl.isEmpty()) meetingUrl = extractUrl(description, "https://zoom.us");
        }

        // Trim description preview
        String preview = description.replace("\n", " ").trim();
        if (preview.length() > 200) preview = preview.substring(0, 200) + "…";

        return new CalendarEvent(subject, start, end, location, preview, allDay, online, meetingUrl);
    }

    private LocalDateTime parseDateTime(Map<String, String> props, String key, boolean allDay) {
        // Try VALUE=DATE form first
        String dateOnlyVal = props.get(key + ";VALUE=DATE");
        if (dateOnlyVal != null) {
            try {
                LocalDate d = LocalDate.parse(dateOnlyVal.trim(), DATE_FORMAT);
                return d.atStartOfDay();
            } catch (Exception ignored) {}
        }

        String raw = props.get(key);
        if (raw == null || raw.isBlank()) return null;
        raw = raw.trim();

        if (allDay && !raw.contains("T")) {
            try {
                return LocalDate.parse(raw, DATE_FORMAT).atStartOfDay();
            } catch (Exception ignored) {}
        }

        // UTC datetime
        if (raw.endsWith("Z")) {
            try {
                ZonedDateTime zdt = ZonedDateTime.parse(raw, DT_FORMAT_Z);
                return zdt.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
            } catch (Exception ignored) {}
        }

        // Floating / local datetime
        try {
            String clean = raw.replace("Z", "");
            if (clean.length() == 15) return LocalDateTime.parse(clean, DT_FORMAT);
        } catch (Exception ignored) {}

        // Date only fallback
        try {
            return LocalDate.parse(raw.substring(0, 8), DATE_FORMAT).atStartOfDay();
        } catch (Exception ignored) {}

        return null;
    }

    private String unescape(String s) {
        return s.replace("\\,", ",")
                .replace("\\;", ";")
                .replace("\\n", "\n")
                .replace("\\N", "\n")
                .replace("\\\\", "\\");
    }

    private String extractUrl(String text, String prefix) {
        int idx = text.indexOf(prefix);
        if (idx < 0) return "";
        int end = text.indexOf('\n', idx);
        return end < 0 ? text.substring(idx) : text.substring(idx, end).trim();
    }
}
