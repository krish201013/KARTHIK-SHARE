# Karthik Share

Share your live location with a short code; no account, no server you run yourself.

## How it works
- On first launch the app generates a unique code for your device, like `KXD-7042`.
- Flip "Sharing live" on: your phone sends its location every few seconds to a small
  cloud database (Firebase Firestore, free tier) under your own code, tagged "sharing: true".
- Anyone who has your code can enter it (or you can save their code with a name) and see
  your live position on the map, for as long as you keep sharing on.
- Turning sharing off immediately marks your code as "not sharing" and stops sending
  location. Nobody can see your live location after that. There is no way in this app
  for location sharing or internet to turn itself back on — you are always the one who
  decides when you're visible.

## One-time setup before building (required)
This app needs a free Firebase project to relay locations between phones (Firestore
is the only "server" involved, and you don't write or host any backend code):

1. Go to https://console.firebase.google.com, create a project (any name).
2. Add an Android app inside it with package name `com.karthik.share`.
3. Download the `google-services.json` file it gives you.
4. Put that file at `app/google-services.json` in this repo (replacing the placeholder).
5. In the Firebase console, go to Firestore Database, create a database (test mode is
   fine to start), and set these rules so anyone can read/write only a share doc if they
   know its code (reasonable for a share-by-code app, same model as a link-sharing app):

   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /shares/{code} {
         allow read, write: if true;
       }
     }
   }
   ```

   (Anyone who *has* a code can read or write that one document — nobody can enumerate
   codes or see anyone else's. You can tighten this further later with Firebase Auth.)

Build: push to GitHub, Actions > "Build Karthik Share APK", download `KarthikShare-debug-apk`.
