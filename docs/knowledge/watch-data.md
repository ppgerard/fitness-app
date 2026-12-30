# Getting data out of the watch
Last verified: 2026-12-29

Watch: Suunto 9 Peak Pro, with the Suunto app on Android.

- **FIT export works from the Suunto app**: open the workout, three dots, choose the format, then save it or open it in a compatible app.
  FIT keeps location, time, heart rate, power and cadence; GPX keeps only location, time and heart rate. A recording without GPS exports only as FIT.
  Source: https://www.suunto.com/en-ie/Support/faq-articles/suunto-app/what-type-of-files-can-i-export-from-the-suunto-app/
- **What a FIT file holds, and how the app reads it** (`watch/Fit.kt`, `run/Track.kt`). Checked on 17 runs of public sample files against the library `fitdecode`:
  distance, time in motion, heart rate and climb agree. Only one of them is from a Suunto (Ambit 3).
  - **A run of the 9 Peak Pro, exported by the Suunto app, reads right** (2026-12-29): distance, time, heart rate, highest heart rate and climb are those
    that the Suunto app wrote in the file, and the step rate differs by 1 per minute, from its rounding. It has a point each second, a time zone, and a lap of 2 seconds at the end, which the app leaves out.
  - A trail run is a run with another "sub sport" (3), by the FIT format. The road run of the 9 Peak Pro gives none. Not checked on a real trail of the watch.
  - The heart rate zones set on the watch are in a field added by Suunto to the totals, `hr_zone_lower_limits`: where each of the five starts. The app reads it.
  - The file also holds what the app does not read: the power, the VO2max estimated by the watch, the temperature.
  - That Suunto file writes the heart rate and the position in separate messages, has no pause event and no total distance, and its totals leave out the last lap.
    So a total of the watch is kept only when it agrees with the points (1 %; 3 % for the heart rate), else the points are right.
  - The step rate is written for one leg, sometimes with the half steps in another field: the app shows both legs. Its mean is over the time in motion,
    walking included, and agrees with `fitdecode`. The Ambit 3 sample has whole numbers for one leg, so steps of 2 per minute.
  - A silence of more than 10 s is a pause, told by the watch or not. The pace uses the time in motion; the best times use the clock, so a rest makes no record.
  - A run is known by its start: the same file twice gives one run.
  - Not read: files with several sports (triathlon), and old Garmin files with speed and distance packed in one field.
- **Unknown**: the type that the Suunto app gives to the file it shares. The app accepts `application/octet-stream` and the usual FIT types. If MeVsMe is not in the
  share list, save the file and use Import, which accepts any file.
- **intervals.icu gives the files of the watch back, for free** (`watch/IntervalsIcu.kt`, decision 0007). Suunto, Garmin, Polar, Coros and Wahoo send it their files; its description is at https://intervals.icu/api/v1/docs.
  - The list of the activities since a day, then the original file of each one, compressed. A personal key (Settings > Developer Settings there), 5000 requests a day.
    Sources: https://forum.intervals.icu/t/api-access-to-intervals-icu/609, https://forum.intervals.icu/t/intervals-icu-api-integration-cookbook/80090
  - What came to it from Strava is not given out. Connect Suunto there, not Strava.
  - Checked with invented answers and with a wrong key on the true website. **Not checked with a true account**: that a file of Suunto comes back whole, zones included, is said by its users only.
- **The Suunto Cloud API is not open to personal use.** Source: https://apizone.suunto.com/
- **The Strava API needs a paid subscription** since 30 June 2026. With one, an app can read the activities of its own developer only ("Single Player Mode"): each friend would need the same.
  Sources: https://www.techrepublic.com/article/news-strava-api-scraping-crackdown/, https://communityhub.strava.com/insider-journal-9/an-update-to-our-developer-program-13428
- **Health Connect: unknown.** No Suunto page found that says what its app writes there; a blog says workouts, distance and heart rate, without the route
  (https://askvora.com/blog/does-suunto-sync-with-apple-health). It is the only automatic way without an account nor a server. To test on the phone.
- **Pool swimming**: the watch computes distance from the pool length set before the swim.
  Source: https://www.suunto.com/en-sg/Support/Product-support/suunto_9_peak_pro/suunto_9_peak_pro/recording-an-exercise/swimming/
- **What the FIT file of a pool swim holds** (`swim/Lengths.kt`): the size of the pool, and one message for each length, with its start and its duration.
  Suunto describes the same messages, always "active": none for a rest. Source: https://apizone.suunto.com/fit-description
  - Checked on two public files of Garmin watches (25 m and 50 m pools): distance and time are those of the watch. **No file of a Suunto pool swim was read yet.**
  - A rest is what is left between two lengths, from 3 s. One of the two watches rounds each start down, so its starts fall behind by up to 25 s over 1000 m:
    the end of a set is its start plus the durations of its lengths. The rests then agree with the stop and start events of the watch within 3 s.
  - The risk with the Suunto: if it puts the time at the wall inside the next length, that length looks very slow and no rest shows. To check on the first real file.
  - A length of 25 m measured by the wrist is wrong by a few seconds now and then (20 s after 33 s): a best time over 50 m is the least reliable.
  - Without its lengths, a swim keeps its totals only. Open water (sub sport 18) is refused.
