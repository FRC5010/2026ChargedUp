package first.robot.subsystems;

import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.Distance;

public enum SuperstructureState {
    UNHOMED(SuperstructureData.kUnhomed),
    IDLE(SuperstructureData.kIdle),
    INTAKELOW(SuperstructureData.kIntakeLow),
    INTAKEMID(SuperstructureData.kIntakeMid),
    INTAKEHIGH(SuperstructureData.kIntakeHigh),
    HOLDINGITEM(SuperstructureData.kHoldingItem),
    SCORELOW(SuperstructureData.kScoreLow),
    SCOREMID(SuperstructureData.kScoreMid),
    SCOREHIGH(SuperstructureData.kScoreHigh);

    private final SuperstructureData m_SuperstructureData;

    SuperstructureState(SuperstructureData stateParameters) {
        m_SuperstructureData = stateParameters;
    }

    public SuperstructureData state() {
        return m_SuperstructureData;
    }

    public boolean canGoTo(SuperstructureState next) {
        return switch (this) {
            case UNHOMED -> false;

            // idle cases
            case IDLE -> next == INTAKELOW || next == INTAKEMID || next == INTAKEHIGH;

            // holding cases
            case HOLDINGITEM -> next == SCORELOW || next == SCOREMID || next == SCOREHIGH || next == IDLE;

            // intaking cases
            case INTAKELOW -> next == HOLDINGITEM || next == IDLE;
            case INTAKEMID -> next == HOLDINGITEM || next == IDLE;
            case INTAKEHIGH -> next == HOLDINGITEM || next == IDLE;

            // scoring cases
            case SCORELOW -> next == IDLE;
            case SCOREMID -> next == IDLE;
            case SCOREHIGH -> next == IDLE;
        };
    }

    public Angle armAngle() {
        return m_SuperstructureData.armAngle();
    }

    public Distance armDistance() {
        return m_SuperstructureData.armDistance();
    }

    public Angle wristAngle() {
        return m_SuperstructureData.wristAngle();
    }
}

// current plan:
/*
 * 
 * what im already thinking is to make a data object that stores "paramaters"
 * that are passed in through the robot's
 * different subsystems
 * 
 * 
 * then ill assign each enum type to an instance of the object that is specific
 * to that state
 * like:
 * IDLE = new robotState(armAngle: #, armExtensionL);
 * 
 * as of 11/6/26 i am done with the data object part!
 * 
 */
