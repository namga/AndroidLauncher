# Niagara-style Launcher

A minimal Android home screen in the spirit of Niagara Launcher: a clock, a search box,
and a plain alphabetical list of every installed app. Long-press an app to pin it to the top.

## Build

1. Open the `NiagaraStyleLauncher` folder in Android Studio (Ladybug or newer).
2. Let Gradle sync, then run the `app` configuration on a device or emulator (Android 8.0+).
3. On the device, press Home and choose **Launcher** (select "Always" to make it the default).

## Notes

- Pinned apps are stored locally with SharedPreferences.
- Typing in the search box filters the list; pressing Enter opens the first match.
- Back clears the search instead of leaving the launcher.
- Known gaps compared to the real Niagara: no swipe gestures, no widgets, no hidden-app
  list, no gesture-based search, and no icons in the list (the adapter receives them but
  the layout shows text only).
