package com.calendarapp.config;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class AppConfig {

    public static final Path APP_DIR = Paths.get(System.getProperty("user.home"), ".outlook-calendar-app");
    private static final Path CONFIG_FILE = APP_DIR.resolve("config.properties");

    private String icsUrl;
    private int reminderMinutesBefore;

    private AppConfig() {
        reminderMinutesBefore = 15;
    }

    public static AppConfig load() {
        AppConfig config = new AppConfig();
        try {
            Files.createDirectories(APP_DIR);
            if (Files.exists(CONFIG_FILE)) {
                Properties props = new Properties();
                try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                    props.load(in);
                }
                config.icsUrl = props.getProperty("icsUrl", "").trim();
                config.reminderMinutesBefore = Integer.parseInt(
                    props.getProperty("reminderMinutesBefore", "15").trim());
            }
        } catch (Exception e) {
            System.err.println("Could not load config: " + e.getMessage());
        }
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(APP_DIR);
            Properties props = new Properties();
            if (icsUrl != null) props.setProperty("icsUrl", icsUrl);
            props.setProperty("reminderMinutesBefore", String.valueOf(reminderMinutesBefore));
            try (OutputStream out = Files.newOutputStream(CONFIG_FILE)) {
                props.store(out, "Outlook Calendar App Configuration");
            }
        } catch (IOException e) {
            System.err.println("Could not save config: " + e.getMessage());
        }
    }

    public String getIcsUrl() { return icsUrl; }
    public void setIcsUrl(String icsUrl) { this.icsUrl = icsUrl; }

    public int getReminderMinutesBefore() { return reminderMinutesBefore; }
    public void setReminderMinutesBefore(int minutes) { this.reminderMinutesBefore = minutes; }

    public boolean isConfigured() {
        return icsUrl != null && !icsUrl.isBlank();
    }
}
