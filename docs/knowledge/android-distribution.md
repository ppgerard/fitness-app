# Installing the app outside the Play Store
Last verified: 2026-12-29

- Since 30 September 2026, Brazil, Indonesia, Singapore and Thailand require apps to be registered by a verified developer.
  Google extends this worldwide "in 2027 and beyond"; press reports give January or March 2027.
  Source: https://support.google.com/android-developer-console/answer/16561738
- Where the rule applies, an unregistered APK installs in two ways:
  - "Allow apps from unverified developers" on the phone: a 24-hour wait the first time. If it is turned off, updates fail.
    Source: https://support.google.com/android/answer/17588095?hl=en
  - by USB (adb), with no wait.
- A free "limited distribution" account needs no ID, but each phone must be authorised. Google's pages disagree on the limit, 20 or 50 phones.
  Source: https://support.google.com/android-developer-console/answer/17131204
- Android accepts an update only if it is signed with the same key as the installed app. A lost key means uninstalling, which deletes the data.
