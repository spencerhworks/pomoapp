# Pomo Timer - Pomodoro Timer for Android

A simple and effective Pomodoro timer app for Android that helps you manage your work and break sessions.

## Features

- **Simple Timer Display**: Clean, easy-to-read timer on the main screen
- **Work/Break Alternation**: Automatically alternates between work sessions and breaks
- **Customizable Intervals**: Configure work and break durations in settings
  - Default: 25 minutes work, 5 minutes break
  - Adjustable from 1-120 minutes for work, 1-60 minutes for breaks
- **Lock Screen Display**: Full-screen alarm activity appears even when device is locked
- **Alarm Notifications**:
  - Sound alerts using system alarm tone
  - Vibration patterns
  - Requires button press to start next session
- **Audio Ducking**: Automatically reduces media volume during alarms so you can hear the notification
- **Foreground Service**: Timer continues running even when app is in background
- **Material Design UI**: Modern, clean interface with intuitive controls

## How to Use

1. **Start Timer**: Tap the "Start" button to begin a work session
2. **Pause/Resume**: Tap the button again to pause or resume
3. **Reset**: Reset the current session back to the beginning
4. **Skip**: Skip to the next session (work → break or break → work)
5. **Settings**: Tap the settings icon to customize work and break durations

## When Timer Completes

When a timer finishes, you'll see:
- A full-screen alarm activity (works even on lock screen)
- Alarm sound playing
- Vibration
- A notification with an action button

You must press a button to either:
- **Start Next Session**: Automatically start the next work or break period
- **Dismiss**: Stop the alarm and return to ready state

## Permissions

The app requires the following permissions:
- **VIBRATE**: For vibration alerts
- **FOREGROUND_SERVICE**: To keep timer running in background
- **POST_NOTIFICATIONS**: To show notifications (Android 13+)
- **WAKE_LOCK**: To wake screen for alarms
- **USE_FULL_SCREEN_INTENT**: To show full-screen alarm on lock screen
- **SCHEDULE_EXACT_ALARM**: For precise timer functionality

## Building the App

### Prerequisites
- Android Studio (latest version recommended)
- Android SDK API 26 or higher
- JDK 17

### Build Instructions

1. Clone the repository
2. Open the project in Android Studio
3. Let Gradle sync
4. Build and run on your device or emulator

Or via command line:
```bash
./gradlew assembleDebug
```

## Technical Details

- **Minimum SDK**: Android 8.0 (API 26)
- **Target SDK**: Android 14 (API 34)
- **Language**: Kotlin
- **Architecture**: Service-based timer with broadcast receivers
- **UI**: Material Design Components with ViewBinding

## Project Structure

```
app/src/main/java/com/pomoapp/timer/
├── MainActivity.kt          # Main timer UI
├── SettingsActivity.kt      # Settings screen
├── TimerService.kt          # Core timer logic and notifications
├── AlarmActivity.kt         # Lock screen alarm display
└── TimerReceiver.kt         # Handles notification actions
```

## License

This project is open source and available for personal and educational use.
