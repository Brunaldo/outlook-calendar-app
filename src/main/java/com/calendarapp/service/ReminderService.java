package com.calendarapp.service;

import com.calendarapp.model.CalendarEvent;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.ConcurrentHashMap;

public class ReminderService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a");
    private static final boolean IS_MAC = System.getProperty("os.name", "").toLowerCase().contains("mac");

    private final CalendarService calendarService;
    private final int reminderMinutesBefore;
    private final ScheduledExecutorService scheduler;
    private final Set<String> firedReminders = ConcurrentHashMap.newKeySet();

    public ReminderService(CalendarService calendarService, int reminderMinutesBefore) {
        this.calendarService = calendarService;
        this.reminderMinutesBefore = reminderMinutesBefore;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reminder-check");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        scheduler.scheduleAtFixedRate(this::checkReminders, 10, 60, TimeUnit.SECONDS);
    }

    private void checkReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<CalendarEvent> upcoming = calendarService.getUpcomingEvents(reminderMinutesBefore + 1);

        for (CalendarEvent event : upcoming) {
            String key = event.getSubject() + "|" + event.getStart().toString();
            if (firedReminders.contains(key)) continue;

            long minutesUntil = java.time.Duration.between(now, event.getStart()).toMinutes();
            if (minutesUntil >= 0 && minutesUntil <= reminderMinutesBefore) {
                getFiredReminders().add(key);
                showReminder(event, minutesUntil);
            }
        }

        // Clean up old fired reminders to prevent memory leak
        if (firedReminders.size() > 200) {
            firedReminders.clear();
        }
    }

    private Set<String> getFiredReminders() {
        return firedReminders;
    }

    private void showReminder(CalendarEvent event, long minutesUntil) {
        String title = "Upcoming: " + event.getSubject();
        String body = minutesUntil == 0
            ? "Starting now!"
            : "Starts in " + minutesUntil + " min  •  " + event.getStart().format(TIME_FMT);
        if (!event.getLocation().isEmpty()) body += "\n" + event.getLocation();

        final String finalBody = body;
        if (IS_MAC) {
            sendMacNotification(title, finalBody);
        } else {
            SwingUtilities.invokeLater(() -> showPopupReminder(event, minutesUntil));
        }
    }

    /** Uses macOS native notifications via osascript. */
    private void sendMacNotification(String title, String body) {
        try {
            // Escape single quotes for AppleScript
            String safeTitle = title.replace("\\", "\\\\").replace("\"", "\\\"");
            String safeBody  = body.replace("\\", "\\\\").replace("\"", "\\\"");
            String script = String.format(
                "display notification \"%s\" with title \"%s\" sound name \"default\"",
                safeBody, safeTitle);
            ProcessBuilder pb = new ProcessBuilder("osascript", "-e", script);
            pb.start();
        } catch (Exception e) {
            // Fall back to popup if osascript fails
            SwingUtilities.invokeLater(() -> showPopupFallback(title, body));
        }
    }

    private void showPopupReminder(CalendarEvent event, long minutesUntil) {
        String timeMsg = minutesUntil == 0
            ? "is starting NOW"
            : "starts in " + minutesUntil + " minute" + (minutesUntil == 1 ? "" : "s");

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JLabel titleLabel = new JLabel(event.getSubject().isEmpty() ? "(No subject)" : event.getSubject());
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(4));
        panel.add(new JLabel("Time: " + event.getStart().format(TIME_FMT)));
        if (!event.getLocation().isEmpty()) panel.add(new JLabel("Location: " + event.getLocation()));
        panel.add(Box.createVerticalStrut(4));

        JLabel urgencyLabel = new JLabel("Meeting " + timeMsg + "!");
        urgencyLabel.setForeground(new Color(180, 60, 0));
        urgencyLabel.setFont(urgencyLabel.getFont().deriveFont(Font.BOLD, 12f));
        panel.add(urgencyLabel);

        JOptionPane pane = new JOptionPane(panel, JOptionPane.WARNING_MESSAGE,
            JOptionPane.DEFAULT_OPTION, null, new Object[]{"Dismiss"}, "Dismiss");
        JDialog dialog = pane.createDialog("Meeting Reminder");
        dialog.setAlwaysOnTop(true);

        // Auto-dismiss after 30 seconds
        javax.swing.Timer timer = new javax.swing.Timer(30_000, e -> dialog.dispose());
        timer.setRepeats(false);
        timer.start();
        dialog.setVisible(true);
        timer.stop();
    }

    private void showPopupFallback(String title, String body) {
        JOptionPane pane = new JOptionPane(body, JOptionPane.INFORMATION_MESSAGE,
            JOptionPane.DEFAULT_OPTION, null, new Object[]{"Dismiss"}, "Dismiss");
        JDialog dialog = pane.createDialog(title);
        dialog.setAlwaysOnTop(true);
        javax.swing.Timer timer = new javax.swing.Timer(30_000, e -> dialog.dispose());
        timer.setRepeats(false);
        timer.start();
        dialog.setVisible(true);
        timer.stop();
    }

    /** Fire a test notification immediately — useful for verifying setup. */
    public void sendTestNotification() {
        String title = "Reminder Test";
        String body  = "Meeting reminders are working!";
        if (IS_MAC) {
            sendMacNotification(title, body);
        } else {
            SwingUtilities.invokeLater(() -> showPopupFallback(title, body));
        }
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
