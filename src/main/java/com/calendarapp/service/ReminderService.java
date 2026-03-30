package com.calendarapp.service;

import com.calendarapp.model.CalendarEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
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
            long minutesUntil = java.time.Duration.between(now, event.getStart()).toMinutes();
            if (minutesUntil < 0 || minutesUntil > reminderMinutesBefore) continue;

            // Fire at both the full reminder window AND again at 5 min if reminder > 5
            for (long threshold : new long[]{reminderMinutesBefore, 5}) {
                if (threshold >= reminderMinutesBefore) {
                    // Only fire once at the primary threshold
                    String key = event.getSubject() + "|" + event.getStart() + "|primary";
                    if (!firedReminders.contains(key) && minutesUntil <= reminderMinutesBefore) {
                        firedReminders.add(key);
                        showReminder(event, minutesUntil);
                    }
                } else {
                    String key = event.getSubject() + "|" + event.getStart() + "|" + threshold;
                    if (!firedReminders.contains(key) && minutesUntil <= threshold) {
                        firedReminders.add(key);
                        showReminder(event, minutesUntil);
                    }
                }
            }
        }

        if (firedReminders.size() > 200) firedReminders.clear();
    }

    private Set<String> getFiredReminders() {
        return firedReminders;
    }

    private void showReminder(CalendarEvent event, long minutesUntil) {
        // Send macOS native notification in background
        if (IS_MAC) {
            String title = "⏰ MEETING REMINDER";
            String body = "\"" + event.getSubject() + "\" starts in " + minutesUntil + " min";
            sendMacNotification(title, body);
        }
        // Always show the big popup too
        SwingUtilities.invokeLater(() -> showBigPopup(event, minutesUntil));
    }

    private void sendMacNotification(String title, String body) {
        try {
            String safeTitle = title.replace("\\", "\\\\").replace("\"", "\\\"");
            String safeBody  = body.replace("\\", "\\\\").replace("\"", "\\\"");
            String script = String.format(
                "display notification \"%s\" with title \"%s\" sound name \"Basso\"",
                safeBody, safeTitle);
            new ProcessBuilder("osascript", "-e", script).start();
        } catch (Exception ignored) {}
    }

    private void showBigPopup(CalendarEvent event, long minutesUntil) {
        // Audible beeps
        Toolkit tk = Toolkit.getDefaultToolkit();
        tk.beep();
        new javax.swing.Timer(400, e -> { tk.beep(); ((javax.swing.Timer)e.getSource()).stop(); })
            .start();

        String urgencyText = minutesUntil == 0
            ? "STARTING NOW!"
            : "STARTING IN " + minutesUntil + " MINUTE" + (minutesUntil == 1 ? "" : "S");

        // Outer dialog — no decoration so we control the whole look
        JDialog dialog = new JDialog((Frame) null, "Meeting Reminder", false);
        dialog.setUndecorated(true);
        dialog.setAlwaysOnTop(true);

        // Root panel with red/orange gradient background
        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                    0, 0, new Color(200, 40, 0),
                    0, getHeight(), new Color(240, 100, 0));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.dispose();
            }
        };
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 32, 24, 32));

        // Bell icon + urgency label
        JLabel bell = new JLabel("🔔");
        bell.setFont(bell.getFont().deriveFont(40f));
        bell.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel urgencyLabel = new JLabel(urgencyText);
        urgencyLabel.setFont(new Font("Arial", Font.BOLD, 22));
        urgencyLabel.setForeground(Color.WHITE);
        urgencyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Divider
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(255, 255, 255, 80));
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        JLabel subjectLabel = new JLabel(
            "<html><div style='text-align:center'>" + escapeHtml(event.getSubject()) + "</div></html>",
            SwingConstants.CENTER);
        subjectLabel.setFont(new Font("Arial", Font.BOLD, 17));
        subjectLabel.setForeground(Color.WHITE);
        subjectLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel timeLabel = new JLabel(event.getStart().format(TIME_FMT) + " → " + event.getEnd().format(TIME_FMT));
        timeLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        timeLabel.setForeground(new Color(255, 220, 200));
        timeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);
        textPanel.add(bell);
        textPanel.add(Box.createVerticalStrut(8));
        textPanel.add(urgencyLabel);
        textPanel.add(Box.createVerticalStrut(12));
        textPanel.add(sep);
        textPanel.add(Box.createVerticalStrut(12));
        textPanel.add(subjectLabel);
        textPanel.add(Box.createVerticalStrut(6));
        textPanel.add(timeLabel);

        if (!event.getLocation().isEmpty()) {
            JLabel locLabel = new JLabel("📍 " + event.getLocation());
            locLabel.setFont(new Font("Arial", Font.PLAIN, 13));
            locLabel.setForeground(new Color(255, 220, 200));
            locLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            textPanel.add(Box.createVerticalStrut(4));
            textPanel.add(locLabel);
        }

        JButton dismissBtn = new JButton("Dismiss");
        dismissBtn.setFont(new Font("Arial", Font.BOLD, 13));
        dismissBtn.setForeground(new Color(200, 40, 0));
        dismissBtn.setBackground(Color.WHITE);
        dismissBtn.setFocusPainted(false);
        dismissBtn.setBorderPainted(false);
        dismissBtn.setPreferredSize(new Dimension(120, 36));
        dismissBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        dismissBtn.addActionListener(e -> dialog.dispose());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnPanel.setOpaque(false);
        btnPanel.add(dismissBtn);

        root.add(textPanel, BorderLayout.CENTER);
        root.add(btnPanel, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setSize(380, 280);

        // Centre on screen
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        dialog.setLocation(
            (screen.width  - dialog.getWidth())  / 2,
            (screen.height - dialog.getHeight()) / 2
        );

        // Shake animation to grab attention
        dialog.setVisible(true);
        shakeDialog(dialog);

        // Auto-dismiss after 60 seconds
        javax.swing.Timer autoDismiss = new javax.swing.Timer(60_000, e -> dialog.dispose());
        autoDismiss.setRepeats(false);
        autoDismiss.start();
    }

    /** Shakes the dialog left/right to grab attention. */
    private void shakeDialog(JDialog dialog) {
        Point origin = dialog.getLocation();
        int[] offsets = {-10, 10, -8, 8, -5, 5, -3, 3, 0};
        javax.swing.Timer shaker = new javax.swing.Timer(40, null);
        int[] step = {0};
        shaker.addActionListener(e -> {
            if (step[0] >= offsets.length) {
                dialog.setLocation(origin);
                shaker.stop();
                return;
            }
            dialog.setLocation(origin.x + offsets[step[0]++], origin.y);
        });
        shaker.start();
    }

    /** Fire a test notification immediately. */
    public void sendTestNotification() {
        CalendarEvent dummy = new CalendarEvent(
            "Test Meeting", LocalDateTime.now().plusMinutes(5),
            LocalDateTime.now().plusMinutes(35),
            "Conference Room A", "", false, false, "");
        SwingUtilities.invokeLater(() -> showBigPopup(dummy, 5));
        if (IS_MAC) sendMacNotification("⏰ MEETING REMINDER", "Test — reminders are working!");
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
