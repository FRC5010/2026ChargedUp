package first.robot;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import first.robot.Constants.ArmConstants;
import first.robot.Constants.DriveConstants;
import first.robot.Constants.ElevatorConstants;
import first.robot.Constants.WristConstants;
import first.robot.subsystems.WristIO;
import first.robot.subsystems.WristIOTalonFX;

/** Mistakes that compile fine and fail silently on the robot. */
class HardwareWiringTest {

  /**
   * Every WristIO method has an empty default body. If WristIOTalonFX doesn't
   * replace one, calls to it go nowhere and the wrist silently does nothing.
   * Checks every method by looking it up, not by name, so renaming a method
   * can't fool it. (@Override on each real method makes a misspelling a
   * compile error; this test catches a method that was never written.)
   */
  @Test
  void wristTalonReplacesEveryWristIOMethod() throws NoSuchMethodException {
    StringBuilder missing = new StringBuilder();
    for (Method ioMethod : WristIO.class.getDeclaredMethods()) {
      if (!ioMethod.isDefault()) {
        continue; // abstract methods must be implemented, or it wouldn't compile
      }
      Method talonMethod = WristIOTalonFX.class.getMethod(ioMethod.getName(), ioMethod.getParameterTypes());
      if (talonMethod.getDeclaringClass() == WristIO.class) {
        missing.append(ioMethod.getName()).append("; ");
      }
    }
    assertTrue(missing.isEmpty(), "WristIOTalonFX still uses WristIO's empty default for: " + missing);
  }

  /**
   * Two TalonFXs on the same bus can't share an ID. Only TalonFXs are compared
   * with each other: CANcoders and the Pigeon are different device types.
   */
  @Test
  void noTwoTalonFXsShareACanId() {
    Map<String, Integer> talons = new HashMap<>();
    talons.put("front-left drive", DriveConstants.kFrontLeftDrivePort);
    talons.put("front-left steer", DriveConstants.kFrontLeftSteerPort);
    talons.put("front-right drive", DriveConstants.kFrontRightDrivePort);
    talons.put("front-right steer", DriveConstants.kFrontRightSteerPort);
    talons.put("back-left drive", DriveConstants.kBackLeftDrivePort);
    talons.put("back-left steer", DriveConstants.kBackLeftSteerPort);
    talons.put("back-right drive", DriveConstants.kBackRightDrivePort);
    talons.put("back-right steer", DriveConstants.kBackRightSteerPort);
    talons.put("arm pivot", ArmConstants.kPivotMotorPort);
    talons.put("arm roller", ArmConstants.kRollerMotorPort);
    talons.put("elevator", ElevatorConstants.kMotorPort);
    talons.put("wrist pivot", WristConstants.kPivotMotorPort);

    Map<Integer, String> seen = new HashMap<>();
    StringBuilder clashes = new StringBuilder();
    talons.forEach((name, id) -> {
      String other = seen.putIfAbsent(id, name);
      if (other != null) {
        clashes.append(name).append(" and ").append(other).append(" are both ID ").append(id).append("; ");
      }
    });
    assertTrue(clashes.isEmpty(), clashes.toString());
  }
}
