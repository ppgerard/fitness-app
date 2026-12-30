# Running formulas
Last verified: 2026-12-29 (abstracts and pages read, not the full papers unless said)

Code: `run/Vma.kt`, `run/Progress.kt`.

## VMA from a 6-minute test
VMA (km/h) = metres run in 6 minutes / 100. This is only the mean speed of the test, in another unit.
Why 6 minutes: a runner holds the speed at VO2max for about 6 minutes on average, with a large spread between runners (coefficient of variation about 25 %).
Billat and Koralsztein, "Significance of the velocity at VO2max and time to exhaustion at this velocity", Sports Med. 22, 90-108, 1996 (PMID 8857705).

## VMA estimated from a best time
Riegel's formula: T2 = T1 x (D2 / D1)^1.06. It gives the distance the same runner would cover in 6 minutes, then the VMA as above.
- Riegel, "Athletic records and human endurance", American Scientist 69, 285-290, 1981 (PMID 7235349). Paper not read: the formula and its range,
  efforts of 3.5 to 230 minutes, come from https://en.wikipedia.org/wiki/Peter_Riegel.
- Vickers and Vertosick, "An empirical study of race times in recreational endurance runners", BMC Sports Sci. Med. Rehabil. 8, 26, 2016 (PMID 27570626),
  2303 runners: right on average up to the half marathon, too fast for the marathon.

What the app does with it:
- Only best times of 3.5 minutes at least, and up to the half marathon, of the last 90 days. The highest estimate counts: a run that was not all out gives one that is too low.
- The last test wins, unless a later run gives a higher estimate. An estimate is always written with "≈" and "estimated", with the time it comes from.
- Trail runs are left out: the hills slow the pace, so the estimate would be too low.
- Not covered: a distance measured wrong by the GPS gives a best time, and so an estimate, that is too good.

## VO2max
VO2max (ml/kg/min) = 3.5 x VMA. Léger and Mercier, "Gross energy cost of horizontal treadmill and track running", Sports Med. 1, 270-277, 1984 (PMID 6390604):
VO2 = 3.5 x speed on a track, between 8 and 25 km/h. It takes an average running economy, so it is shown as an approximation.

## Heart rate zones
The app takes the zones set on the watch, from its last file (`watch-data.md`): chosen by the user on 2026-12-29, for now. They change in the app when they change on the watch.
The time in each zone then agrees with the count of the watch within 14 s on a run of 29 minutes. The watch writes the heart rate every 1 or 2 seconds: each value holds until the next one, 10 s at most.
Without zones in the file, zones 1 to 5 start at 50, 60, 70, 80 and 90 % of the highest heart rate. From Edwards, The Heart Rate Monitor Book, 1994 (book not read; zones as reported in
https://pmc.ncbi.nlm.nih.gov/articles/PMC12081865/). The highest heart rate is the one held for 10 seconds in a run, to leave out jumps of the sensor on the wrist, or the one typed by the user.

**Better zones, later**: they say something about the effort when they hang on the two thresholds of the runner, not on fixed percents.
- Suunto describes its five zones from the heart rate at the anaerobic threshold: zone 2 from 83 %, 3 from 89 %, 4 from 94 %, 5 above it; the aerobic threshold is between zones 2 and 3.
  The threshold is the mean of the last 20 minutes of 30 minutes as fast as possible.
  Source: https://www.suunto.com/en-si/sports/News-Articles-container-page/Figure-out-your-training-zones-and-supercharge-your-fitness/ .
  The guide of the 9 Peak Pro speaks of percents of the highest heart rate instead, without numbers.
- "Towards Accurate Reference Values for Heart Rate and Speed Zones by Aerobic Fitness and Sex in Long-Distance Runners", Sports, 2026 (PMID 41590971, abstract read): 1411 trained runners on a treadmill.
  The first threshold is at 85.1 ± 4.6 % of the highest heart rate, the second at 93.5 ± 2.5 %. So zone 5 at 90 % begins below the second threshold of most runners,
  and zone 3 at 70 to 80 % is still below the first one.

## Pace on the curve
Measured on 100 m of the distance written by the watch, at both ends of the run too. What is before the second distance of the watch is left out: the 9 Peak Pro writes no distance for 8 seconds, then 34 m at once,
which gave a false 4:27 /km at the start of the first real run. The same run in two other apps (2026-12-29): the kilometres agree within 1 s. The Suunto app draws the speed computed by the watch,
smoothed, against the time: it starts at 8:20 /km, as the smoothing has to catch up. Strava computes its own on shorter pieces: more peaks. No curve is the true one; the kilometres are.

## Metres per heartbeat
Distance / (mean heart rate x time in motion). It puts the pace against the heart rate in one number, for runs of 10 minutes at least.
- The same ratio is the "efficiency factor" of J. Friel, a coach: https://www.trainingpeaks.com/blog/the-efficiency-factor-in-running/. He compares only similar runs. No study of its validity found.
- Vesterinen et al., "Heart rate-running speed index may be an efficient method of monitoring endurance training adaptation", J. Strength Cond. Res., 2014 (PMID 24345970):
  45 recreational runners over 28 weeks. A near index, not the same one, follows the change of the peak treadmill speed (r = 0.43 to 0.61).
So the curve shows a trend over weeks, and one run says little: hills, heat and intervals move it. Trail runs are left out of it.
