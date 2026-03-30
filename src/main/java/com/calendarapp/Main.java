package com.calendarapp;

import com.calendarapp.config.AppConfig;
import com.calendarapp.ui.MainFrame;

import javax.swing.*;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {}
            }

            AppConfig config = AppConfig.load();
            MainFrame frame = new MainFrame(config);
            frame.setVisible(true);
        });
    }
}
