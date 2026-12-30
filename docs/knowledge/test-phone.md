# Test phone
Last verified: 2026-12-29

- POCO X6 5G, Android 16 (API 36), Xiaomi HyperOS 3.0.
- The rest alert of 0.2.0 failed on it: no vibration with the screen off (2026-12-29). It relied on the system's alarm clock to wake the app, and on a notification to vibrate.
  Which of the two HyperOS blocked is not known.
- Since 0.2.1 the app stays awake during the rest (foreground service) and vibrates by itself, as an alarm: silent mode and the settings of the notifications
  have no effect on it. The alarm clock is kept for when the service is stopped. It works on this phone (2026-12-29).
- The lock screen shows the time left, on this phone too. If it does not on another Xiaomi: there is a switch per app for notifications on the lock screen, and others for the start in the background ("Autostart")
  and the battery ("No restrictions"). The app cannot read these switches, so it does not speak of them; its own settings show a link only when its notifications are off.
  The names come from guides found on the web, not checked on the phone. `INSTALL.md` tells them.
