# Arm / Elevator / Wrist: Changes Needed for Limits, States and the Mechanism2d Drawing

Reviewed against `main` at `e4ebbed` ("Some constant changes"), 2026-12-01.

**Intended robot.** An **arm** pivots at the base, 0° to 90°. The arm carries the **elevator**, whose carriage travels from 0.5 m to 2.0 m. The carriage carries the **wrist**, -90° to about 135°.

**How this was checked**

- I read every arm, elevator, wrist and superstructure file on `main`.
- `main` compiles (JDK 25, GradleRIO alpha-8).
- I ran a throwaway check program (not committed) against `main`'s compiled classes. It reports **10 failing checks**, listed in [Appendix A](#appendix-a-check-results-on-current-main).
- I did **not** run the robot simulator. Statements about what the drawing shows come from reading the code, not from watching it.
- Every library method this document recommends was checked against the jars this project actually resolves: Phoenix 6 `26.70.0-alpha-2`, AdvantageKit `27.0.0-alpha-7`, commands v3 `2027.0.0-alpha-8`.
- Anything I am not sure about is marked **(unverified)**.

---

## 0. Robot geometry decisions

| # | Question | Answer |
|---|----------|--------|
| D1 | Arm angle reference | **Answered:** 0° = elevator flat, pointing forward; 90° = straight up. This matches how `Arm_Cosine` and `SingleJointedArmSim` define 0°. |
| D2 | Wrist angle reference | **Answered:** relative to the elevator. Its angle to the floor is `arm + wrist`. |
| D3 | What wrist 0° looks like | **Answered:** in line with the elevator. |
| D4 | Pivot height and wrist length | **Answered:** pivot 8 in (0.2032 m) off the floor. The wrist just touches the floor when pivoted down (arm 0°, wrist -90°), so the **wrist length is also 8 in**. `WristConstants.kArmLength` is 20 in today. |
| D5 | Where the intake is | **Answered:** at the end of the wrist. Keep the game-piece logic; only its "can I reach the floor?" test changes (5.6). |
| D6 | Can moves hit the floor, frame or bumper? | **Floor: no.** A sweep of every reachable pose (arm 0–90° in 1° steps, wrist -90–135° in 1° steps, elevator 0.5–2.0 m in 0.1 m steps) finds a lowest intake-tip height of exactly 0 m, at arm 0°, wrist -90°. **Frame and bumper: no** (answered), though the dimensions are estimates. |
| D7 | Where is the arm pivot front-to-back? | **Answered:** placed so that with the arm flat, the elevator fully retracted (0.5 m) and the wrist pointing down, the intake tip is at the front of the robot. So the pivot is **0.5 m behind the front of the robot**. See 2.4 for which "front" I used. |

---

## 1. Critical bugs (fix first)

- [ ] **1.1 The wrist never moves.**
  - `Wrist.goToAngle` calls `m_io.setGoalDegrees(...)` (`Wrist.java:51`).
  - `WristIO.setGoalDegrees` is an empty `default` method (`WristIO.java:17`).
  - `WristIOTalonFX` defines `setGoalAngleDegrees` instead (`WristIOTalonFX.java:62`), without `@Override`, so it never replaces the empty default.
  - Result: in sim and on the real robot, no wrist goal is ever sent to the motor. The check program confirms `setGoalDegrees` is declared only in `WristIO`.
  - **Change:** rename it to `setGoalDegrees` and add `@Override`. This is a good teaching moment: `@Override` turns this mistake into a compile error.

- [ ] **1.2 The wrist motor has the same CAN ID as the front-left drive motor.**
  - `WristConstants.kPivotMotorPort = 1` (`Constants.java:57`) and `DriveConstants.kFrontLeftDrivePort = 1` (`Constants.java:91`). Both are on `CAN_S0`.
  - On the real robot, two devices cannot share an ID.
  - In sim, I expect (unverified) that Phoenix treats them as the same simulated device, so the wrist sim and the front-left wheel sim would overwrite each other.
  - **Change:** give the wrist an unused ID (for example 23, next to the arm's 21 and 22).

- [ ] **1.3 Arm, elevator and wrist all draw on the same single line.**
  - `Elevator` creates one ligament, `"Carriage"` (`Elevator.java:38-39`). There is no separate arm ligament and no wrist ligament.
  - `Arm` takes that same object and sets its angle and color (`Arm.java:47-48, 62-63`).
  - `Wrist` also takes that same object and sets its angle and color (`Wrist.java:33-34, 44-45`).
  - Each tick the drawing shows one line whose length is the elevator height and whose angle and color come from whichever subsystem's periodic ran last. That is most likely the wrist, since it is registered last (unverified ordering). The wrist's angle is drawn as if it were the elevator's.
  - **Change:** see section 3. Each joint gets its own ligament, and one place writes the drawing.

---

## 2. Limits and constants (`Constants.java`)

- [ ] **2.1 Arm travel.** `ArmConstants.kMinAngle = -20°` and `kMaxAngle = 180°` (lines 172-173). Change them to **0° and 90°**.
  - These two values feed the clamp in `Arm.clampToTravel`, the TalonFX soft limits (`ArmIOTalonFX.java:52-55`) and the sim's hard stops (`ArmIOSim.java:51-52`), so this one change fixes all three.

- [ ] **2.2 Arm presets.** `ArmConstants.kIntake = -20°` (line 182) is outside 0..90, so it is silently clamped to 0°. Pick an in-range value on purpose.

- [ ] **2.3 Wrist travel.** `WristConstants.kMinAngle = -20°` and `kMaxAngle = 180°` (lines 66-67). Change them to **-90° and 135°**. This flows into the wrist clamp, soft limits and sim stops in the same way.
  - The comment on line 65 says "Zero is horizontal". Update it to match decision D2/D3.

- [ ] **2.4 Wrist length and naming.**
  - Set the wrist length to **8 in** (it is 20 in today). This also feeds the wrist sim's moment of inertia.
  - Optional: rename `kArmLength`/`kArmMass`/`kArmKG...` in `WristConstants` to `kLength`/`kMass`/`kKG...`. The copied "Arm" names make it easy to edit the wrong block.
  - Add the arm pivot location as constants. A new `RobotGeometry` class is a good home for them.
    - `kPivotHeight = Inches.of(8)`
    - `kPivotForward = kBumperLength / 2 − ElevatorConstants.kMinHeight`, the pivot's distance ahead of the robot center (negative means behind it).
  - **Derive `kPivotForward` rather than typing a number.** Then if the bumper size or minimum extension estimate changes, the pivot moves with it. With today's 30 in bumper this works out to 0.381 − 0.5 = **−0.119 m**, about 12 cm behind the robot center.
  - **Which "front" I used:** the outer bumper edge, from the existing `kBumperLength` constant. If you meant the frame instead, swap in a frame-length constant. `DriveConstants.kHalfLength` (0.3 m) is half the distance between wheel centers, not the frame edge, so don't use it for this.

- [ ] **2.5 Elevator travel.** `ElevatorConstants.kMaxHeight = 2.5 m` (line 213). Change it to **2.0 m**. `kMinHeight = 0.5 m` is already correct.

- [ ] **2.6 Elevator presets below minimum travel.** `kStowed = 0.02 m` (line 223) is clamped to 0.5 m, so the stowed button and idle do not mean what they say. Set it to `kMinHeight`.

- [ ] **2.7 Homing switch height is wrong.** `kBottomLimitHeight = 1 cm` (line 239), but the carriage can never be lower than 0.5 m. Set it to `kMinHeight`, or to wherever the switch physically trips. Section 4 explains why this currently breaks homing in sim.

- [ ] **2.8 Move the drawing constants.** `kDisplayWidth`, `kDisplayHeight`, `kEffectorLength`, `kCarriageAngle` and the colors sit in `ElevatorConstants` but describe the whole robot. Move them to a new `VisualizerConstants` class.
  - `DriveConstants.kEffectorLength` (line 104, commented "CAN ID") is a stray copy and can be deleted.

---

## 3. The Mechanism2d drawing

### 3.1 Target shape

```
canvas
 └─ root "Arm Pivot"            (fixed point: where the arm pivots)
     └─ ligament "Elevator"     angle = arm angle      length = carriage extension (0.5 .. 2.0 m)
         └─ ligament "Wrist"    angle = wrist angle    length = wrist/intake length
```

A ligament's angle is measured **from its parent**. The ligament on the root is measured from horizontal, counter-clockwise positive. That gives these drawing angles:

With your answers, neither joint needs an offset:

- **Elevator ligament:** angle = `armAngle`, length = carriage extension.
- **Wrist ligament:** angle = `wristAngle`, used directly. The wrist is relative to the elevator, and 0° is in line with it (D3).

Sanity checks you can watch for in the sim:

| Arm | Elevator | Wrist | Drawing should show |
|-----|----------|-------|---------------------|
| 0° | 0.5 m | -90° | Elevator flat forward; wrist straight down; tip touching the floor line |
| 90° | 2.0 m | 0° | Everything straight up; tip about 2.41 m above the floor |
| 90° | any | 90° | Wrist pointing straight back, horizontal |
| 0° | any | 135° | Wrist folded back up over the elevator at 45° |

### 3.2 One writer for the drawing

- [ ] **Add a `SuperstructureVisualizer` class** that owns the canvas and the ligaments.
  - It reads **measured** values from the three subsystems.
  - It writes all ligaments once per tick and logs the result once.
  - Arm, elevator and wrist stop touching ligaments entirely.
- [ ] **Call it from `Robot.robotPeriodic()` right after `Scheduler.getDefault().run()`.** That guarantees it draws after every subsystem has read its sensors this tick.
  - Today `Elevator.periodic()` logs the mechanism (`Elevator.java:61-62`) before arm and wrist have updated it (ordering unverified), so the logged picture can be one tick stale.
- [ ] **Add the getters the visualizer needs.**
  - `Arm.getAngleDegrees()` and `Wrist.getAngleDegrees()` do not exist yet.
  - `Elevator.getHeightMeters()` already exists.
- [ ] **Remove the drawing code from the subsystems:**
  - `Elevator.java:32-39`, `:58-62` and `getCarriage()`
  - `Arm.java:38-39`, `:47-48`, `:62-63`, `:106-112`
  - `Wrist.java:24`, `:33-34`, `:44-45`, `:72-74`
  - Remove the `Elevator` constructor parameter from `Arm` and `Wrist`. With the drawing gone they no longer need it, and that removes the hidden coupling. `Wrist`'s `Supplier<Pose2d>` parameter is also unused.

Sketch (every method here exists in AdvantageKit `27.0.0-alpha-7`; constants are placeholders):

```java
public class SuperstructureVisualizer {
  private final LoggedMechanism2d m_canvas = new LoggedMechanism2d(
      VisualizerConstants.kCanvasWidth, VisualizerConstants.kCanvasHeight);
  private final LoggedMechanismRoot2d m_pivot = m_canvas.getRoot(
      "Arm Pivot", VisualizerConstants.kPivotX, VisualizerConstants.kPivotY);
  private final LoggedMechanismLigament2d m_elevator = m_pivot.append(
      new LoggedMechanismLigament2d("Elevator", ElevatorConstants.kMinHeight, ArmConstants.kMinAngle));
  private final LoggedMechanismLigament2d m_wrist = m_elevator.append(
      new LoggedMechanismLigament2d("Wrist", WristConstants.kLength, Degrees.of(0)));
  // constructor takes Arm, Elevator, Wrist

  public void update() {
    m_elevator.setAngle(arm.getAngleDegrees());          // degrees, from the parent (horizontal)
    m_elevator.setLength(elevator.getHeightMeters());
    m_wrist.setAngle(wristDrawingDegrees(arm.getAngleDegrees(), wrist.getAngleDegrees()));
    m_elevator.setColor(elevator.atGoal() ? ... : ...);  // each ligament has its own color now
    m_wrist.setColor(wrist.atGoal() ? ... : ...);
    Logger.recordOutput("Superstructure/Mechanism", m_canvas);
  }

  /** Pure math: test it without hardware (see section 7). Relative wrist, in-line zero → no offset. */
  static double wristDrawingDegrees(double armDeg, double wristDeg) { return wristDeg; }
}
```

Note that `setAngle(double)` takes **degrees**. This matches how the current code already uses `setAngle(Angle)` with `Degrees` units, but it is worth stating so nobody passes radians.

### 3.3 Canvas size and pivot location

- [ ] The current canvas is 4 m wide × 2 m tall, with the root at the bottom center (`Elevator.java:33-36`). With the arm at 90° and the elevator at 2 m, the drawing reaches 2.41 m, past the top of a 2 m canvas.
- [ ] From the same sweep of every reachable pose, measured from the pivot:
  - Forward: -0.20 m to +2.20 m (the -0.20 m is arm 90°, wrist 90°, pointing backward).
  - Up: -0.20 m to +2.20 m, which is 0.00 m to 2.41 m above the floor.
- [ ] **Suggested layout:** canvas **2.6 m wide × 2.6 m tall**, pivot root at **(0.3 m, 0.2032 m)**. That leaves about 0.1 m of margin on each side.
- [ ] Add a separate root `"Floor"` at (0, 0) with a flat ligament the width of the canvas. Then "touches the floor" is visible in the drawing.
- [ ] Optional: add a static "floor" ligament and a faint **goal ("ghost") mechanism** drawn from the goals instead of the measurements. Showing commanded and actual side by side makes "is it doing what I asked?" easy to see.

### 3.4 Start-of-sim drawing will show the carriage at 0 m

`ElevatorIOSim` reports the encoder as "distance moved since power-on" (`ElevatorIOSim.java:56-58`). So `heightMeters` starts at **0** even though the simulated carriage sits at 0.85 m. Until homing succeeds, the drawing shows a zero-length elevator, below the 0.5 m minimum.

That is intentional in the lesson: the encoder doesn't know yet. But it only clears up once homing works (section 4). Consider coloring the elevator differently while `!isHomed()` so it's obvious why it looks wrong.

---

## 4. Elevator homing and travel enforcement

- [ ] **4.1 Homing can never finish in sim.**
  - `ElevatorSim` is built with a lower limit of `kMinHeight` (0.5 m) (`ElevatorIOSim.java:25`).
  - The simulated switch trips at `position <= kBottomLimitHeight` (0.01 m) (`ElevatorIOSim.java:41`).
  - The model can never get below 0.5 m, so the switch never trips. `home()` drives down at -0.7 V forever, and `rezeroAtBottom` never fires.
  - **Change:** with 2.7 in place, trip at `position <= kBottomLimitHeight + 0.001`. The small margin avoids depending on exact floating-point equality.

- [ ] **4.2 `isHomed()` always returns `true`** (`Elevator.java:102-104`).
  - So the superstructure leaves `UNHOMED` on the very first tick (`Superstructure.java:31-35`), and idle/intake motions move the elevator using an encoder that hasn't been zeroed.
  - **Change:** keep a `m_homed` flag, set it in `acceptBottomLimit()`, and return it.

- [ ] **4.3 Nothing runs `home()` automatically.**
  - Bind `inState(UNHOMED).and(RobotState::isEnabled).whileTrue(elevator.home())` in `Robot`, next to the other state bindings.
  - Keep the Back button as a manual re-home.

- [ ] **4.4 Use `whenExited` instead of `whenCanceled` in `home()`** (`Elevator.java:88`).
  - The intent is "however it ends, stop the motor and accept the switch".
  - `whenExited` now exists in commands v3 alpha-8; I confirmed it in the jar.
  - Whether `whenCanceled` runs when the `.until(...)` condition ends the command is unverified: the library wraps it in a race group. `whenExited` removes the doubt.

- [ ] **4.5 Add elevator soft limits on the TalonFX**, the same as the arm and wrist already have.
  - Elevator motor positions are in drum rotations, because `SensorToMechanismRatio = kGearRatio`. So the thresholds are `metersToRotations(kMaxHeight)` and `metersToRotations(kMinHeight)`.
  - **Enable the reverse limit only after homing.** Before homing the encoder is wrong, and a reverse soft limit could stop the homing move before it reaches the switch.
  - `m_motor.getConfigurator().apply(SoftwareLimitSwitchConfigs)` exists in Phoenix `26.70.0-alpha-2` and can be called at the moment homing succeeds.

---

## 5. Superstructure state handling

- [ ] **5.1 The wrist is not part of the superstructure.**
  - `new Superstructure(elevator, arm)` is called with no wrist (`Robot.java:61`).
  - `SuperstructureData` stores a `wristAngle`, but nothing reads it.
  - **Change:** pass the wrist in and command it in every motion.

- [ ] **5.2 Each state should drive all three joints to *that state's* pose.**
  - `intakeMotion()` always uses `INTAKELOW`'s angle whatever the state, moves only the arm, and never moves the elevator or wrist (`Superstructure.java:115-120`).
  - `scoreMotion()` only spins the roller (`:134-136`).
  - `HOLDINGITEM` has no motion at all, so the robot stays in its intake pose.
  - `handoffMotion()` is never used.
  - **Change:** one helper, `goToPose(SuperstructureState s)`, that moves arm, elevator and wrist to `s`'s values. Then:
    - intake = pose, then roller in
    - hold = pose
    - score = pose, then roller out
    - idle = pose

- [ ] **5.3 Order of moves.**
  - Intake tip height above the floor (wrist relative to the elevator, D2):

    `tipHeight = 0.2032 + ext·sin(arm) + 0.2032·sin(arm + wrist)`

  - **The floor can't be hit within the limits.** `ext·sin(arm)` is never negative for arm 0–90°. `sin(arm + wrist)` only reaches -1 at arm 0°, wrist -90°, which is exactly floor contact. The sweep agrees. So once the section 2 limits are fixed, moving all three joints in parallel is safe *with respect to the floor*.
  - This depends on the limits staying as they are. Keep a test that sweeps all poses and asserts `tipHeight >= 0` (section 7), so a future change to the limits or the wrist length fails the test.
  - **Frame and bumper: you've said nothing is hit even at the wrist's max**, so the state motions can move arm, elevator and wrist in parallel. Separate mechanisms in `Command.parallel` already work, as `idleMotion` shows.
  - Because the dimensions are estimates, keep the clearance test driven by the constants rather than hard-coded numbers. Then a measurement change re-runs the safety check automatically. If a real collision turns up later, the fix is to put those moves in a fixed order (tuck the wrist, move the arm, move the elevator, final wrist angle), not to change the limits.

- [ ] **5.4 Validate every state's numbers against the limits.**
  - `IDLE` asks for an elevator at 0.0 m (`SuperstructureData.java:14-15`).
  - `UNHOMED` is all zeros, which is fine only if `UNHOMED` never drives to its pose.
  - The constructor order `(wristAngle, armAngle, armDistance)` is easy to mix up.
  - **Change:** throw `IllegalArgumentException` in the `SuperstructureData` constructor when a value is outside the limits, so a bad constant fails at startup instead of being silently clamped. Add a test that loops over `SuperstructureState.values()`.
  - Consider renaming `armDistance` to `elevatorHeight`.

- [ ] **5.5 Small bugs.**
  - `requestScore`'s `default` branch requests `INTAKELOW` (`Superstructure.java:90`). It should be a score state, or nothing.
  - The D-pad bindings in `RobotTeleop.java:55-57` move the elevator directly, bypassing the state machine. When pressed during a state, they cancel that state's whole parallel motion group. Remove them, or route them through superstructure requests.

- [ ] **5.6 Sim "catch a game piece": keep the logic, change the reach test.**
  The idea stays the same: roller pulling in, intake able to reach a piece, piece really there, then the beam break reads true. Two parts of the "can reach" test need to change:
  - **Height.** `ArmIOSim` only catches when `m_model.getAngle() < 0` (`ArmIOSim.java:75`). With the arm range 0–90° that is never true, so no piece would ever be picked up. Replace it with "intake tip is near the floor": `tipHeight < 0.05 m`, using the 5.3 formula (the 5 cm tolerance is just a suggestion). In practice this means arm near 0° and wrist near -90°.
  - **Front-to-back position.** `inReach` (`ArmIOSim.java:111-116`) checks a box from `kHalfLength − 0.5` to `kHalfLength` (−0.2 m to +0.3 m from the robot center), which is behind the bumper. The intake tip is actually here, in the robot's own frame:

    `tipForward = kPivotForward + ext·cos(arm) + 0.2032·cos(arm + wrist)`

    At the pickup pose (arm 0°, elevator 0.5 m, wrist −90°) that is exactly the front bumper edge, +0.381 m, which matches your description. Extending the elevator while still pointing down moves the tip forward by the same amount.

    Center the pickup box on `tipForward` and reuse the constants that already exist: `|pieceX − tipForward| < kIntakeReach / 2` and `|pieceY| < kIntakeWidth / 2` (12 in and 24 in today).
  - **New inputs.** The height and position both need the elevator extension and the wrist angle, which `ArmIOSim` can't see today. Pass them in as suppliers, the same way the robot pose already is.
  - **Optional.** Since the intake is on the wrist, the roller and beam break could move from `ArmIO`/`ArmIOTalonFX`/`ArmIOSim` to the wrist classes, and `Superstructure` would read `wrist.hasGamePiece()`. This is organization only; behavior is the same either way.
  - **Cleanup.** The `public boolean hasGamePiece = false;` in the `ArmIO` interface (`ArmIO.java:22`) is an unused interface constant and can be deleted.

---

## 6. Physics and feedforward (lower priority; affects tuning, not the limits)

None of these stop the drawing from being correct. They do mean gains tuned in sim won't transfer well to the real robot.

- [ ] **6.1 Elevator gravity changes with the arm angle.**
  - The code uses `GravityType.Elevator_Static` with a constant `kG` (`ElevatorIOTalonFX.java:37-38`), and `ElevatorSim` always simulates vertical gravity.
  - On a pivoting elevator, the gravity load along the rails is about `kG · sin(armAngle)`: none when flat, full when vertical.
  - **Change:** set `Slot0.kG = 0` and pass the feedforward each tick using `MotionMagicVoltage.withFeedForward(volts)` (exists in Phoenix `26.70.0-alpha-2`). This needs the arm angle passed to the elevator, for example as a `DoubleSupplier`.

- [ ] **6.2 Arm load changes with elevator extension.**
  - `ArmIOSim` models a 20 in, 3 kg rod (`ArmConstants.kArmLength/kArmMass`), but the real load is the whole elevator plus the carriage plus the wrist, and its center of mass moves as the elevator extends.
  - As a start, set the sim length and mass to a mid-extension estimate and note that it is an approximation.
  - Later, compute `kG(extension) · cos(arm)` and pass it through `withFeedForward`.

- [ ] **6.3 Wrist gravity uses the wrong frame (confirmed: the wrist is relative to the elevator).**
  - `Arm_Cosine` uses the wrist's own encoder angle as if 0° were horizontal to the floor.
  - Phoenix's `Slot0.GravityArmPositionOffset` exists, but it is a fixed offset, so it can't follow a moving arm.
  - **Change:** use `withFeedForward(kG · cos(arm + wrist))` with `Slot0.kG = 0`.
  - The same frame issue applies to `SingleJointedArmSim` in `WristIOSim`.

- [ ] **6.4 Real-robot power-on position.**
  - On the real robot, a TalonFX's built-in encoder starts at 0 at power-on (unverified for this alpha firmware, but that is standard behavior). If the robot boots with the arm stowed at 90°, the code will believe the arm is at 0°.
  - In sim this is hidden, because `ArmIOSim`/`WristIOSim` write the model's true angle into the encoder.
  - **Change:** decide how the arm and wrist learn their real position at boot: an absolute encoder (CANcoder), a known start pose plus `setPosition(...)`, or a homing routine like the elevator's.

- [ ] **6.5 Possible early exit in `goToAngle`/`goToHeight` (unverified).**
  - `m_goal` is only updated inside the command body, but `.until(this::atGoal)` compares against `m_goal`.
  - If the end condition is checked once before the body's first run, a command could end immediately when the mechanism happens to sit at its *previous* goal.
  - **Change:** compare against the clamped *target* captured in the lambda, not the field.

---

## 7. Tests (written first; they fail until the fixes are made)

**Status:** tests 1–5, 7 and 8 are in the repo and run with `./gradlew test`:

- `src/test/java/first/robot/MechanismLimitsTest.java` (tests 1–3)
- `src/test/java/first/robot/HardwareWiringTest.java` (tests 4–5)
- `src/test/java/first/robot/subsystems/SuperstructureGeometryTest.java` (tests 7–8)

The tip math they check is in `subsystems/SuperstructureGeometry.java`, and the pivot location is in `Constants.RobotGeometry`.

On `main` today, 11 of 14 tests fail, each naming the bad value. With the section 1–2 fixes applied in a throwaway copy, all 14 pass.

Test 6 should be written together with the visualizer it tests (section 3).

These run on a laptop with no hardware, using the JUnit 5 already configured in `build.gradle`. Put them under `src/test/java/first/robot/`.

1. **Limits match the robot.** Arm 0..90 °, wrist -90..135 °, elevator 0.5..2.0 m.
2. **Every preset is inside travel.** All `k*` presets in `ArmConstants`, `WristConstants` and `ElevatorConstants`, plus every `SuperstructureState`'s arm, wrist and elevator values. This catches `kStowed = 0.02 m`, `kIntake = -20°` and `IDLE`'s 0 m.
3. **Homing switch sits at the bottom of travel.** `kBottomLimitHeight == kMinHeight`.
4. **The wrist IO really implements the goal method.** `WristIOTalonFX.class.getMethod("setGoalDegrees", double.class).getDeclaringClass() != WristIO.class`. After the fix, `@Override` makes this permanent, so the test is optional.
5. **No duplicate CAN IDs** across all `*Port` constants that share the `CAN_S0` bus.
6. **Drawing math (pure static function).** Use the sanity-check table in 3.1. For example, arm 0°, elevator 0.5 m, wrist -90° gives an intake tip at (0.5 m forward, 0.0 m up), within a millimeter.
7. **Floor clearance (pure static function, from 5.3).** Sweep arm, wrist and elevator across their limits and assert `tipHeight >= -0.001` (a millimeter of rounding tolerance). Also assert the single pose arm 0°, wrist -90° gives about 0 m, which proves the 8 in wrist length matches the 8 in pivot height.
8. **Pickup point is at the front of the robot.** At arm 0°, elevator at `kMinHeight`, wrist -90°: `tipForward == kBumperLength / 2` and `tipHeight == 0`. This pins down the pivot placement you described, so a change to any of those estimates that breaks it fails a test.

Some classes need WPILib's native libraries when loaded. `Constants.kCurrentMode` calls `RobotBase.isReal()`, and I did not check whether that needs them. The WPILib Gradle test setup (`wpi.java.configureTestTasks`) is meant to provide them. I could not run JUnit itself here because Maven Central rate-limited the JUnit download, so I ran checks 1–5 as a plain Java program instead (Appendix A).

---

## 8. Suggested order of work

1. Write the section 7 tests and watch them fail.
2. Fix 1.1 (wrist method) and 1.2 (CAN ID).
3. Fix the section 2 constants and 4.1 (sim switch). Tests 1–5 should now pass.
4. Build the section 3 visualizer and remove the drawing code from the subsystems. Run the sim and check the picture by hand: move each joint to its min and max and confirm the drawing stops there.
5. Fix the homing flow (4.2–4.4), then add the elevator soft limits (4.5).
6. Superstructure: add the wrist and per-state poses (5.1, 5.2), add validation (5.4). Parallel moves are fine (5.3); keep the clearance tests.
7. Physics improvements (section 6) when the team gets to tuning.

---

## Appendix A: check results on current `main`

Output of the throwaway check program, run against `main` at `e4ebbed`:

```
FAIL arm limits 0..90 (actual -20.0..180.0)
FAIL wrist limits -90..135 (actual -20.0..180.0)
FAIL elevator limits 0.5..2.0 m (actual 0.5..2.5)
FAIL bottom switch height equals min travel (actual 0.01 m)
FAIL elevator kStowed inside travel (actual 0.02 m)
FAIL arm kIntake inside 0..90 (actual -20.0)
FAIL state UNHOMED inside limits (arm 0.0, wrist 0.0, elevator 0.0)
FAIL state IDLE inside limits (arm 90.0, wrist 90.0, elevator 0.0)
PASS state INTAKELOW inside limits (arm 45.0, wrist 90.0, elevator 1.2)
PASS state INTAKEMID inside limits (arm 45.0, wrist 90.0, elevator 1.2)
PASS state INTAKEHIGH inside limits (arm 45.0, wrist 90.0, elevator 1.2)
PASS state HOLDINGITEM inside limits (arm 45.0, wrist 1.0, elevator 1.2)
PASS state SCORELOW inside limits (arm 45.0, wrist 1.0, elevator 0.5)
PASS state SCOREMID inside limits (arm 45.0, wrist 1.0, elevator 0.5)
PASS state SCOREHIGH inside limits (arm 45.0, wrist 1.0, elevator 0.5)
FAIL WristIOTalonFX overrides setGoalDegrees (declared in WristIO)
FAIL wrist CAN ID differs from front-left drive (both 1?)
10 failing checks
```

The values in `SuperstructureData` are passed in `(wristAngle, armAngle, armDistance)` order. For example, `IDLE` is `(90°, 90°, 0 m)`: wrist 90°, arm 90°, elevator 0 m.
