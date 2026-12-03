package first.robot.subsystems;

import static org.wpilib.units.Units.Degrees;

import org.littletonrobotics.junction.Logger;
import org.littletonrobotics.junction.mechanism.LoggedMechanism2d;
import org.littletonrobotics.junction.mechanism.LoggedMechanismLigament2d;
import org.littletonrobotics.junction.mechanism.LoggedMechanismRoot2d;

import first.robot.Constants.ArmConstants;
import first.robot.Constants.ElevatorConstants;
import first.robot.Constants.VisualizerConstants;
import first.robot.Constants.WristConstants;
import first.robot.subsystems.mechanisms.Arm.Arm;

public class SuperstructureVisualizer {

  private final Arm arm;
  private final Elevator elevator;
  private final Wrist wrist;

  private final LoggedMechanism2d m_canvas = new LoggedMechanism2d(
      VisualizerConstants.kCanvasWidth, VisualizerConstants.kCanvasHeight);
  private final LoggedMechanismRoot2d m_pivot = m_canvas.getRoot(
      "Arm Pivot", VisualizerConstants.kPivotX, VisualizerConstants.kPivotY);
  private final LoggedMechanismLigament2d m_elevator = m_pivot.append(
      new LoggedMechanismLigament2d("Elevator", ElevatorConstants.kMinHeight, ArmConstants.kMinAngle));
  private final LoggedMechanismLigament2d m_wrist = m_elevator.append(
      new LoggedMechanismLigament2d("Wrist", WristConstants.kWristLength, Degrees.of(0)));
  // constructor takes Arm, Elevator, Wrist

  public SuperstructureVisualizer(Elevator elevator, Arm arm, Wrist wrist) {
    this.elevator = elevator;
    this.arm = arm;
    this.wrist = wrist;
  }

  public void update() {
    m_elevator.setAngle(arm.getAngleDegrees()); // degrees, from the parent (horizontal)
    m_elevator.setLength(elevator.getHeightMeters());
    m_wrist.setAngle(wristDrawingDegrees(arm.getAngleDegrees(), wrist.getAngleDegrees()));
    m_elevator.setColor(elevator.atGoal() ? VisualizerConstants.kAtGoalColor : VisualizerConstants.kMovingColor); // each
                                                                                                                  // ligament
                                                                                                                  // has
                                                                                                                  // its
                                                                                                                  // own
                                                                                                                  // color
                                                                                                                  // now
    m_wrist.setColor(wrist.atGoal() ? WristConstants.kAtGoalColor : WristConstants.kMovingColor);
    Logger.recordOutput("Superstructure/Mechanism", m_canvas);
  }

  /**
   * Pure math: test it without hardware (see section 7). Relative wrist, in-line
   * zero → no offset.
   */
  static double wristDrawingDegrees(double armDeg, double wristDeg) {
    return wristDeg;
  }
}