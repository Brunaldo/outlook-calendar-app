package com.calendarapp.ui;

import com.calendarapp.model.CalendarEvent;
import com.calendarapp.service.CalendarService;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.List;

public class CalendarPanel extends JPanel {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy");
    private static final DateTimeFormatter EVENT_TIME_FMT = DateTimeFormatter.ofPattern("h:mm a");
    private static final Color COLOR_TODAY_BG  = new Color(0, 120, 215);
    private static final Color COLOR_SELECTED  = new Color(220, 235, 255);
    private static final Color COLOR_HAS_EVENT = new Color(0, 120, 215);
    private static final Color COLOR_HEADER    = new Color(245, 248, 252);

    private CalendarService calendarService;
    private YearMonth currentMonth = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();

    // Month grid
    private JLabel monthLabel;
    private JPanel dayGrid;

    // Agenda
    private JLabel agendaDateLabel;
    private JPanel eventListPanel;
    private JScrollPane eventScroll;

    public CalendarPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(0, 0, 0, 0));
        buildUI();
    }

    public void setCalendarService(CalendarService svc) {
        this.calendarService = svc;
    }

    private void buildUI() {
        // ── Left: mini month calendar ──────────────────────────────────────
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setPreferredSize(new Dimension(240, 0));
        leftPanel.setBorder(new MatteBorder(0, 0, 0, 1, new Color(225, 230, 240)));
        leftPanel.setBackground(COLOR_HEADER);

        // Month navigation
        JPanel navRow = new JPanel(new BorderLayout());
        navRow.setOpaque(false);
        navRow.setBorder(new EmptyBorder(12, 12, 8, 12));

        JButton prevBtn = makeNavButton("‹");
        prevBtn.addActionListener(e -> { currentMonth = currentMonth.minusMonths(1); rebuildGrid(); });

        JButton nextBtn = makeNavButton("›");
        nextBtn.addActionListener(e -> { currentMonth = currentMonth.plusMonths(1); rebuildGrid(); });

        JButton todayBtn = new JButton("Today");
        todayBtn.setFont(todayBtn.getFont().deriveFont(11f));
        todayBtn.setFocusPainted(false);
        todayBtn.addActionListener(e -> {
            currentMonth = YearMonth.now();
            selectedDate = LocalDate.now();
            rebuildGrid();
            refreshAgenda();
        });

        monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setFont(monthLabel.getFont().deriveFont(Font.BOLD, 13f));

        JPanel navLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navLeft.setOpaque(false);
        navLeft.add(prevBtn);
        navLeft.add(Box.createHorizontalStrut(4));
        navLeft.add(nextBtn);

        JPanel navRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        navRight.setOpaque(false);
        navRight.add(todayBtn);

        navRow.add(navLeft, BorderLayout.WEST);
        navRow.add(monthLabel, BorderLayout.CENTER);
        navRow.add(navRight, BorderLayout.EAST);

        // Day-of-week headers
        JPanel dowRow = new JPanel(new GridLayout(1, 7));
        dowRow.setOpaque(false);
        dowRow.setBorder(new EmptyBorder(0, 8, 4, 8));
        String[] dows = {"Su","Mo","Tu","We","Th","Fr","Sa"};
        for (String d : dows) {
            JLabel lbl = new JLabel(d, SwingConstants.CENTER);
            lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 11f));
            lbl.setForeground(Color.GRAY);
            dowRow.add(lbl);
        }

        dayGrid = new JPanel(new GridLayout(0, 7, 2, 2));
        dayGrid.setOpaque(false);
        dayGrid.setBorder(new EmptyBorder(0, 8, 8, 8));

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setOpaque(false);
        topSection.add(navRow, BorderLayout.NORTH);
        topSection.add(dowRow, BorderLayout.SOUTH);

        leftPanel.add(topSection, BorderLayout.NORTH);
        leftPanel.add(dayGrid, BorderLayout.CENTER);

        // ── Right: agenda / event list ─────────────────────────────────────
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(Color.WHITE);

        agendaDateLabel = new JLabel("", SwingConstants.LEFT);
        agendaDateLabel.setFont(agendaDateLabel.getFont().deriveFont(Font.BOLD, 16f));
        agendaDateLabel.setBorder(new EmptyBorder(16, 20, 8, 20));

        eventListPanel = new JPanel();
        eventListPanel.setLayout(new BoxLayout(eventListPanel, BoxLayout.Y_AXIS));
        eventListPanel.setBackground(Color.WHITE);
        eventListPanel.setBorder(new EmptyBorder(0, 16, 16, 16));

        eventScroll = new JScrollPane(eventListPanel,
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        eventScroll.setBorder(null);
        eventScroll.getViewport().setBackground(Color.WHITE);

        // Loading label
        JLabel loadingLabel = new JLabel("Loading calendar...", SwingConstants.CENTER);
        loadingLabel.setForeground(Color.GRAY);
        loadingLabel.setFont(loadingLabel.getFont().deriveFont(14f));

        rightPanel.add(agendaDateLabel, BorderLayout.NORTH);
        rightPanel.add(eventScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        split.setDividerLocation(248);
        split.setDividerSize(1);
        split.setBorder(null);
        split.setContinuousLayout(true);

        add(split, BorderLayout.CENTER);

        rebuildGrid();
        refreshAgenda();
    }

    private void rebuildGrid() {
        monthLabel.setText(currentMonth.format(MONTH_FMT));
        dayGrid.removeAll();

        Set<LocalDate> datesWithEvents = calendarService != null
            ? calendarService.getDatesWithEvents()
            : Collections.emptySet();

        LocalDate first = currentMonth.atDay(1);
        int startDow = first.getDayOfWeek().getValue() % 7; // Sunday=0

        // Empty cells before 1st
        for (int i = 0; i < startDow; i++) dayGrid.add(new JLabel());

        for (int d = 1; d <= currentMonth.lengthOfMonth(); d++) {
            final LocalDate date = currentMonth.atDay(d);
            boolean isToday = date.equals(LocalDate.now());
            boolean isSelected = date.equals(selectedDate);
            boolean hasEvent = datesWithEvents.contains(date);

            JButton btn = new JButton(String.valueOf(d));
            btn.setFont(btn.getFont().deriveFont(isToday ? Font.BOLD : Font.PLAIN, 12f));
            btn.setFocusPainted(false);
            btn.setBorderPainted(false);
            btn.setMargin(new Insets(2, 2, 2, 2));
            btn.setHorizontalAlignment(SwingConstants.CENTER);

            if (isToday) {
                btn.setBackground(COLOR_TODAY_BG);
                btn.setForeground(Color.WHITE);
                btn.setOpaque(true);
            } else if (isSelected) {
                btn.setBackground(COLOR_SELECTED);
                btn.setForeground(Color.BLACK);
                btn.setOpaque(true);
            } else {
                btn.setOpaque(false);
                btn.setForeground(date.getDayOfWeek() == DayOfWeek.SUNDAY
                    || date.getDayOfWeek() == DayOfWeek.SATURDAY
                    ? Color.GRAY : Color.BLACK);
            }

            // Small dot indicator for events
            if (hasEvent) {
                btn.setToolTipText("Has events");
                btn = wrapWithDot(btn, isToday);
            }

            final JButton finalBtn = btn;
            btn.addActionListener(e -> {
                selectedDate = date;
                if (!YearMonth.from(date).equals(currentMonth)) {
                    currentMonth = YearMonth.from(date);
                }
                rebuildGrid();
                refreshAgenda();
            });

            dayGrid.add(btn);
        }

        dayGrid.revalidate();
        dayGrid.repaint();
    }

    /** Wrap a day button in a panel that also draws a small dot for events. */
    private JButton wrapWithDot(JButton btn, boolean isToday) {
        // We override paintComponent to draw a dot below the number
        return new JButton(btn.getText()) {
            {
                setFont(btn.getFont());
                setFocusPainted(false);
                setBorderPainted(false);
                setMargin(new Insets(2, 2, 2, 2));
                setHorizontalAlignment(SwingConstants.CENTER);
                setBackground(btn.getBackground());
                setForeground(btn.getForeground());
                setOpaque(btn.isOpaque());
                for (var l : btn.getActionListeners()) addActionListener(l);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isToday ? Color.WHITE : COLOR_HAS_EVENT);
                int cx = getWidth() / 2;
                int cy = getHeight() - 5;
                g2.fillOval(cx - 2, cy - 2, 4, 4);
                g2.dispose();
            }
        };
    }

    public void refreshView() {
        rebuildGrid();
        refreshAgenda();
    }

    private void refreshAgenda() {
        DateTimeFormatter df = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy");
        agendaDateLabel.setText(selectedDate.format(df));

        eventListPanel.removeAll();

        if (calendarService == null) {
            JLabel lbl = new JLabel("Loading...");
            lbl.setForeground(Color.GRAY);
            eventListPanel.add(lbl);
        } else {
            List<CalendarEvent> events = calendarService.getEventsForDate(selectedDate);
            if (events.isEmpty()) {
                JLabel lbl = new JLabel("No events on this day");
                lbl.setForeground(Color.GRAY);
                lbl.setFont(lbl.getFont().deriveFont(13f));
                lbl.setBorder(new EmptyBorder(20, 0, 0, 0));
                eventListPanel.add(lbl);
            } else {
                for (CalendarEvent event : events) {
                    eventListPanel.add(buildEventCard(event));
                    eventListPanel.add(Box.createVerticalStrut(8));
                }
            }
        }

        eventListPanel.revalidate();
        eventListPanel.repaint();
    }

    private JPanel buildEventCard(CalendarEvent event) {
        JPanel card = new JPanel(new BorderLayout(8, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225, 232, 245), 1),
            new EmptyBorder(10, 14, 10, 14)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        // Left color stripe
        JPanel stripe = new JPanel();
        stripe.setPreferredSize(new Dimension(4, 0));
        stripe.setBackground(new Color(0, 120, 215));
        card.add(stripe, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel subjectLabel = new JLabel(event.getSubject().isEmpty() ? "(No subject)" : event.getSubject());
        subjectLabel.setFont(subjectLabel.getFont().deriveFont(Font.BOLD, 13f));
        subjectLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel timeLabel = new JLabel(event.getTimeDisplay());
        timeLabel.setForeground(new Color(80, 80, 80));
        timeLabel.setFont(timeLabel.getFont().deriveFont(12f));
        timeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        info.add(subjectLabel);
        info.add(Box.createVerticalStrut(2));
        info.add(timeLabel);

        if (!event.getLocation().isEmpty()) {
            JLabel locLabel = new JLabel("📍 " + event.getLocation());
            locLabel.setForeground(Color.GRAY);
            locLabel.setFont(locLabel.getFont().deriveFont(11f));
            locLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(Box.createVerticalStrut(2));
            info.add(locLabel);
        }

        if (event.isOnline()) {
            JLabel onlineLabel = new JLabel("🔗 Online meeting");
            onlineLabel.setForeground(new Color(0, 100, 180));
            onlineLabel.setFont(onlineLabel.getFont().deriveFont(11f));
            onlineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(Box.createVerticalStrut(2));
            info.add(onlineLabel);
        }

        if (!event.getBodyPreview().isBlank()) {
            JLabel preview = new JLabel("<html><body style='width:340px;color:#666;font-size:11px;'>"
                + escapeHtml(truncate(event.getBodyPreview(), 140)) + "</body></html>");
            preview.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(Box.createVerticalStrut(4));
            info.add(preview);
        }

        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private JButton makeNavButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 16f));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
