package first.robot.subsystems;

import static org.wpilib.units.Units.Degrees;

import java.util.function.Supplier;

import org.littletonrobotics.junction.Logger;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.command3.Scheduler;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.units.measure.Angle;

import first.robot.Constants;
import first.robot.Constants.WristConstants;

public class Wrist implements Mechanism {
  private final WristIO m_io;
  private final WristIOInputsAutoLogged m_inputs = new WristIOInputsAutoLogged();
  private Angle m_goal = WristConstants.kStowed;

  public Wrist(Supplier<Pose2d> simulateRobotPose) {
    m_io = switch (Constants.kCurrentMode) {
      case REAL -> new WristIOTalonFX();
      case SIM -> new WristIOSim();
      case REPLAY -> new WristIO() {
      };
    };
    Scheduler.getDefault().addPeriodic(this::periodic);
  }

  private void periodic() {
    m_io.updateInputs(m_inputs);
    Logger.processInputs("Wrist", m_inputs); // every reading, under Arm/
    Logger.recordOutput("Wrist/GoalDegrees", m_goal.in(Degrees));
    Logger.recordOutput("Wrist/AtGoal", atGoal());
  }

  public Command goToAngle(Angle angle) {
    return runRepeatedly(() -> {
      m_goal = clampToTravel(angle);
      m_io.setGoalAngleDegrees(m_goal.in(Degrees));
    })
        .until(this::atGoal)
        .named("Wrist To Angle");
  }
  // Needs info on the goal.

  public boolean atGoal() {
    return Math.abs(m_inputs.angleDegrees - m_goal.in(Degrees)) < WristConstants.kTolerance.in(Degrees);
  }

  private static Angle clampToTravel(Angle angle) {
    if (angle.gt(WristConstants.kMaxAngle)) {
      return WristConstants.kMaxAngle;
    } else if (angle.lt(WristConstants.kMinAngle)) {
      return WristConstants.kMinAngle;
    } else {
      return angle;
    }
  }

  public double getAngleDegrees() {
    return m_inputs.angleDegrees;
  }
}
