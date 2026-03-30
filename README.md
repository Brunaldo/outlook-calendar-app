# Outlook Calendar App

A Java desktop app that shows your Outlook calendar, sends meeting reminders, and manages local todos.
**No Azure app registration required.**

## Requirements

- Java 17+

## Running

```bash
java -jar target/outlook-calendar-app-1.0.0.jar
```

---

## One-Time Setup (~1 minute)

The app uses Outlook's built-in ICS/calendar sharing link — no developer accounts needed.

1. Open **outlook.com** and sign in
2. Click the **Calendar** icon (bottom-left)
3. Click the **Settings gear** (top-right) → "View all Outlook settings"
4. Go to **Calendar → Shared calendars**
5. Under **"Publish a calendar"**, select your calendar and choose **"Can view all details"**
6. Click **Publish** → copy the **ICS link**
7. Paste it into the app's setup screen and click Connect

The app verifies the URL works before saving it.

---

## Features

| Feature | Detail |
|---|---|
| Calendar view | Month grid with dot indicators; click any day to see that day's events |
| Event details | Title, time, location, online meeting badge (Teams/Zoom) |
| Meeting reminders | Popup or system tray notification 15 min before each meeting |
| Local todos | Add/edit/delete with title, notes, optional due date — stored locally |
| System tray | Closing minimizes to tray; right-click → Quit to exit |
| Auto-refresh | Calendar refreshes every 5 minutes automatically |

## Data stored in `~/.outlook-calendar-app/`

| File | Contents |
|---|---|
| `config.properties` | Your ICS URL and reminder settings |
| `todos.json` | Your local todo list |

## Changing reminder time

Edit `~/.outlook-calendar-app/config.properties`:
```
reminderMinutesBefore=15
```
