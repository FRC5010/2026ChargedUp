package first.robot.subsystems;

import static org.wpilib.units.Units.Degrees;
import static org.wpilib.units.Units.Meters;

import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.Distance;

import first.robot.Constants.ElevatorConstants;

public class SuperstructureData {
        // define the positions/angles of stuff for the states
        public static final SuperstructureData kUnhomed = new SuperstructureData(Degrees.of(0), Degrees.of(0),
                        ElevatorConstants.kStowed);

        public static final SuperstructureData kIdle = new SuperstructureData(Degrees.of(90), Degrees.of(90),
                        ElevatorConstants.kStowed);

        // when the robot is intaking something at a low level
        public static final SuperstructureData kIntakeLow = new SuperstructureData(Degrees.of(90), Degrees.of(45),
                        Meters.of(1.2));

        // when the robot is intaking something at a medium level
        public static final SuperstructureData kIntakeMid = new SuperstructureData(Degrees.of(90), Degrees.of(45),
                        Meters.of(1.2));

        // when the robot is intaking something at a high level
        public static final SuperstructureData kIntakeHigh = new SuperstructureData(Degrees.of(90), Degrees.of(45),
                        Meters.of(1.2));

        // when the robot is holding something
        public static final SuperstructureData kHoldingItem = new SuperstructureData(Degrees.of(1), Degrees.of(45),
                        Meters.of(1.2));

        // when the robot is scoring at a low level
        public static final SuperstructureData kScoreLow = new SuperstructureData(Degrees.of(1), Degrees.of(45),
                        Meters.of(0.5));

        // when the robot is scoring at a mid level
        public static final SuperstructureData kScoreMid = new SuperstructureData(Degrees.of(1), Degrees.of(45),
                        Meters.of(0.5));

        // when the robot is scoring at a high level
        public static final SuperstructureData kScoreHigh = new SuperstructureData(Degrees.of(1), Degrees.of(45),
                        Meters.of(0.5));

        // define parameters
        private final Angle wristAngle;
        private final Angle armAngle;
        private final Distance armDistance;

        // pass in values
        SuperstructureData(Angle _wristAngle, Angle _armAngle, Distance _armDistance) {
                this.wristAngle = _wristAngle;
                this.armAngle = _armAngle;
                this.armDistance = _armDistance;
        }

        public Angle armAngle() {
                return armAngle;
        }

        public Distance armDistance() {
                return armDistance;
        }

        public Angle wristAngle() {
                return wristAngle;
        }
}
