package com.calendarapp.ui;

import com.calendarapp.service.CalendarService;
import com.calendarapp.service.TodoService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class AppPanel extends JPanel {

    private final TodoService todoService;
    private final Runnable onChangeUrl;
    private Runnable onTestReminder;
    private Runnable onRefresh;

    private CalendarPanel calendarPanel;
    private TodoPanel todoPanel;

    public AppPanel(TodoService todoService, Runnable onChangeUrl) {
        this.todoService = todoService;
        this.onChangeUrl = onChangeUrl;
        buildUI();
    }

    public void setOnTestReminder(Runnable r) { this.onTestReminder = r; }
    public void setOnRefresh(Runnable r) { this.onRefresh = r; }

    private void buildUI() {
        setLayout(new BorderLayout());

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(0, 102, 184));
        topBar.setBorder(new EmptyBorder(8, 16, 8, 16));
        topBar.setPreferredSize(new Dimension(0, 44));

        JLabel appTitle = new JLabel("Outlook Calendar");
        appTitle.setFont(appTitle.getFont().deriveFont(Font.BOLD, 15f));
        appTitle.setForeground(Color.WHITE);

        JButton refreshBtn = new JButton("⟳ Refresh");
        refreshBtn.setForeground(Color.WHITE);
        refreshBtn.setBackground(new Color(0, 80, 160));
        refreshBtn.setFocusPainted(false);
        refreshBtn.setBorderPainted(false);
        refreshBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> {
            if (onRefresh != null) {
                refreshBtn.setEnabled(false);
                refreshBtn.setText("Refreshing...");
                onRefresh.run();
                // Re-enable after a short delay
                javax.swing.Timer t = new javax.swing.Timer(2000, ev -> {
                    refreshBtn.setEnabled(true);
                    refreshBtn.setText("⟳ Refresh");
                });
                t.setRepeats(false);
                t.start();
            }
        });

        JButton testReminderBtn = new JButton("Test Notification");
        testReminderBtn.setForeground(Color.WHITE);
        testReminderBtn.setBackground(new Color(0, 80, 160));
        testReminderBtn.setFocusPainted(false);
        testReminderBtn.setBorderPainted(false);
        testReminderBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        testReminderBtn.addActionListener(e -> { if (onTestReminder != null) onTestReminder.run(); });

        JButton changeUrlBtn = new JButton("Change Calendar URL");
        changeUrlBtn.setForeground(new Color(180, 210, 255));
        changeUrlBtn.setBackground(new Color(0, 80, 160));
        changeUrlBtn.setFocusPainted(false);
        changeUrlBtn.setBorderPainted(false);
        changeUrlBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        changeUrlBtn.addActionListener(e -> onChangeUrl.run());

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightButtons.setOpaque(false);
        rightButtons.add(refreshBtn);
        rightButtons.add(testReminderBtn);
        rightButtons.add(changeUrlBtn);

        topBar.add(appTitle, BorderLayout.WEST);
        topBar.add(rightButtons, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Main content
        calendarPanel = new CalendarPanel();
        todoPanel = new TodoPanel(todoService);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, calendarPanel, todoPanel);
        splitPane.setDividerLocation(700);
        splitPane.setDividerSize(4);
        splitPane.setContinuousLayout(true);
        splitPane.setBorder(null);
        add(splitPane, BorderLayout.CENTER);
    }

    public void init(CalendarService calendarService) {
        calendarPanel.setCalendarService(calendarService);
    }

    public void refreshCalendar() {
        calendarPanel.refreshView();
    }
}
