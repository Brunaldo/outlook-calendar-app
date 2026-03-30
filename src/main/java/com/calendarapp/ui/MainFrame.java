package com.calendarapp.ui;

import com.calendarapp.config.AppConfig;
import com.calendarapp.service.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainFrame extends JFrame {

    private static final String CARD_SETUP = "SETUP";
    private static final String CARD_MAIN  = "MAIN";

    private final AppConfig config;
    private CalendarService calendarService;
    private ReminderService reminderService;
    private final TodoService todoService;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);

    private SetupPanel setupPanel;
    private AppPanel appPanel;
    private TrayIcon trayIcon;

    public MainFrame(AppConfig config) {
        super("Outlook Calendar");
        this.config = config;
        this.todoService = new TodoService();

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1050, 700);
        setMinimumSize(new Dimension(800, 550));
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { handleClose(); }
        });

        buildUI();
        setupSystemTray();

        if (config.isConfigured()) {
            startCalendar(config.getIcsUrl());
            cardLayout.show(cardPanel, CARD_MAIN);
        } else {
            cardLayout.show(cardPanel, CARD_SETUP);
        }
    }

    private void buildUI() {
        appPanel = new AppPanel(todoService, this::handleResetUrl);
        appPanel.setOnTestReminder(() -> {
            if (reminderService != null) reminderService.sendTestNotification();
        });
        appPanel.setOnRefresh(() -> {
            if (calendarService != null) {
                calendarService.loadAndStartRefresh()
                    .thenRun(() -> SwingUtilities.invokeLater(appPanel::refreshCalendar));
            }
        });

        setupPanel = new SetupPanel(config, icsUrl -> {
            startCalendar(icsUrl);
            cardLayout.show(cardPanel, CARD_MAIN);
        });

        cardPanel.add(setupPanel, CARD_SETUP);
        cardPanel.add(appPanel,   CARD_MAIN);
        add(cardPanel);
    }

    private void startCalendar(String icsUrl) {
        if (calendarService != null) calendarService.shutdown();
        if (reminderService != null) reminderService.shutdown();

        calendarService = new CalendarService(icsUrl);
        reminderService = new ReminderService(calendarService, config.getReminderMinutesBefore());

        appPanel.init(calendarService);
        calendarService.setOnEventsRefreshed(events ->
            SwingUtilities.invokeLater(appPanel::refreshCalendar));
        calendarService.loadAndStartRefresh()
            .thenRun(() -> SwingUtilities.invokeLater(appPanel::refreshCalendar))
            .exceptionally(ex -> {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this,
                        "Could not load calendar:\n" + ex.getCause().getMessage()
                        + "\n\nCheck your ICS URL in settings.",
                        "Calendar Error", JOptionPane.ERROR_MESSAGE));
                return null;
            });

        reminderService.start();
    }

    /** Called when the user wants to change their ICS URL. */
    private void handleResetUrl() {
        int confirm = JOptionPane.showConfirmDialog(this,
            "Change your calendar URL?\nYou'll need to paste a new ICS link.",
            "Change Calendar URL", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        config.setIcsUrl(null);
        config.save();
        if (calendarService != null) { calendarService.shutdown(); calendarService = null; }
        if (reminderService != null) { reminderService.shutdown(); reminderService = null; }

        // Rebuild setup panel with fresh state
        cardPanel.remove(setupPanel);
        setupPanel = new SetupPanel(config, icsUrl -> {
            startCalendar(icsUrl);
            cardLayout.show(cardPanel, CARD_MAIN);
        });
        cardPanel.add(setupPanel, CARD_SETUP);
        cardLayout.show(cardPanel, CARD_SETUP);
    }

    private void handleClose() {
        if (SystemTray.isSupported() && trayIcon != null) {
            setVisible(false);
        } else {
            shutdown();
        }
    }

    private void shutdown() {
        if (calendarService != null) calendarService.shutdown();
        if (reminderService != null) reminderService.shutdown();
        if (SystemTray.isSupported() && trayIcon != null)
            SystemTray.getSystemTray().remove(trayIcon);
        System.exit(0);
    }

    private void setupSystemTray() {
        if (!SystemTray.isSupported()) return;
        try {
            Image icon = createTrayImage();
            PopupMenu popup = new PopupMenu();
            MenuItem showItem = new MenuItem("Show");
            showItem.addActionListener(e -> { setVisible(true); toFront(); });
            MenuItem quitItem = new MenuItem("Quit");
            quitItem.addActionListener(e -> shutdown());
            popup.add(showItem);
            popup.addSeparator();
            popup.add(quitItem);

            trayIcon = new TrayIcon(icon, "Outlook Calendar", popup);
            trayIcon.setImageAutoSize(true);
            trayIcon.addActionListener(e -> { setVisible(true); toFront(); });
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException e) {
            System.err.println("Tray icon unavailable: " + e.getMessage());
        }
    }

    private Image createTrayImage() {
        int size = 16;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
            size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0, 120, 215));
        g.fillRoundRect(0, 0, size, size, 4, 4);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 9));
        g.drawString("C", 4, 12);
        g.dispose();
        return img;
    }
}
