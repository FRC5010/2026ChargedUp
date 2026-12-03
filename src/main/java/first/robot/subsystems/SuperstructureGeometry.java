package first.robot.subsystems;

import static org.wpilib.units.Units.Meters;
import static org.wpilib.units.Units.Radians;

import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.Distance;

import first.robot.Constants.RobotGeometry;
import first.robot.Constants.WristConstants;

/**
 * Where the intake tip is, worked out from the three joints. Pure math: no
 * motors, no sensors, so it can be tested on a laptop.
 *
 * Arm 0° is the elevator lying flat, pointing forward; 90° is straight up.
 * The wrist is measured from the elevator, 0° in line with it, so the wrist's
 * angle to the floor is arm + wrist.
 */
public final class SuperstructureGeometry {
  private SuperstructureGeometry() {
  } // utility class — never instantiated

  /** Intake tip height above the floor. Zero means touching it. */
  public static Distance tipHeight(Angle arm, Distance extension, Angle wrist) {
    double armRad = arm.in(Radians);
    double wristWorldRad = arm.plus(wrist).in(Radians);
    return Meters.of(
        RobotGeometry.kPivotHeight.in(Meters)
            + extension.in(Meters) * Math.sin(armRad)
            + WristConstants.kWristLength.in(Meters) * Math.sin(wristWorldRad));
  }

  /** Intake tip distance ahead of the robot center (negative = behind it). */
  public static Distance tipForward(Angle arm, Distance extension, Angle wrist) {
    double armRad = arm.in(Radians);
    double wristWorldRad = arm.plus(wrist).in(Radians);
    return Meters.of(
        RobotGeometry.kPivotForward.in(Meters)
            + extension.in(Meters) * Math.cos(armRad)
            + WristConstants.kWristLength.in(Meters) * Math.cos(wristWorldRad));
  }
}
