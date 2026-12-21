# Camiguin Market

Android app for Camiguin Market (`ph.camiguin.market`).

## Repo files

- `firebase.json`: Firebase deploy config.
- `.firebaserc`: default Firebase project (`camiguin-market-946d0`).
- `firestore.rules`: Firestore security rules.
- `firestore.indexes.json`: composite indexes for listings and chats.

## Requirements

- Node.js 24 (Firebase CLI v16 does not run on Node 20)
- Firebase CLI (`npm install -g firebase-tools`)
- Android SDK and JDK 17
- A Cloudflare R2 bucket
- A Cloudinary account

## Setup

1. Clone the repo and go to the project folder.
2. Create a `.env` file in the project root. Fill these keys:
   - `FIREBASE_PROJECT_ID`
   - `FIREBASE_STORAGE_BUCKET`
   - `R2_ACCOUNT_ID`
   - `R2_ACCESS_KEY_ID`
   - `R2_SECRET_ACCESS_KEY`
   - `R2_BUCKET_NAME`
   - `R2_PUBLIC_URL`
   - `CLOUDINARY_CLOUD_NAME`
   - `CLOUDINARY_API_KEY`
   - `CLOUDINARY_API_SECRET`
   - `CLOUDINARY_UPLOAD_PRESET`
   - `ANDROID_PACKAGE_NAME`
3. Download `google-services.json` from the Firebase Console (Project settings > Your apps > Android app) and put it in `app/`. Do not commit it.
4. Log in to Firebase and select the project:
   ```
   firebase login
   firebase use camiguin-market-946d0
   ```
5. Deploy rules and indexes:
   ```
   firebase deploy --only firestore
   ```
6. R2: in the Cloudflare Dashboard, open R2 > Manage R2 API Tokens and create a token with Object Read & Write. Put its Access Key ID and Secret Access Key in `.env`. Enable public access (`r2.dev`) for the bucket.
7. Cloudinary: create an unsigned upload preset and put the cloud name, API key, API secret, and preset name in `.env`.

## Notes

- Never commit `.env`, `google-services.json`, or keystore files.
- The Android emulator `camiguin_api33` is available for local testing.
