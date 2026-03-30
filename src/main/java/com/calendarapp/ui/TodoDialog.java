package com.calendarapp.ui;

import com.calendarapp.model.Todo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class TodoDialog extends JDialog {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final Todo existing;
    private Todo result;

    private JTextField titleField;
    private JTextArea notesArea;
    private JTextField dueDateField;

    public TodoDialog(JFrame parent, String title, Todo existing) {
        super(parent, title, true);
        this.existing = existing;
        buildUI();
        if (existing != null) prefill(existing);
        pack();
        setMinimumSize(new Dimension(380, 300));
        setLocationRelativeTo(parent);
    }

    private void buildUI() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 24, 16, 24));

        GridBagConstraints lc = new GridBagConstraints();
        lc.anchor = GridBagConstraints.WEST;
        lc.insets = new Insets(4, 0, 4, 8);

        GridBagConstraints fc = new GridBagConstraints();
        fc.fill = GridBagConstraints.HORIZONTAL;
        fc.weightx = 1.0;
        fc.insets = new Insets(4, 0, 4, 0);

        // Title
        lc.gridy = 0; lc.gridx = 0;
        panel.add(new JLabel("Title:"), lc);
        fc.gridy = 0; fc.gridx = 1;
        titleField = new JTextField(28);
        panel.add(titleField, fc);

        // Notes
        lc.gridy = 1; lc.anchor = GridBagConstraints.NORTHWEST;
        panel.add(new JLabel("Notes:"), lc);
        fc.gridy = 1;
        notesArea = new JTextArea(4, 28);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(notesArea);
        panel.add(scroll, fc);

        // Due date
        lc.gridy = 2; lc.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel("Due Date:"), lc);
        fc.gridy = 2;
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dateRow.setOpaque(false);
        dueDateField = new JTextField(12);
        dueDateField.setToolTipText("Format: yyyy-MM-dd");
        JLabel hint = new JLabel("  (yyyy-MM-dd, optional)");
        hint.setForeground(Color.GRAY);
        hint.setFont(hint.getFont().deriveFont(11f));
        dateRow.add(dueDateField);
        dateRow.add(hint);
        panel.add(dateRow, fc);

        // Buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());

        JButton saveBtn = new JButton("Save");
        saveBtn.setBackground(new Color(0, 120, 215));
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFocusPainted(false);
        saveBtn.addActionListener(e -> trySave());

        getRootPane().setDefaultButton(saveBtn);

        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);

        GridBagConstraints bc = new GridBagConstraints();
        bc.gridy = 3; bc.gridx = 0; bc.gridwidth = 2;
        bc.anchor = GridBagConstraints.EAST;
        bc.insets = new Insets(12, 0, 0, 0);
        panel.add(btnRow, bc);

        add(panel);
    }

    private void prefill(Todo todo) {
        titleField.setText(todo.getTitle());
        notesArea.setText(todo.getNotes() != null ? todo.getNotes() : "");
        if (todo.getDueDate() != null) dueDateField.setText(todo.getDueDate().format(DATE_FMT));
    }

    private void trySave() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title cannot be empty.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDate dueDate = null;
        String dueDateStr = dueDateField.getText().trim();
        if (!dueDateStr.isEmpty()) {
            try {
                dueDate = LocalDate.parse(dueDateStr, DATE_FMT);
            } catch (DateTimeParseException e) {
                JOptionPane.showMessageDialog(this,
                    "Invalid date format. Use yyyy-MM-dd (e.g. 2025-12-31)",
                    "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        result = new Todo(title, notesArea.getText().trim(), dueDate);
        dispose();
    }

    public Todo getResult() { return result; }
}
