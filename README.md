# FridgeLens

An Android app that reads the date from a photo of a food label and keeps a shared, expiration-sorted fridge list for roommates.

## Features

- Label scanning with on-device text recognition, plus manual entry
- Shared household joined with a 6-character invite code, with an activity feed
- Offline use, with changes synced on reconnect
- Expiry reminders, a weekly waste dashboard and dark mode

## Stack

Kotlin, Jetpack Compose, Room, Firebase Authentication, Cloud Firestore, CameraX, ML Kit, WorkManager

## Setup

1. Create a Firebase project with Authentication (email and Google) and Firestore.
2. Add an Android app with the package name `com.cs407.fridgelens` and save its `google-services.json` to `code/app/`.
3. Publish `firestore.rules` to Firestore.
4. Open `code/` in Android Studio and run. Android 8.0 (API 26) or higher.

## Team

Arnav Batra, Tejal Kotalwar, Hriday Thakkar
