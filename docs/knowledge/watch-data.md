# Getting data out of the watch
Last verified: 2026-12-29

Watch: Suunto 9 Peak Pro, with the Suunto app on Android.

- **FIT export works from the Suunto app**: open the workout, three dots, choose the format, then save it or open it in a compatible app.
  FIT keeps location, time, heart rate, power and cadence; GPX keeps only location, time and heart rate. A recording without GPS exports only as FIT.
  Source: https://www.suunto.com/en-ie/Support/faq-articles/suunto-app/what-type-of-files-can-i-export-from-the-suunto-app/
- **What a FIT file holds, and how the app reads it** (`run/Fit.kt`, `run/Track.kt`). Checked on 17 runs of public sample files against the library `fitdecode`:
  distance, time in motion, heart rate and climb agree. Only one of them is from a Suunto (Ambit 3); **no file of the 9 Peak Pro was read yet**.
  - That Suunto file writes the heart rate and the position in separate messages, has no pause event and no total distance, and its totals leave out the last lap.
    So a total of the watch is kept only when it agrees with the points (1 %; 3 % for the heart rate), else the points are right.
  - The step rate is written for one leg, sometimes with the half steps in another field: the app shows both legs. Its mean is over the time in motion,
    walking included, and agrees with `fitdecode`. The Ambit 3 sample has whole numbers for one leg, so steps of 2 per minute.
  - A silence of more than 10 s is a pause, told by the watch or not. The pace uses the time in motion; the best times use the clock, so a rest makes no record.
  - A run is known by its start: the same file twice gives one run.
  - Not read: files with several sports (triathlon), and old Garmin files with speed and distance packed in one field.
- **Unknown**: the type that the Suunto app gives to the file it shares. The app accepts `application/octet-stream` and the usual FIT types. If MeVsMe is not in the
  share list, save the file and use Import, which accepts any file.
- **The Suunto Cloud API is not open to personal use.** Source: https://apizone.suunto.com/
- **The Strava API needs a paid subscription** for new developers since June 2026.
  Source: https://www.techrepublic.com/article/news-strava-api-scraping-crackdown/
- **Health Connect: unknown.** No Suunto page found that says what its app writes there. To test on the phone.
- **Pool swimming**: the watch computes distance from the pool length set before the swim.
  Source: https://www.suunto.com/en-sg/Support/Product-support/suunto_9_peak_pro/suunto_9_peak_pro/recording-an-exercise/swimming/
  Not checked yet: what a pool swim's FIT file contains.
