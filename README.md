# BY IM Pay — Android + Backend Starter (v1.2)

## Included
- `app/`: Android Kotlin + Jetpack Compose prototype.
- `backend/`: Node.js + TypeScript sandbox API.
- `backend/sql/schema.sql`: initial PostgreSQL schema.

## Important
The QR shown in the Android app and backend is a demo payload, **not QRIS**. It cannot accept payments or move money. The backend stores data in memory and is not production-ready.

## Android
Open this folder in Android Studio, sync Gradle, then Build > Build APK(s).

Or push this folder as the root of a GitHub repository: the "Build" workflow produces a debug APK artifact.

The Android app works offline and is not yet connected to the backend.

## Backend
See `backend/README.md`. Requires Node.js 20+ and npm.

## Real QRIS
Requires an approved merchant account with a licensed payment provider/acquirer and provider-specific server-side integration. No KTP/age verification bypass is included.
