# JIRO

JIRO is a native Android productivity app built with Kotlin and Jetpack Compose.

## Build

- Android Studio with JDK 17
- `./gradlew assembleDebug`

## Architecture

- MVVM-oriented Compose UI
- Package: `com.jiro.app`
- Material 3
- Minimum SDK: 26

## Implemented

- Welcome and authentication UI
- Focus timer with Pomodoro/custom modes
- Habit tracker and completion state
- Weekly scheduling UI
- Bottom navigation

## Known limitation

Authentication provider buttons are visual UI only. No OAuth credentials or cloud services are configured.
