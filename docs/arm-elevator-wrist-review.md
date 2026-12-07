# Arm / Elevator / Wrist: Changes Needed for Limits, States and the Mechanism2d Drawing

**Intended robot.** An **arm** pivots at the base, 0° to 90°. The arm carries the **elevator**, whose carriage travels from 0.5 m to 2.0 m. The carriage carries the **wrist**, -90° to about 135°, measured from the elevator.

**Legend:**

- ~~struck through~~ with [x] = done
- **◐ Partly done** = some of the item is finished
- **🆕** = a new item, or a correction found in the latest review

---

## Progress update — 2026-12-07 (branch `superstructure-changes`)

**What landed:**

- `IDLE` and `UNHOMED` now use `ElevatorConstants.kStowed` for their elevator height (5.4). **All 14 tests pass.**
- The sim pickup check now asks "is the intake tip within 2 in of the floor?" (`kPickupTipHeight`) instead of "is the arm below 0°?" (5.6). `ArmIOSim` gets the elevator height and wrist angle through suppliers; `Robot` now builds `wrist` before `arm` so it can pass them.

**Not seen working in sim yet.** No state puts the tip near the floor until the intake poses are fixed (5.4) and a state moves the wrist (5.1, 5.2). The elevator encoder also reads 0 m until homing runs (3.4).

**Still open in 5.6:** center the pickup box on `tipForward(...)`, and delete `ArmIO.hasGamePiece`.

---

## Progress update — 2026-12-03 (`main` at `32487e3`, "Formatting and touchups")

**What landed:**

- All section 2 constants.
- The wrist goal fix and the CAN ID fix.
- The new `SuperstructureVisualizer`, with the drawing code removed from the subsystems.
- The sim homing switch now trips.
- Intake and score motions now use their own state's arm angle.

**Tests: 11 of 14 passed at `32487e3`. After the two test fixes in 7.A/7.B, 13 of 14 pass.** The 3 that failed:

| Failing test | Real bug? | What to do |
|---|---|---|
| `everySuperstructureStateIsInsideTravel` | **Yes.** `IDLE` and `UNHOMED` still ask for an elevator height of 0 m. | Fix the data (5.4). |
| `wristTalonReallySendsTheGoal` | **No, the test was wrong.** The wrist was fixed differently from what I suggested: the interface method was renamed to `setGoalAngleDegrees` and `@Override` was added. That is a correct fix, but the test looked up the old name `setGoalDegrees`. | ✅ Test fixed (7.A). |
| `homingSwitchSitsAtTheBottomOfTravel` | **No, the test was too strict.** The switch is now set to trip 1 cm above the bottom (0.51 m). That is a reasonable physical choice and it makes homing work in sim. | ✅ Test fixed (7.B). |

**Biggest things still open:**

1. **The wrist still isn't part of the superstructure.** No state ever moves it, and no state moves the elevator except idle (5.1, 5.2).
2. 🆕 **The sim can no longer pick up game pieces.** With the arm limited to 0–90°, the old "arm angle below 0" test can never be true (5.6).
3. **`isHomed()` still always returns true** (4.2).
4. **The canvas is still 2 m tall** while the robot reaches 2.41 m (3.3).

How this was checked: I read every changed file and ran `./gradlew test` on `32487e3`. I did not run the simulator, so drawing statements come from reading the code. Anything I'm not sure about is marked **(unverified)**.

---

## 0. Robot geometry decisions (all answered)

| # | Question | Answer |
|---|----------|--------|
| D1 | Arm angle reference | 0° = elevator flat, pointing forward; 90° = straight up. |
| D2 | Wrist angle reference | Relative to the elevator. Its angle to the floor is `arm + wrist`. |
| D3 | What wrist 0° looks like | In line with the elevator. |
| D4 | Pivot height and wrist length | Pivot 8 in (0.2032 m) off the floor. Wrist 8 in, so it just touches the floor at arm 0°, wrist -90°. |
| D5 | Where the intake is | At the end of the wrist. Keep the game-piece logic; only its "can I reach?" test changes (5.6). |
| D6 | Can moves hit the floor, frame or bumper? | Floor: no (proved by a test). Frame and bumper: no, though the dimensions are estimates. |
| D7 | Where the arm pivot is front-to-back | 0.5 m behind the front bumper edge, so the pickup pose puts the intake tip on the bumper edge. |

---

## 1. Critical bugs

- [x] ~~**1.1 The wrist never moves.**~~ **Done.** `WristIO` now declares `setGoalAngleDegrees`, and `WristIOTalonFX` overrides it with `@Override`, so a misspelled name is now a compile error. The test needs updating to match (7.A).
- [x] ~~**1.2 The wrist and front-left drive share CAN ID 1.**~~ **Done.** The wrist is now ID 12.
  - Note: a back-right CANcoder is also ID 12. Phoenix devices of *different types* can share a number, so this is not a conflict (I'm fairly confident, but haven't tested it on hardware). Using 23 instead would avoid the question.
- [x] ~~**1.3 Arm, elevator and wrist all draw on the same line.**~~ **Done.** One `SuperstructureVisualizer` now draws a separate elevator line and wrist line.

---

## 2. Limits and constants (`Constants.java`)

- [x] ~~**2.1 Arm travel 0°–90°.**~~ Done.
- [x] ~~**2.2 Arm intake preset in range.**~~ Done: 5°.
- [x] ~~**2.3 Wrist travel -90°–135°.**~~ Done.
  - **◐** The comment above it (`Constants.java:65`) still says "Zero is horizontal". It should say "Zero is in line with the elevator" (D3).
- [x] ~~**2.4 Wrist length 8 in, renamed constants, `RobotGeometry`.**~~ Done: `kWristLength`, `kWristMass`, `kWristKG`…
- [x] ~~**2.5 Elevator max 2.0 m.**~~ Done.
- [x] ~~**2.6 Elevator stowed preset.**~~ Done: `kStowed = kMinHeight`.
- [x] ~~**2.7 Homing switch height.**~~ Done: 0.51 m, so the switch trips 1 cm above the bottom (`Constants.java:244`). This is a valid choice; see 7.B for the test.
- **◐ 2.8 Drawing constants.** `VisualizerConstants` now exists (`Constants.java:206`). Leftovers to delete:
  - 🆕 `ElevatorConstants.kCarriageAngle` (`:248`) is no longer used.
  - 🆕 `VisualizerConstants.kEffectorLength` (`:211`) is not used.
  - `DriveConstants.kEffectorLength` (`:104`, commented "CAN ID") is still a stray copy.
  - 🆕 The orphaned comment "The stick-figure view…" (`:239`) in `ElevatorConstants` describes nothing now.

---

## 3. The Mechanism2d drawing

### 3.1 Target shape (unchanged, now implemented)

```
canvas
 └─ root "Arm Pivot"
     └─ ligament "Elevator"     angle = arm angle      length = carriage extension (0.5 .. 2.0 m)
         └─ ligament "Wrist"    angle = wrist angle    length = 8 in
```

Sanity checks to watch for in the sim:

| Arm | Elevator | Wrist | Drawing should show |
|-----|----------|-------|---------------------|
| 0° | 0.5 m | -90° | Elevator flat forward; wrist straight down; tip touching the floor |
| 90° | 2.0 m | 0° | Everything straight up; tip about 2.41 m above the floor |
| 90° | any | 90° | Wrist pointing straight back, horizontal |
| 0° | any | 135° | Wrist folded back up over the elevator at 45° |

### 3.2 One writer for the drawing

- [x] ~~**Add `SuperstructureVisualizer`.**~~ Done (`subsystems/SuperstructureVisualizer.java`).
- [x] ~~**Call it from `robotPeriodic()` after `Scheduler.getDefault().run()`.**~~ Done (`Robot.java:143-146`).
- [x] ~~**Add `Arm.getAngleDegrees()` and `Wrist.getAngleDegrees()`.**~~ Done.
- [x] ~~**Remove drawing code from Elevator, Arm and Wrist, and drop the `Elevator` constructor parameter.**~~ Done.
  - **◐** `Wrist`'s `Supplier<Pose2d>` constructor parameter (`Wrist.java:22`) is still unused and can go.
- 🆕 **3.2a The arm's at-goal state is invisible.**
  - The elevator line's angle comes from the arm, but its color only reflects `elevator.atGoal()` (`SuperstructureVisualizer.java:42`). An arm that is still swinging shows as "arrived".
  - Options: color the elevator line by `arm.atGoal() && elevator.atGoal()`, or add a short separate "Arm" ligament at the pivot with the arm's own color.
- 🆕 **3.2b Tidy-up.** The formatter split a trailing comment into seven lines of `// each` / `// ligament` / … (`SuperstructureVisualizer.java:42-48`). Move the comment above the line. The `// constructor takes Arm, Elevator, Wrist` placeholder comment (`:30`) can go.

### 3.3 Canvas size and pivot location

- [ ] **Canvas is still 4.0 m × 2.0 m** (`Constants.java:207-208`). The robot reaches 2.41 m above the floor, so a vertical, fully extended pose is drawn off the top. Use about **2.6 m × 2.6 m**.
- 🆕 **3.3a The pivot height is typed in twice.** `VisualizerConstants.kPivotY = 0.2 m` (`:210`) duplicates `RobotGeometry.kPivotHeight` (0.2032 m), and the numbers already differ by 3 mm. Set `kPivotY = RobotGeometry.kPivotHeight` so the drawing and the tests can't disagree.
- [ ] `kPivotX = 0.4 m` is fine: the robot reaches 0.2 m behind the pivot at most.
- [ ] Add a `"Floor"` root at (0, 0) with a flat ligament the width of the canvas, so "touches the floor" is visible.
- [ ] Optional: a goal ("ghost") mechanism drawn from the goals, to compare commanded and actual poses.

### 3.4 Start-of-sim drawing shows the carriage at 0 m

Unchanged. The sim encoder starts at 0 while the carriage is really at 0.85 m, so the elevator line is drawn at zero length until homing runs. Once 4.2/4.3 are done this clears up by itself at enable. Optionally, color the elevator differently while `!isHomed()`.

---

## 4. Elevator homing and travel enforcement

- [x] ~~**4.1 Homing can never finish in sim.**~~ **Done.** It was fixed by moving the switch to 0.51 m, so the sim's `position <= 0.51` test can now trip.
- [ ] **4.2 `isHomed()` always returns `true`** (`Elevator.java:81-83`).
  - The superstructure still skips `UNHOMED` on the first tick, so idle moves the elevator before the encoder is zeroed.
  - **Change:** keep an `m_homed` flag, set it in `acceptBottomLimit()`, and return it.
- [ ] **4.3 Nothing runs `home()` automatically.** Bind `inState(UNHOMED).and(RobotState::isEnabled).whileTrue(elevator.home())` in `Robot`.
- [ ] **4.4 Use `whenExited` instead of `whenCanceled` in `home()`** (`Elevator.java:67`). Whether `whenCanceled` runs when `.until(...)` ends the command is unverified; `whenExited` covers both endings.
- [ ] **4.5 Elevator soft limits** on the TalonFX. Enable the reverse limit only after homing.

---

## 5. Superstructure state handling

- [ ] **5.1 The wrist is still not part of the superstructure.**
  - `new Superstructure(elevator, arm)` (`Robot.java:61`) still has no wrist.
  - Nothing ever calls `wrist.goToAngle(...)`, so the wrist sits at its power-on angle forever, even though it can now move.
- **◐ 5.2 Each state should drive all three joints to *that state's* pose.**
  - [x] ~~Intake and score used `INTAKELOW`'s angle for every level.~~ Done: `intakeMotion(level)` and `scoreMotion(level)` now pick the matching state's arm angle.
  - [ ] They still move **only the arm**. The elevator height and wrist angle in each state are never used, except the elevator in idle.
  - [ ] `HOLDINGITEM` still has no motion.
  - [ ] `handoffMotion(level)` is still unused, and it ignores its `level` argument.
  - 🆕 **Simpler shape:** the three `switch` blocks repeat the same code four times each. One helper replaces all of them:

    ```java
    Command goToPose(SuperstructureState s) {
      return Command.parallel(
          m_arm.goToAngle(s.armAngle()),
          m_elevator.goToHeight(s.armDistance()),
          m_wrist.goToAngle(s.wristAngle()));
    }
    ```

    Then intake = `sequence(goToPose(s), roller in)` and score = `sequence(goToPose(s), roller out)`. Pass the `SuperstructureState` itself instead of a `char`, and the `l`/`m`/`h` switches disappear.
  - 🆕 **Copy-paste command names.** `scoreMotion('l')` is named `"IntakeLow"` and the others `"Intake Motion"` (`Superstructure.java:168-183`). Several intake levels share one name too. These names show up in the logs (`*/CurrentCommand`), so a score looks like an intake there.
- [x] ~~**5.3 Order of moves.**~~ Settled: parallel moves are safe for the floor (`noReachablePoseGoesBelowTheFloor` passes) and, per your estimate, for the frame.
- **◐ 5.4 Validate every state's numbers against the limits.**
  - [x] ~~`kUnhomed` and `kIdle` still use `Meters.of(0)`.~~ **Done:** both use `ElevatorConstants.kStowed`, so they follow the bottom stop. `everySuperstructureStateIsInsideTravel` passes.
  - The unused no-argument `SuperstructureData()` constructor still sets `Meters.of(0)`. Delete it.
  - Still recommended: check limits in the `SuperstructureData` constructor (throw on a bad value), and rename `armDistance` to `elevatorHeight`.
  - 🆕 **The intake poses can't reach the floor.**
    - All three intake states are `(wrist 90°, arm 45°, elevator 1.2 m)`, which puts the intake tip about **1.19 m** above the floor (from `SuperstructureGeometry.tipHeight`). Low, mid and high intake are also identical.
    - The values are in range, so no test fails, but a floor pickup needs roughly arm 0°, elevator 0.5 m, wrist -90°.
    - If "high" and "mid" mean a shelf or a human-player station, give them their real heights.
    - Suggested new test: the low-intake pose's `tipHeight` is within a few centimeters of 0.
- **◐ 5.5 Small bugs.**
  - [ ] `requestScore`'s `default` still requests `INTAKELOW` (`Superstructure.java:94`).
  - [ ] The D-pad still moves the elevator directly, bypassing the state machine (`RobotTeleop.java:55-57`).
  - 🆕 **Two buttons do the same thing, under a stale comment.** `faceDown` now requests score-low (`RobotTeleop.java:53`), the same as `rightTrigger` (`:49`), and the comment above it still says it turns to 90°. Pick one button for each action and fix the comment.
- **◐ 5.6 Sim "catch a game piece"**
  - [x] ~~The arm sim's hard stop is now 0°, so `m_model.getAngle() < 0` can never be true.~~ **Done:** replaced by `tipNearFloor()`, which checks `tipHeight(...)` against `ArmConstants.kPickupTipHeight` (2 in).
  - [x] ~~`ArmIOSim` needs the elevator extension and wrist angle as suppliers.~~ **Done:** `elevatorHeightMeters` and `wristAngleDegrees`, passed through `Arm`'s constructor.
  - [ ] Center the pickup box on `SuperstructureGeometry.tipForward(...)` instead of `kHalfLength` (`ArmIOSim.inReach`). Use `kIntakeReach` and `kIntakeWidth` for its size.
  - [ ] Cleanup: the unused `public boolean hasGamePiece = false;` in `ArmIO` is still there.
  - Pickup can't be seen in sim until an intake state puts the tip on the floor (5.4) and moves the wrist (5.1, 5.2).
  - Optional: move the roller and beam break to the wrist classes, since that's where the intake is.

---

## 6. Physics and feedforward (lower priority; affects tuning, not limits)

No changes yet. These are still worth doing once the team tunes:

- [ ] **6.1** Elevator gravity is about `kG · sin(arm)` on a pivoting elevator. Use `MotionMagicVoltage.withFeedForward(...)` with `Slot0.kG = 0`.
- [ ] **6.2** The arm sim still models a 20 in, 3 kg rod (`ArmConstants.kArmLength/kArmMass`). The real load is the whole elevator plus the wrist.
- [ ] **6.3** Wrist gravity should use `cos(arm + wrist)`, not `cos(wrist)`. This affects the TalonFX `Arm_Cosine` config and `WristIOSim`.
- [ ] **6.4** How the arm and wrist know their real angle at power-on: absolute encoder, known start pose, or homing.
- [ ] **6.5 (unverified)** `goToAngle`/`goToHeight` compare against the `m_goal` field, which may still hold the previous goal on the first check.

---

## 7. Tests

`./gradlew test`. The files are `MechanismLimitsTest`, `HardwareWiringTest` and `SuperstructureGeometryTest`. The math is in `SuperstructureGeometry`.

**Today: 14 run, 14 pass** (as of 2026-12-07 on `superstructure-changes`). The last failure was a real bug, fixed in 5.4. Two earlier failures were problems in the tests themselves, now fixed:

- [x] ~~**7.A `wristTalonReallySendsTheGoal` looks for the wrong method name.**~~ **Done:** replaced by `wristTalonReplacesEveryWristIOMethod`, which checks every default method in `WristIO` without naming any of them. Verified that it still fails if the override is deleted. It asks for `setGoalDegrees`, but the fix renamed the interface method to `setGoalAngleDegrees`, so the test now throws `NoSuchMethodException`.
  - Change the lookup to `setGoalAngleDegrees`.
  - Better: make the test name-independent. Check that *every* method `WristIO` declares is also declared in `WristIOTalonFX`. Then a future rename can't fool it.
  - Since `@Override` is now in place, the compiler already guards this; the test is a second line of defense.
- [x] ~~**7.B `homingSwitchSitsAtTheBottomOfTravel` is too strict.**~~ **Done:** now allows 0 to 2 cm above `kMinHeight`. Verified that it still fails with the old 1 cm switch height. It requires exactly `kMinHeight`, but a switch that trips a little above the hard stop is normal and is what the code now does.
  - Change it to: `kMinHeight <= kBottomLimitHeight <= kMinHeight + 2 cm`.
  - The 2 cm window is my suggestion; it should match how far above the stop the real switch trips.
- [ ] **Test 6 (drawing math)** can be written now that `SuperstructureVisualizer.wristDrawingDegrees` exists. It is package-private, so put the test in `first.robot.subsystems`. Use the table in 3.1.
- 🆕 **New test ideas from this review:**
  - The low-intake state's tip is within a few cm of the floor (5.4).
  - `VisualizerConstants.kPivotY` equals `RobotGeometry.kPivotHeight` (3.3a).
  - The canvas is at least as tall as the robot's reach plus the pivot height (3.3).

---

## 8. Suggested order for the rest

1. ~~Fix tests 7.A and 7.B. Fix the `IDLE`/`UNHOMED` heights (5.4).~~ Done: all 14 tests pass.
2. ◐ Sim pickup (5.6). The tip-height check is done; the pickup box and the `ArmIO` cleanup remain.
3. Add the wrist to the superstructure, with one `goToPose` helper (5.1, 5.2), and fix the command names.
4. Real homing (4.2–4.4), then elevator soft limits (4.5).
5. Drawing polish: canvas size, shared pivot constant, floor line, arm color (3.2a, 3.3), and test 6.
6. Small cleanups: 2.3 comment, 2.8 leftovers, 5.5, unused `Wrist` parameter.
7. Physics (section 6) when tuning starts.

---

## Appendix: history

- **2026-12-01, `e4ebbed`:** first review. 10 of 10 failing checks were confirmed with a throwaway program, then turned into the 14 tests above (11 failing).
- **2026-12-03, `32487e3`:** this update. 11 of 14 tests pass; 2 of the 3 failures are test corrections (7.A, 7.B).
