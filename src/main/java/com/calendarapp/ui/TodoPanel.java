package com.calendarapp.ui;

import com.calendarapp.model.Todo;
import com.calendarapp.service.TodoService;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class TodoPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final Color BG = new Color(252, 253, 255);

    private final TodoService todoService;
    private JPanel listPanel;
    private JComboBox<String> filterCombo;

    public TodoPanel(TodoService todoService) {
        this.todoService = todoService;
        buildUI();
        refreshList();
    }

    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(BG);
        setPreferredSize(new Dimension(320, 0));

        // Header
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setBackground(new Color(245, 248, 255));
        header.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 1, 0, new Color(220, 228, 240)),
            new EmptyBorder(12, 16, 10, 16)
        ));

        JLabel titleLbl = new JLabel("To-Do");
        titleLbl.setFont(titleLbl.getFont().deriveFont(Font.BOLD, 16f));

        JButton addBtn = new JButton("+ Add");
        addBtn.setFocusPainted(false);
        addBtn.setBackground(new Color(0, 120, 215));
        addBtn.setForeground(Color.WHITE);
        addBtn.setBorderPainted(false);
        addBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addBtn.addActionListener(e -> showAddDialog());

        header.add(titleLbl, BorderLayout.WEST);
        header.add(addBtn, BorderLayout.EAST);

        // Filter bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        filterBar.setBackground(BG);
        filterBar.setBorder(new EmptyBorder(0, 8, 0, 0));
        filterBar.add(new JLabel("Show:"));
        filterCombo = new JComboBox<>(new String[]{"All", "Active", "Completed"});
        filterCombo.setFocusable(false);
        filterCombo.addActionListener(e -> refreshList());
        filterBar.add(filterCombo);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.add(header, BorderLayout.NORTH);
        topPanel.add(filterBar, BorderLayout.SOUTH);

        // List
        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(BG);
        listPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JScrollPane scroll = new JScrollPane(listPanel,
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);

        add(topPanel, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    private void refreshList() {
        listPanel.removeAll();

        String filter = (String) filterCombo.getSelectedItem();
        List<Todo> todos = todoService.getAll();

        List<Todo> filtered = todos.stream()
            .filter(t -> switch (filter) {
                case "Active" -> !t.isCompleted();
                case "Completed" -> t.isCompleted();
                default -> true;
            })
            .sorted((a, b) -> {
                // Active first, then by due date
                if (a.isCompleted() != b.isCompleted()) return a.isCompleted() ? 1 : -1;
                LocalDate da = a.getDueDate() == null ? LocalDate.MAX : a.getDueDate();
                LocalDate db = b.getDueDate() == null ? LocalDate.MAX : b.getDueDate();
                return da.compareTo(db);
            })
            .toList();

        if (filtered.isEmpty()) {
            JLabel empty = new JLabel(filter.equals("All") ? "No todos yet — click + Add!" : "Nothing here");
            empty.setForeground(Color.GRAY);
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            empty.setBorder(new EmptyBorder(24, 0, 0, 0));
            listPanel.add(empty);
        } else {
            for (Todo todo : filtered) {
                listPanel.add(buildTodoCard(todo));
                listPanel.add(Box.createVerticalStrut(6));
            }
        }

        listPanel.revalidate();
        listPanel.repaint();
    }

    private JPanel buildTodoCard(Todo todo) {
        JPanel card = new JPanel(new BorderLayout(6, 0));
        card.setBackground(Color.WHITE);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225, 232, 245), 1),
            new EmptyBorder(8, 10, 8, 10)
        ));

        JCheckBox check = new JCheckBox();
        check.setSelected(todo.isCompleted());
        check.setOpaque(false);
        check.addActionListener(e -> {
            todoService.toggleComplete(todo.getId());
            refreshList();
        });
        card.add(check, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel titleLbl = new JLabel(todo.getTitle());
        titleLbl.setFont(titleLbl.getFont().deriveFont(Font.BOLD, 13f));
        if (todo.isCompleted()) {
            titleLbl.setForeground(Color.GRAY);
            // Strike-through via HTML
            titleLbl.setText("<html><strike>" + escapeHtml(todo.getTitle()) + "</strike></html>");
        }
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(titleLbl);

        if (todo.getNotes() != null && !todo.getNotes().isBlank()) {
            JLabel notesLbl = new JLabel(truncate(todo.getNotes(), 80));
            notesLbl.setForeground(Color.GRAY);
            notesLbl.setFont(notesLbl.getFont().deriveFont(11f));
            notesLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(Box.createVerticalStrut(2));
            info.add(notesLbl);
        }

        if (todo.getDueDate() != null) {
            boolean overdue = !todo.isCompleted() && todo.getDueDate().isBefore(LocalDate.now());
            JLabel dueLbl = new JLabel("Due: " + todo.getDueDate().format(DATE_FMT));
            dueLbl.setFont(dueLbl.getFont().deriveFont(11f));
            dueLbl.setForeground(overdue ? new Color(200, 40, 0) : new Color(80, 80, 80));
            dueLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(Box.createVerticalStrut(2));
            info.add(dueLbl);
        }

        card.add(info, BorderLayout.CENTER);

        // Action buttons
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        actions.setOpaque(false);

        JButton editBtn = makeIconButton("✎", "Edit");
        editBtn.addActionListener(e -> showEditDialog(todo));

        JButton deleteBtn = makeIconButton("✕", "Delete");
        deleteBtn.setForeground(new Color(180, 40, 0));
        deleteBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                "Delete \"" + todo.getTitle() + "\"?", "Delete Todo",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm == JOptionPane.YES_OPTION) {
                todoService.delete(todo.getId());
                refreshList();
            }
        });

        actions.add(editBtn);
        actions.add(deleteBtn);
        card.add(actions, BorderLayout.EAST);

        return card;
    }

    private void showAddDialog() {
        TodoDialog dialog = new TodoDialog((JFrame) SwingUtilities.getWindowAncestor(this), "Add Todo", null);
        dialog.setVisible(true);
        Todo result = dialog.getResult();
        if (result != null) {
            todoService.add(result);
            refreshList();
        }
    }

    private void showEditDialog(Todo todo) {
        TodoDialog dialog = new TodoDialog((JFrame) SwingUtilities.getWindowAncestor(this), "Edit Todo", todo);
        dialog.setVisible(true);
        Todo result = dialog.getResult();
        if (result != null) {
            todo.setTitle(result.getTitle());
            todo.setNotes(result.getNotes());
            todo.setDueDate(result.getDueDate());
            todoService.update(todo);
            refreshList();
        }
    }

    private JButton makeIconButton(String icon, String tooltip) {
        JButton btn = new JButton(icon);
        btn.setToolTipText(tooltip);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setFont(btn.getFont().deriveFont(12f));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMargin(new Insets(2, 4, 2, 4));
        return btn;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
