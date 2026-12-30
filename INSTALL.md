# Install the app

[En français](INSTALL.fr.md)

You need a phone with Android 8.0 or newer. There is no iPhone version.

## Install
1. On the phone, open the [last version](https://github.com/ppgerard/fitness-app/releases/latest). Under "Assets", tap the file that ends in `.apk`.
2. Open the file once it is downloaded. Android asks if your browser may install apps: allow it, go back, and tap Install.
3. Android may warn you that the app does not come from the Play Store. This is normal for an app shared directly. Only install it from this page.

If the phone refuses:
- **Samsung**: turn off Settings > Security and privacy > Auto Blocker, install, then turn it on again.
- **"Apps from unverified developers"**: some countries ask for this setting, and more will in 2027. Android makes you wait 24 hours the first time. [Google explains it here](https://support.google.com/android/answer/17588095).

## First steps
- Allow the notifications: they show the rest between two sets on the lock screen.
- In the settings (top right), choose kg or lb, and hide the tabs you do not need. The app is in English or in French, as your phone; you can choose there too.
- **Gym**: create a routine and its workouts, or start an empty workout. More than 60 exercises are there, and you can add yours.
- **Runs and swims**: see below.

**Xiaomi, Redmi and POCO**: these phones can stop an app when the screen is off. If the end of a rest does not make the phone vibrate, open Settings > Apps > Manage apps, choose this app,
turn on "Autostart", and set the battery saver to "No restrictions". The names change a little from one version to another.

## Add your runs and swims
The app reads the FIT file that your watch records. Only swims in a pool are read.
- **Suunto**: in the Suunto app, open the activity, then the three dots, and save the FIT file on the phone. Then tap Add here and choose it.
- **Garmin**: on the Garmin Connect website, open the activity, then the gear, and choose "Export Original". Unzip the file, then tap Add here and choose the `.fit` file.
- **Other watches**: any FIT file should work. Tell us if one does not.
- **No watch**: tap Add, then "Enter by hand".

To get them without exporting each file, set up the automatic import once: Settings > Automatic import. It goes through a free account on [intervals.icu](https://intervals.icu), linked to the app of your watch, and the page tells you each step.
Your key opens that account: type it in this app only, and send it to nobody.

## Update
When there is a new version, the app says so above the tabs. Tap Download, open the file, and tap Install: it goes over the old one, and your data stays.
The cross hides the message for a week. In Settings > About, you see your version, and can download the last one.

**Never uninstall the app to update it: that deletes your data.**

## Your data
What you log stays on your phone, and nobody else can see it. So nobody can give it back to you if you lose the phone.
Now and then, use Settings > Backup > Export, and keep the file somewhere else. On a new phone, install the app and use Restore.

The app uses the internet for the map behind a run, which you can turn off in the settings, for the automatic import if you set it up, and to ask GitHub once a day if there is a new version.
With this import, your runs and swims are also on intervals.icu, in your account.

## Tell us what you think
This is an early version, and your remarks decide what comes next. Write to the person who sent you here, or [open an issue](https://github.com/ppgerard/fitness-app/issues) if you have a GitHub account.
All remarks help: what is unclear, what is missing, what you never use. For a problem, please give:
- your version (Settings > About) and your phone;
- what you did, and what happened;
- a screenshot, if there is something to see. Do not post your backup file in public: it holds all your data.
