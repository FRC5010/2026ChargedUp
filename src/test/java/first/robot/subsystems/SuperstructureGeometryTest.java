package first.robot.subsystems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.wpilib.units.Units.Degrees;
import static org.wpilib.units.Units.Meters;

import org.junit.jupiter.api.Test;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.Distance;

import first.robot.Constants;
import first.robot.Constants.ArmConstants;
import first.robot.Constants.ElevatorConstants;
import first.robot.Constants.WristConstants;

/**
 * The robot as described: arm pivot 8 in off the floor, an 8 in wrist that
 * just touches the floor when pointed down with the arm flat, and a pivot
 * placed so that pickup point is the front bumper edge.
 *
 * The sweep uses the limits from Constants, not fixed numbers: change a
 * limit or a length and these re-check that nothing can reach the floor.
 */
class SuperstructureGeometryTest {
  private static final double kMillimeter = 0.001;

  private static final Angle kArmFlat = Degrees.of(0);
  private static final Angle kWristDown = Degrees.of(-90);

  @Test
  void wristPointingDownWithArmFlatJustTouchesTheFloor() {
    Distance height = SuperstructureGeometry.tipHeight(kArmFlat, ElevatorConstants.kMinHeight, kWristDown);
    assertEquals(0.0, height.in(Meters), kMillimeter,
        "wrist length should equal the pivot height (8 in)");
  }

  @Test
  void pickupPointIsTheFrontBumperEdge() {
    Distance forward = SuperstructureGeometry.tipForward(kArmFlat, ElevatorConstants.kMinHeight, kWristDown);
    assertEquals(Constants.kBumperLength.div(2).in(Meters), forward.in(Meters), kMillimeter);
  }

  @Test
  void everythingStraightUpReachesTheFullHeight() {
    Distance height = SuperstructureGeometry.tipHeight(Degrees.of(90), ElevatorConstants.kMaxHeight, Degrees.of(0));
    double expected = Constants.RobotGeometry.kPivotHeight.in(Meters)
        + ElevatorConstants.kMaxHeight.in(Meters)
        + WristConstants.kWristLength.in(Meters);
    assertEquals(expected, height.in(Meters), kMillimeter);
  }

  /** Every pose inside the limits, in 1° and 1 cm steps, stays at or above the floor. */
  @Test
  void noReachablePoseGoesBelowTheFloor() {
    double lowest = Double.MAX_VALUE;
    String lowestPose = "";
    for (double arm = ArmConstants.kMinAngle.in(Degrees); arm <= ArmConstants.kMaxAngle.in(Degrees); arm += 1) {
      for (double wrist = WristConstants.kMinAngle.in(Degrees); wrist <= WristConstants.kMaxAngle.in(Degrees); wrist += 1) {
        for (double ext = ElevatorConstants.kMinHeight.in(Meters); ext <= ElevatorConstants.kMaxHeight.in(Meters) + 1e-9; ext += 0.01) {
          double h = SuperstructureGeometry.tipHeight(Degrees.of(arm), Meters.of(ext), Degrees.of(wrist)).in(Meters);
          if (h < lowest) {
            lowest = h;
            lowestPose = "arm " + arm + "°, elevator " + ext + " m, wrist " + wrist + "°";
          }
        }
      }
    }
    assertTrue(lowest >= -kMillimeter, "intake tip goes " + (-lowest) + " m below the floor at " + lowestPose);
  }
}
