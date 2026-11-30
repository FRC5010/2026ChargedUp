package first.robot.subsystems;

import static org.wpilib.units.Units.Degrees;

import java.util.function.Supplier;

import org.littletonrobotics.junction.Logger;
import org.littletonrobotics.junction.mechanism.LoggedMechanismLigament2d;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.command3.Scheduler;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.units.measure.Angle;

import first.robot.Constants;
import first.robot.Constants.ElevatorConstants;
import first.robot.Constants.WristConstants;

public class Wrist implements Mechanism {
  private final WristIO m_io;
  private final WristIOInputsAutoLogged m_inputs = new WristIOInputsAutoLogged();
  private Angle m_goal = WristConstants.kStowed;

  private final LoggedMechanismLigament2d m_ligament;

  public Wrist(Elevator elevator, Supplier<Pose2d> simulateRobotPose) {
    m_io = switch (Constants.kCurrentMode) {
      case REAL -> new WristIOTalonFX();
      case SIM -> new WristIOSim();
      case REPLAY -> new WristIO() {
      };
    };
    m_ligament = elevator.getCarriage();
    m_ligament.setAngle(toDrawingAngle(WristConstants.kMinAngle));
    Scheduler.getDefault().addPeriodic(this::periodic);
  }

  private void periodic() {
    m_io.updateInputs(m_inputs);
    Logger.processInputs("Wrist", m_inputs); // every reading, under Arm/
    Logger.recordOutput("Wrist/GoalDegrees", m_goal.in(Degrees));
    Logger.recordOutput("Wrist/AtGoal", atGoal());

    m_ligament.setAngle(toDrawingAngle(Degrees.of(m_inputs.angleDegrees)));
    m_ligament.setColor(atGoal() ? ElevatorConstants.kAtGoalColor : ElevatorConstants.kMovingColor);
  }

  public Command goToAngle(Angle angle) {
    return runRepeatedly(() -> {
      m_goal = clampToTravel(angle);
      m_io.setGoalDegrees(m_goal.in(Degrees));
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

  private static Angle toDrawingAngle(Angle armAngle) {
    return armAngle.minus(ElevatorConstants.kCarriageAngle);
  }
}
