# FridgeLens

## Demo

<a href="https://github.com/user-attachments/assets/73aba79c-4951-4794-9c5f-61a0c32649fa"><img src="docs/demo/teaser-preview.gif" width="640" alt="FridgeLens teaser: a change made offline syncs on reconnect"></a>

Watch the 49-second teaser:

https://github.com/user-attachments/assets/73aba79c-4951-4794-9c5f-61a0c32649fa

## About

An Android app that reads the date from a photo of a food label and keeps a shared, expiration-sorted fridge list for roommates.

| Fridge (offline) | Item | Household | Insights |
|---|---|---|---|
| <img src="screenshots/fridge.png" width="200" alt="Fridge list with offline banner"> | <img src="screenshots/item.png" width="200" alt="Item detail"> | <img src="screenshots/household.png" width="200" alt="Household and activity feed"> | <img src="screenshots/insights.png" width="200" alt="Weekly insights"> |

Screenshots show sample data.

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

## My part (Arnav Batra)

This was a three-person project. My main pieces:

- **Offline queue:** changes are saved to Room first, retried on reconnect, and a banner counts what is still waiting to sync.
- **Item screen:** details, editing, mark used or discarded, and using one unit at a time.
- **Switching households:** the old household's shared items and activity are removed from the phone, while private items stay.
- **Firestore security rules:** the access model that protects shared data.

## One hard problem: locking down shared data

The first version of the security rules let any signed-in user read every household and invite code, and let any member change another member's entry. The difficulty was tightening this without breaking joining, because a person has to read a household before they are a member of it.

- A household can be fetched by id but never listed, and an invite code can be looked up but never listed.
- A user can add or remove only themselves. The name, invite code and creator cannot change.
- An invite code can only be created in the same batch as its household, by that household's creator (checked with `getAfter`).
- Items and activity are limited to members, and nobody can write an activity event as someone else.

The rules are in [firestore.rules](firestore.rules).

## Team

Arnav Batra, Tejal Kotalwar, Hriday Thakkar
