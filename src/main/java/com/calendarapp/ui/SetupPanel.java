package com.calendarapp.ui;

import com.calendarapp.config.AppConfig;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

/**
 * First-run panel: guides user to copy their Outlook ICS link.
 * No Azure registration required.
 */
public class SetupPanel extends JPanel {

    public SetupPanel(AppConfig config, Consumer<String> onComplete) {
        setLayout(new GridBagLayout());
        setBackground(new Color(245, 248, 255));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 218, 230), 1),
            new EmptyBorder(30, 40, 30, 40)
        ));
        card.setMaximumSize(new Dimension(560, Integer.MAX_VALUE));

        JLabel title = new JLabel("Welcome to Outlook Calendar");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("One-time setup — takes about 1 minute");
        subtitle.setForeground(Color.GRAY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextArea instructions = new JTextArea(
            "Get your Outlook calendar link (no app registration needed):\n\n" +
            "1. Open outlook.com in your browser and sign in\n" +
            "2. Click the Calendar icon (bottom-left)\n" +
            "3. Click the Settings gear (top-right) → \"View all Outlook settings\"\n" +
            "4. Go to: Calendar → Shared calendars\n" +
            "5. Under \"Publish a calendar\", select your calendar\n" +
            "   and choose \"Can view all details\"\n" +
            "6. Click Publish — copy the ICS link that appears\n" +
            "7. Paste it below and click Connect"
        );
        instructions.setEditable(false);
        instructions.setLineWrap(true);
        instructions.setWrapStyleWord(true);
        instructions.setBackground(new Color(248, 250, 252));
        instructions.setBorder(new EmptyBorder(12, 12, 12, 12));
        instructions.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JLabel urlLabel = new JLabel("Outlook ICS Calendar URL:");
        urlLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField urlField = new JTextField(36);
        urlField.setMaximumSize(new Dimension(Integer.MAX_VALUE, urlField.getPreferredSize().height));
        urlField.setAlignmentX(Component.LEFT_ALIGNMENT);
        urlField.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        urlField.setToolTipText("Paste the .ics URL from Outlook here (Cmd+V or right-click → Paste)");
        addPasteMenu(urlField);

        // Explicit paste-from-clipboard button for ease of use
        JButton pasteBtn = new JButton("Paste from Clipboard");
        pasteBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        pasteBtn.setFocusPainted(false);
        pasteBtn.addActionListener(e -> {
            try {
                java.awt.datatransfer.Clipboard cb =
                    java.awt.Toolkit.getDefaultToolkit().getSystemClipboard();
                String text = (String) cb.getData(java.awt.datatransfer.DataFlavor.stringFlavor);
                if (text != null) urlField.setText(text.trim());
            } catch (Exception ex) {
                // nothing to paste
            }
        });

        JLabel errorLabel = new JLabel(" ");
        errorLabel.setForeground(Color.RED);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton connectBtn = new JButton("Connect →");
        connectBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        connectBtn.setBackground(new Color(0, 120, 215));
        connectBtn.setForeground(Color.WHITE);
        connectBtn.setFocusPainted(false);
        connectBtn.setPreferredSize(new Dimension(160, 36));
        connectBtn.setMaximumSize(new Dimension(160, 36));

        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        progress.setAlignmentX(Component.LEFT_ALIGNMENT);

        connectBtn.addActionListener(e -> {
            String url = urlField.getText().trim();
            if (!url.startsWith("http") || !url.contains(".ics")) {
                errorLabel.setText("Please paste a valid ICS URL (should end in .ics)");
                return;
            }
            connectBtn.setEnabled(false);
            progress.setVisible(true);
            errorLabel.setText("Verifying...");

            // Test the URL in background before saving
            new Thread(() -> {
                try {
                    java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                    java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(url))
                        .header("Accept", "text/calendar")
                        .GET().build();
                    java.net.http.HttpResponse<String> resp =
                        client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());

                    if (resp.statusCode() == 200 && resp.body().contains("BEGIN:VCALENDAR")) {
                        SwingUtilities.invokeLater(() -> {
                            config.setIcsUrl(url);
                            config.save();
                            onComplete.accept(url);
                        });
                    } else {
                        SwingUtilities.invokeLater(() -> {
                            progress.setVisible(false);
                            connectBtn.setEnabled(true);
                            errorLabel.setText("Could not read calendar at that URL (status " + resp.statusCode() + ")");
                        });
                    }
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        progress.setVisible(false);
                        connectBtn.setEnabled(true);
                        errorLabel.setText("Error: " + ex.getMessage());
                    });
                }
            }, "url-check").start();
        });

        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(20));
        card.add(instructions);
        card.add(Box.createVerticalStrut(16));
        card.add(urlLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(urlField);
        card.add(Box.createVerticalStrut(6));
        card.add(pasteBtn);
        card.add(Box.createVerticalStrut(4));
        card.add(progress);
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(16));
        card.add(connectBtn);

        add(card);
    }

    private void addPasteMenu(JTextField field) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem cut   = new JMenuItem("Cut");
        JMenuItem copy  = new JMenuItem("Copy");
        JMenuItem paste = new JMenuItem("Paste");
        JMenuItem selectAll = new JMenuItem("Select All");

        cut.addActionListener(e -> field.cut());
        copy.addActionListener(e -> field.copy());
        paste.addActionListener(e -> field.paste());
        selectAll.addActionListener(e -> field.selectAll());

        menu.add(cut);
        menu.add(copy);
        menu.add(paste);
        menu.addSeparator();
        menu.add(selectAll);

        field.setComponentPopupMenu(menu);
    }
}
