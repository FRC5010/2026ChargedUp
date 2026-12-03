package first.robot.subsystems;

import static org.wpilib.units.Units.Seconds;

import org.littletonrobotics.junction.Logger;
import org.wpilib.command3.Command;
import org.wpilib.command3.Scheduler;
import org.wpilib.command3.Trigger;
import org.wpilib.math.filter.Debouncer;

import first.robot.Constants.ArmConstants;
import first.robot.subsystems.mechanisms.Arm.Arm;

public class Superstructure {
  private final Elevator m_elevator;
  private final Arm m_arm;
  private SuperstructureState m_state = SuperstructureState.UNHOMED;

  private final Debouncer m_pieceFilter = new Debouncer(ArmConstants.kBeamDebounce.in(Seconds));

  public Superstructure(Elevator elevator, Arm arm) {
    m_elevator = elevator;
    m_arm = arm;
    Scheduler.getDefault().addPeriodic(this::periodic);
  }

  private void periodic() {
    boolean hasPiece = m_pieceFilter.calculate(m_arm.hasGamePiece());

    switch (m_state) {
      case UNHOMED -> {
        if (m_elevator.isHomed()) {
          m_state = SuperstructureState.IDLE;
        }
      }
      case INTAKELOW, INTAKEMID, INTAKEHIGH -> {
        if (hasPiece) {
          m_state = SuperstructureState.HOLDINGITEM;
        }
      }
      case HOLDINGITEM, SCORELOW, SCOREMID, SCOREHIGH -> {
        if (!hasPiece) {
          m_state = SuperstructureState.IDLE;
        }
      }
      case IDLE -> {
        // Nothing happens here on its own. Somebody has to ask.
      }
    }

    Logger.recordOutput("Superstructure/State", m_state.name());

  }

  /**
   * What the robot is doing. Everything downstream reads this instead of sensors.
   */
  public SuperstructureState getState() {
    return m_state;
  }

  /**
   * True exactly while the robot is in this state, as a Trigger you can bind to.
   */
  public Trigger inState(SuperstructureState state) {
    return new Trigger(() -> m_state == state);
  }
  // --- Requests: button-bound, guarded, and nothing but a mode switch. ---

  public Command requestIntake(char level) {
    return switch (level) {
      case 'l' ->
        request(SuperstructureState.INTAKELOW);
      case 'm' ->
        request(SuperstructureState.INTAKEMID);
      case 'h' ->
        request(SuperstructureState.INTAKEHIGH);
      default ->
        request(SuperstructureState.INTAKELOW);
    };
  }

  // idle request
  public Command requestIdle() {
    return request(SuperstructureState.IDLE);
  }

  // score requests
  public Command requestScore(char level) {
    return switch (level) {
      case 'l' -> request(SuperstructureState.SCORELOW);
      case 'm' -> request(SuperstructureState.SCOREMID);
      case 'h' -> request(SuperstructureState.SCOREHIGH);
      default -> request(SuperstructureState.INTAKELOW);
    };
  }

  private Command request(SuperstructureState next) {
    return Command.noRequirements(coroutine -> {
      if (!allow(next)) {
        return;
      }
      m_state = next;
    })
        .named("Request " + next.name());
  }

  /**
   * Legality check, logged on refusal — a refused request looks identical to a
   * broken button otherwise.
   */
  private boolean allow(SuperstructureState next) {
    boolean ok = m_state.canGoTo(next);
    if (!ok) {
      Logger.recordOutput("Superstructure/Rejected", m_state + " -> " + next);
    }
    return ok;
  }
  // --- Motion: inState-bound, unguarded, because arriving already means yes. ---

  /**
   * Both steps require Arm — the same Mechanism — so this has to be a sequence,
   * not a parallel.
   */
  public Command intakeMotion(char level) {
    switch (level) {
      case 'l':
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kIntakeLow.armAngle()),
            m_arm.runRoller(ArmConstants.kIntakeSpeed))
            .named("IntakeLow");
      case 'm':
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kIntakeMid.armAngle()),
            m_arm.runRoller(ArmConstants.kIntakeSpeed))
            .named("Intake Motion");
      case 'h':
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kIntakeHigh.armAngle()),
            m_arm.runRoller(ArmConstants.kIntakeSpeed))
            .named("Intake Motion");
      default:
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kIntakeMid.armAngle()),
            m_arm.runRoller(ArmConstants.kIntakeSpeed))
            .named("Intake Motion");
    }
  }

  /**
   * The handoff — the thing Lesson 22 did without being able to name it. Arm
   * and elevator require different Mechanisms, so this may run in parallel.
   */
  public Command handoffMotion(char level) {
    return Command.parallel(
        m_arm.goToAngle(SuperstructureState.INTAKELOW.armAngle()),
        m_elevator.goToHeight(SuperstructureState.INTAKELOW.armDistance()))
        .named("Handoff Motion");
  }

  /** Roller out. The piece leaving is what ends the state, not a timer. */
  public Command scoreMotion(char level) {
    switch (level) {
      case 'l':
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kScoreLow.armAngle()),
            m_arm.runRoller(ArmConstants.kEjectSpeed))
            .named("IntakeLow");
      case 'm':
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kScoreMid.armAngle()),
            m_arm.runRoller(ArmConstants.kEjectSpeed))
            .named("Intake Motion");
      case 'h':
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kScoreHigh.armAngle()),
            m_arm.runRoller(ArmConstants.kEjectSpeed))
            .named("Intake Motion");
      default:
        return Command.sequence(
            m_arm.goToAngle(SuperstructureData.kScoreLow.armAngle()),
            m_arm.runRoller(ArmConstants.kEjectSpeed))
            .named("Intake Motion");
    }
  }

  /** Back to neutral: arm stowed, elevator down. */
  public Command idleMotion() {
    return Command.parallel(
        m_arm.goToAngle(SuperstructureState.IDLE.armAngle()),
        m_elevator.goToHeight(SuperstructureState.IDLE.armDistance()))
        .named("Idle Motion");
  }

}