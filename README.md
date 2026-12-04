# Sorted

A daily operating system for Android, built on the five modules from RoutinexLab's
"Give Me 37 Minutes, And I'll Make You Dangerously Organized":

1. **Command center**: capture anything in two seconds; process with do / defer / delegate / delete.
2. **Launch sequence**: five morning steps, with a one-hour clock to begin your mission.
3. **Cockpit**: room-by-room setup checklist, default positions, 21-day tracker.
4. **Shutdown protocol**: six evening steps ending in the release statement.
5. **Weekly calibration**: terrain map with a 30% margin check, elimination round, system audit, identity check.

Extras: home-screen widget (today's mission + one-tap capture), share-to-capture from any app,
and reminders for launch, shutdown and Sunday calibration.

## Build
Every push to `main` builds `Sorted.apk` in GitHub Actions (Actions tab → latest run → Artifacts).
APKs are signed with the committed `app/sorted-debug.jks` so updates install over each other.
That key is for personal sideloading only; don't use it for a Play Store release.
