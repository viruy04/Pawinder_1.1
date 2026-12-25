# PZ-06: measurement protocol
Actual test on 2026-12-25. Git source versions in plan.txt; no production API/DB access.
1. In two separate clean checkouts of accepted/candidate commits copy Pz06PerfTest.java into app/src/androidTest/java/com/example/pawinder_11/.
2. Run gradlew.bat --offline "-Ppawinder.serverBaseUrl=http://127.0.0.1:18066/" :app:assembleDebug :app:assembleDebugAndroidTest. Verify SHA-256 files; new builds may differ bytewise.
3. In a new dedicated directory start Node 24 fixture.cjs (fresh pets.sqlite; 60 items) on 127.0.0.1:18066. Use a fresh Android 12 test-only AVD, 2 cores/2048MiB, not any personal device. adb -s SERIAL reverse tcp:18066 tcp:18066. Verify emulator name.
4. Install each app and test APK on that AVD, force-stop and reset ONLY synthetic test packages. adb -s SERIAL shell am instrument -w -r -e class com.example.pawinder_11.Pz06PerfTest -e revision FULL_SHA com.example.pawinder_11.test/androidx.test.runner.AndroidJUnitRunner. Preserve raw output.
5. node gate.cjs . reads the actual raw logs, recomputes/checks p95/IDs/counts and writes results.json. See ../docs/QUALITY-GATE-v2.md. No failure status is removed; fixture does not establish live backend or UI performance.
