# Estimated 1RM
Last verified: 2026-12-29 (both papers read)

The app uses Epley's formula: 1RM = weight x (1 + reps / 30), and the weight itself for a single rep.
Code: `oneRepMax` in `gym/Records.kt`.

- Origin: B. Epley, "Poundage chart", in Boyd Epley Workout, Body Enterprises, Lincoln, 1985, p. 86. A chart from a book, without data. Hence the two checks below.
- Reynolds, Gordon and Robergs, "Prediction of one repetition maximum strength from multiple repetition maximum testing and anthropometry",
  J. Strength Cond. Res. 20(3), 584-592, 2006. 70 adults, chest press and leg press, 20 more to check. From sets of 5 reps the usual formulas differ little;
  all are less accurate from 10 reps, and no more than 10 reps should be used in a linear formula.
- Mayhew, Johnson, LaMonte, Lauber and Kemmler, "Accuracy of prediction equations for determining one repetition maximum bench press in women before and after
  resistance training", J. Strength Cond. Res. 22(5), 1570-1577, 2008. The same formula (named Welday there), up to 10 reps: mean error +0.5 % before training
  and -0.7 % after, standard deviation 10 % of the 1RM.

What it means for the app:
- Only sets of 10 reps at most are used. The error of one estimate is about 10 %: the curve shows a trend, not a value to load on the bar.
- The formula wants the reps up to failure. They are the reps done plus the RIR logged. A set without RIR is taken as done to failure: its estimate is too low if it was not.
- RIR as "reps left before failure": Zourdos et al., "Novel resistance training-specific rating of perceived exertion scale measuring repetitions in reserve",
  J. Strength Cond. Res. 30(1), 267-275, 2016 (reference found, paper not read).
- No estimate for bodyweight exercises (the weight of the body moved is not known) nor for timed ones.
