# Pawinder: debug package

Requirements: Android API 24+; signed debug APK; Android SDK Platform-Tools (ADB) on the operator computer.
Inspect package.json for revision, version and minimum SDK. Check APK SHA-256 against SHA256SUMS before installing.
Install on the selected test device: adb -s SERIAL install APK_FILENAME
Launch: adb -s SERIAL shell am start -n com.example.pawinder_11/.ui.main.MainActivity
For an update from the same debug signing key: adb -s SERIAL install -r APK_FILENAME. Never uninstall or clear app data for an update.
The default API URL is compiled into the APK. For an isolated fixture, build with -Ppawinder.serverBaseUrl=http://127.0.0.1:PORT/ and use ADB reverse. Do not send test credentials to production.
Debug package is for testing only; it is not a production release.
