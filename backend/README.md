# Backend (Android emulator)

The Android emulator calls the Spring Boot API at `http://10.0.2.2:8080`.
Run the backend from the project root before registering in the app:

```powershell
.\gradlew.bat :backend:bootRun
```

The backend writes user profiles to Firestore and attempts to create the matching
Firebase Authentication user. It needs credentials for the `habtrix-4008f` Firebase
project. The simplest option: download the service-account key (Firebase Console →
Project settings → Service accounts → Generate new private key) and put the
`*firebase-adminsdk*.json` file into `backend/src/main/resources/`. It is picked up
automatically and is git-ignored, so it never gets committed.

Without that file the backend stops at startup with "No Firebase credentials found",
and the app then only saves the registration locally on the phone.

You can also keep the JSON elsewhere and point to it for the current PowerShell
session like this:

```powershell
$env:FIREBASE_CONFIG_PATH = 'C:\path\to\service-account.json'
.\gradlew.bat :backend:bootRun
```

Alternatively, set up Google Application Default Credentials for the project and
leave `FIREBASE_CONFIG_PATH` unset. `FIREBASE_PROJECT_ID` can override the default
project ID. If startup reports missing credentials, configure one of these options
before launching the backend. A local-only account created while the API was down
is not automatically uploaded; register that account again in the app after the
backend is running to create it in Firebase.
