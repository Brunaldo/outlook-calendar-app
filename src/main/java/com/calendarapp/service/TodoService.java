package com.calendarapp.service;

import com.calendarapp.config.AppConfig;
import com.calendarapp.model.Todo;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

public class TodoService {

    private static final Path TODO_FILE = AppConfig.APP_DIR.resolve("todos.json");

    private final List<Todo> todos = new ArrayList<>();
    private final Gson gson;

    public TodoService() {
        this.gson = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, (JsonSerializer<LocalDate>)
                (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(LocalDate.class, (JsonDeserializer<LocalDate>)
                (json, type, ctx) -> LocalDate.parse(json.getAsString()))
            .create();
        load();
    }

    public List<Todo> getAll() {
        return Collections.unmodifiableList(todos);
    }

    public List<Todo> getActive() {
        return todos.stream().filter(t -> !t.isCompleted())
            .sorted(Comparator.comparing(t -> t.getDueDate() == null ? LocalDate.MAX : t.getDueDate()))
            .toList();
    }

    public void add(Todo todo) {
        todos.add(todo);
        save();
    }

    public void update(Todo todo) {
        save();
    }

    public void delete(String id) {
        todos.removeIf(t -> t.getId().equals(id));
        save();
    }

    public void toggleComplete(String id) {
        todos.stream()
            .filter(t -> t.getId().equals(id))
            .findFirst()
            .ifPresent(t -> {
                t.setCompleted(!t.isCompleted());
                save();
            });
    }

    private void load() {
        try {
            Files.createDirectories(AppConfig.APP_DIR);
            if (Files.exists(TODO_FILE)) {
                String json = Files.readString(TODO_FILE);
                Type listType = new TypeToken<List<Todo>>(){}.getType();
                List<Todo> loaded = gson.fromJson(json, listType);
                if (loaded != null) todos.addAll(loaded);
            }
        } catch (Exception e) {
            System.err.println("Could not load todos: " + e.getMessage());
        }
    }

    private void save() {
        try {
            Files.createDirectories(AppConfig.APP_DIR);
            Files.writeString(TODO_FILE, gson.toJson(todos));
        } catch (IOException e) {
            System.err.println("Could not save todos: " + e.getMessage());
        }
    }
}
