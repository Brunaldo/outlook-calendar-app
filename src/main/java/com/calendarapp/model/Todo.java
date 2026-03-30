package com.calendarapp.model;

import java.time.LocalDate;
import java.util.UUID;

public class Todo {

    private String id;
    private String title;
    private String notes;
    private LocalDate dueDate;   // nullable
    private boolean completed;
    private long createdAt;

    public Todo() {}

    public Todo(String title, String notes, LocalDate dueDate) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.notes = notes;
        this.dueDate = dueDate;
        this.completed = false;
        this.createdAt = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
    public long getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return title;
    }
}
