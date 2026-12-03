package first.robot;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.wpilib.units.Units.Degrees;
import static org.wpilib.units.Units.Meters;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.Distance;

import first.robot.Constants.ArmConstants;
import first.robot.Constants.ElevatorConstants;
import first.robot.Constants.WristConstants;
import first.robot.subsystems.SuperstructureState;

/**
 * The robot's real travel limits, written down once, and a check that every
 * named position in the code stays inside them. A preset outside its limits
 * doesn't crash anything — it just gets clamped, silently, to somewhere you
 * didn't ask for. These tests make that loud instead.
 */
class MechanismLimitsTest {
  // The robot as built. If the robot changes, change these first.
  private static final double kArmMinDeg = 0.0;
  private static final double kArmMaxDeg = 90.0;
  private static final double kWristMinDeg = -90.0;
  private static final double kWristMaxDeg = 135.0;
  private static final double kElevatorMinM = 0.5;
  private static final double kElevatorMaxM = 2.0;

  private static final double kEpsilon = 1e-9;

  @Test
  void armLimitsMatchTheRobot() {
    assertEquals(kArmMinDeg, ArmConstants.kMinAngle.in(Degrees), kEpsilon, "arm min");
    assertEquals(kArmMaxDeg, ArmConstants.kMaxAngle.in(Degrees), kEpsilon, "arm max");
  }

  @Test
  void wristLimitsMatchTheRobot() {
    assertEquals(kWristMinDeg, WristConstants.kMinAngle.in(Degrees), kEpsilon, "wrist min");
    assertEquals(kWristMaxDeg, WristConstants.kMaxAngle.in(Degrees), kEpsilon, "wrist max");
  }

  @Test
  void elevatorLimitsMatchTheRobot() {
    assertEquals(kElevatorMinM, ElevatorConstants.kMinHeight.in(Meters), kEpsilon, "elevator min");
    assertEquals(kElevatorMaxM, ElevatorConstants.kMaxHeight.in(Meters), kEpsilon, "elevator max");
  }

  /**
   * The switch is what homing trusts, so it has to trip where the carriage can
   * actually go: at the bottom of travel, or a little above the hard stop.
   * Below the bottom, it could never trip; too far above, homing would stop
   * the carriage mid-air. The 2 cm window is a judgment call — match it to
   * where the real switch trips.
   */
  private static final double kSwitchWindowM = 0.02;

  @Test
  void homingSwitchSitsAtTheBottomOfTravel() {
    double min = ElevatorConstants.kMinHeight.in(Meters);
    double switchHeight = ElevatorConstants.kBottomLimitHeight.in(Meters);
    assertTrue(switchHeight >= min - kEpsilon && switchHeight <= min + kSwitchWindowM + kEpsilon,
        "bottom switch at " + switchHeight + " m, expected " + min + " to " + (min + kSwitchWindowM) + " m");
  }

  @Test
  void armPresetsAreInsideTravel() {
    assertAll(
        armInside("ArmConstants.kIntake", ArmConstants.kIntake),
        armInside("ArmConstants.kStowed", ArmConstants.kStowed));
  }

  @Test
  void wristPresetsAreInsideTravel() {
    assertAll(
        wristInside("WristConstants.kIntake", WristConstants.kIntake),
        wristInside("WristConstants.kStowed", WristConstants.kStowed));
  }

  @Test
  void elevatorPresetsAreInsideTravel() {
    assertAll(
        elevatorInside("ElevatorConstants.kStowed", ElevatorConstants.kStowed),
        elevatorInside("ElevatorConstants.kScoreMid", ElevatorConstants.kScoreMid),
        elevatorInside("ElevatorConstants.kScoreHigh", ElevatorConstants.kScoreHigh),
        elevatorInside("ElevatorConstants.kSimStartHeight", ElevatorConstants.kSimStartHeight));
  }

  /** Every state's pose, all three joints. One failure message per bad value. */
  @Test
  void everySuperstructureStateIsInsideTravel() {
    List<Executable> checks = new ArrayList<>();
    for (SuperstructureState state : SuperstructureState.values()) {
      checks.add(armInside(state + " arm", state.armAngle()));
      checks.add(wristInside(state + " wrist", state.wristAngle()));
      checks.add(elevatorInside(state + " elevator", state.armDistance()));
    }
    assertAll(checks);
  }

  private static Executable armInside(String name, Angle angle) {
    return () -> assertInside(name, angle.in(Degrees), kArmMinDeg, kArmMaxDeg, "°");
  }

  private static Executable wristInside(String name, Angle angle) {
    return () -> assertInside(name, angle.in(Degrees), kWristMinDeg, kWristMaxDeg, "°");
  }

  private static Executable elevatorInside(String name, Distance height) {
    return () -> assertInside(name, height.in(Meters), kElevatorMinM, kElevatorMaxM, " m");
  }

  private static void assertInside(String name, double value, double min, double max, String unit) {
    assertTrue(value >= min - kEpsilon && value <= max + kEpsilon,
        name + " = " + value + unit + ", outside " + min + ".." + max + unit);
  }
}
