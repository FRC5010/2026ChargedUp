package first.robot;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
   * WristIO.setGoalDegrees has an empty default body. If WristIOTalonFX doesn't
   * replace it, every wrist goal goes nowhere. (Putting @Override on the real
   * method turns this into a compile error, which is even better.)
   */
  @Test
  void wristTalonReallySendsTheGoal() throws NoSuchMethodException {
    Method goal = WristIOTalonFX.class.getMethod("setGoalDegrees", double.class);
    assertNotEquals(WristIO.class, goal.getDeclaringClass(),
        "WristIOTalonFX still uses WristIO's empty default setGoalDegrees");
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
