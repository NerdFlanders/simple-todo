# Simple Todo

A small, offline Android reminder app built with Kotlin, Jetpack Compose, Material 3, and Room. Supports Android 8.0 and newer.

## Use

The app opens with the reminder field focused and the keyboard ready. Write a reminder, choose its date/time, and tap the check button. The time selector opens a clock dial: tap an hour, then a minute, and confirm with **OK**. A confirmation appears, the text clears, and the chosen schedule stays in place for the next reminder.

Use the top-right list icon to see overdue reminders first, then upcoming reminders, each in ascending scheduled order. Completed reminders have their own bottom section. You can complete or permanently delete reminders; deletion asks for confirmation. Back returns to entry and preserves your draft.

The initial schedule is the next future five-minute slot. Past schedules are allowed but do not trigger an immediate alert. Empty reminders cannot be saved.

## Build and run

Install JDK 17 and the Android SDK (platform 35, build-tools 35.0.0, platform-tools), or open the project in Android Studio and use its SDK setup. Accept the SDK licenses. Set `JAVA_HOME` and `ANDROID_HOME`, or configure Android Studio and an ignored `local.properties` containing `sdk.dir`.

In PowerShell from the repository:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The installable debug APK is `app\build\outputs\apk\debug\app-debug.apk`. Connect an Android phone with USB debugging enabled, or start an Android Studio emulator:

```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat :app:connectedDebugAndroidTest
```

Instrumentation tests exercise Room persistence, launch keyboard visibility, navigation, repeated entry, and confirmed deletion. The notification delivery test requires notifications and exact alarms enabled (otherwise it is skipped); it removes only the reminder it creates. To manually check alerts, add a reminder a few minutes ahead, enable the requested access, background the app, and verify the notification and its list-opening tap action. Also check denied permissions, exact-alarm fallback, completion/deletion cancellation, reboot restoration, keyboard visibility, small screens, and large fonts on a real device.

## Notifications and privacy

No account, internet access, or sync is used. Reminders stay in the app's local database; uninstalling removes them. Android backup is disabled. Notification text is hidden on the lock screen when Android honors private notification visibility.

Future reminders use exact alarms when permitted. Android 13+ requires notification permission; Android 12+ may require special exact-alarm access. The app saves reminders even when access is denied, clearly reports disabled notifications or approximate timing, and offers an **Enable alerts** action. Exact-alarm access opens Android settings. A disabled reminder notification channel must also be enabled there.

Without exact access, Android's battery management can delay an alert. Even with exact access, force-stopping the app, device power state, notification settings, and manufacturer restrictions can prevent delivery. Reopen the app after force-stop or changing access to restore future alarms. Reboot and clock/timezone changes also reconcile future reminders; past reminders do not produce catch-up alerts. Completing/deleting cancels alarms and any displayed notification.

The selected local date/time is converted to a fixed instant when saved. Existing reminders retain that instant across timezone changes and are displayed in the device's current timezone. Nonexistent local times during daylight-saving transitions are rejected; ambiguous times use the earlier offset. Recurrence, editing, undo-completion, and cloud sync are intentionally out of scope.
