package com.stiwta.flight;

import static com.stiwta.flight.Attitude.add;
import static com.stiwta.flight.Attitude.dot;
import static com.stiwta.flight.Attitude.length;
import static com.stiwta.flight.Attitude.normalize;
import static com.stiwta.flight.Attitude.scale;

/**
 * Flight physics with no Minecraft dependencies. Units: blocks per tick and degrees.
 * Angles follow Minecraft: negative pitch is nose up, positive roll is right wing down.
 *
 * In the air the velocity is its own state. Thrust pushes along the nose, gravity pulls down, and
 * the wings drag the velocity round towards the nose, only as hard as the airspeed allows.
 */
public final class FlightModel {
    public static final double GRAVITY = 0.025;
    public static final double MAX_G = 7;
    public static final double HARD_SPEED_LIMIT = 10;
    /** Take-off needs this multiple of the stall speed. */
    public static final double ROTATE_FACTOR = 1.15;
    /** Hitting anything faster than this (50 km/h) wrecks the plane. */
    public static final double CRASH_SPEED = 50 / 72.0;

    /** Share of the normal control rates left below the steering speed. */
    private static final double SLOW_AUTHORITY = 0.12;
    /** Full control and lift return over this much speed above the steering speed. */
    private static final double AUTHORITY_RAMP = 0.5;

    private static final double MILITARY_THRUST = 0.025;
    private static final double INDUCED_DRAG = 0.035;
    private static final double PITCH_RATE = 3.2;
    private static final double ROLL_RATE = 8;
    private static final double RUDDER_RATE = 0.9;
    /** Share of the gap between nose and flight path that the wings try to close each tick. */
    private static final double GRIP = 0.25;

    public static final class State {
        public double speed;
        public double vx, vy, vz;
        public float yaw, pitch, roll;
        /** Current rotation speeds about the plane's own axes, degrees per tick. */
        public double pitchRate, rollRate, yawRate;
        public float throttle;
        public boolean afterburner;
        public boolean gearDown = true;
        public boolean airbrake;
        public boolean onGround = true;
        /** Near or in a stall: little lift and poor control. */
        public boolean limited;
    }

    /** Each value is -1, 0 or 1. pitch 1 pulls the nose up, roll and yaw 1 go right. */
    public record Input(int throttle, int pitch, int roll, int yaw) {
        public static final Input NONE = new Input(0, 0, 0, 0);
    }

    public record Params(double maxSpeed, double afterburnerSpeed, double stallSpeed, double steeringSpeed) {
    }

    private FlightModel() {
    }

    public static void step(State s, Input in, Params p) {
        s.throttle = (float) clamp(s.throttle + in.throttle() * 0.025, 0, 1);
        if (s.throttle < 0.9f) {
            s.afterburner = false;
        }

        // drag is chosen so that level flight settles at the configured top speeds
        double levelInduced = INDUCED_DRAG / (MAX_G * MAX_G);
        double drag = (MILITARY_THRUST - levelInduced) / (p.maxSpeed() * p.maxSpeed());
        double thrust = s.throttle * MILITARY_THRUST;
        if (s.afterburner) {
            thrust = drag * p.afterburnerSpeed() * p.afterburnerSpeed() + levelInduced;
        }

        if (s.onGround) {
            stepGround(s, in, p, thrust, drag);
        } else {
            stepAir(s, in, p, thrust, drag);
        }
    }

    private static void stepGround(State s, Input in, Params p, double thrust, double drag) {
        s.limited = false;
        s.pitchRate = 0;
        s.rollRate = 0;
        s.yawRate = 0;
        s.roll = approach(wrap(s.roll), 0, 6);

        boolean canRotate = s.speed >= p.stallSpeed() * ROTATE_FACTOR;
        if (canRotate && in.pitch() > 0) {
            s.pitch = Math.max(s.pitch - 0.9f, -15);
        } else {
            s.pitch = approach(s.pitch, 0, 1.2f);
        }

        // Nose wheel steering: tight when slow, gentle at speed. A parked plane can still pivot slowly.
        double steer = s.speed < 0.25 ? 0.6 : 1 - 0.8 * clamp(s.speed / 2.5, 0, 1);
        s.yaw = wrap(s.yaw + (float) (in.yaw() * 2.5 * steer));

        double accel = thrust - drag * s.speed * s.speed - (s.throttle > 0 ? 0.0015 : 0.004);
        if (s.airbrake) {
            accel -= 0.008;
        }
        if (s.throttle <= 0 && in.throttle() < 0) {
            accel -= 0.025; // wheel brakes
        }
        s.speed = clamp(s.speed + accel, 0, HARD_SPEED_LIMIT);

        double pitch = Math.toRadians(s.pitch);
        double yaw = Math.toRadians(s.yaw);
        double horizontal = s.speed;
        if (s.pitch < -4 && canRotate) {
            s.vy = -Math.sin(pitch) * s.speed;
            horizontal = Math.cos(pitch) * s.speed;
        } else {
            s.vy = -0.08; // keeps the wheels on the ground
        }
        s.vx = -Math.sin(yaw) * horizontal;
        s.vz = Math.cos(yaw) * horizontal;
    }

    private static void stepAir(State s, Input in, Params p, double thrust, double drag) {
        Attitude attitude = new Attitude(s.yaw, s.pitch, s.roll);
        double[] velocity = {s.vx, s.vy, s.vz};
        // s.speed wins, so that a collision can slow the plane
        double carried = length(velocity);
        velocity = carried > 1e-6 ? scale(velocity, s.speed / carried) : scale(attitude.forward, s.speed);
        double speed = s.speed;

        // controls: very weak below the steering speed, limited by the G load when fast
        double authority = authority(speed, p);
        double gLimited = Math.toDegrees(MAX_G * GRAVITY / Math.max(speed, 0.1));
        double pitchTarget = in.pitch() * Math.min(PITCH_RATE * authority, gLimited * 1.1);
        double rollTarget = in.roll() * ROLL_RATE * authority;
        if (in.roll() == 0 && in.pitch() == 0 && Math.abs(s.roll) < 30) {
            rollTarget = -s.roll * 0.03; // small bank angles settle back to level
        }
        s.pitchRate += (pitchTarget - s.pitchRate) * 0.25;
        s.rollRate += (rollTarget - s.rollRate) * 0.3;
        s.yawRate += (in.yaw() * RUDDER_RATE * authority - s.yawRate) * 0.2;
        attitude.pitchUp(Math.toRadians(s.pitchRate));
        attitude.rollRight(Math.toRadians(s.rollRate));
        attitude.yawRight(Math.toRadians(s.yawRate));

        double[] direction = speed > 1e-6 ? scale(velocity, 1 / speed) : attitude.forward.clone();
        double attack = Math.acos(clamp(dot(direction, attitude.forward), -1, 1));
        double attackDegrees = Math.toDegrees(attack);

        // lift: too little below the stall speed, barely enough to turn below the steering speed,
        // then quickly up to the G limit. It fades at high angle of attack.
        double capacity = GRAVITY * liftLimit(speed, p);
        if (attackDegrees > 20) {
            capacity *= Math.max(0.3, 1 - (attackDegrees - 20) / 40);
        }
        double[] wingUp = normalize(add(attitude.up, scale(direction, -dot(attitude.up, direction))));
        double[] lift = scale(wingUp, GRAVITY * Math.max(0, wingUp[1])); // trimmed to hold level
        double[] across = normalize(add(attitude.forward, scale(direction, -dot(attitude.forward, direction))));
        lift = add(lift, scale(across, attack * speed * GRIP));
        double demand = length(lift);
        if (demand > capacity) {
            lift = scale(lift, capacity / demand);
        }

        double load = length(lift) / (GRAVITY * MAX_G);
        double resistance = drag * speed * speed + INDUCED_DRAG * load * load;
        if (s.gearDown) {
            resistance += 0.0005 * speed * speed;
        }
        if (s.airbrake) {
            resistance += 0.002 * speed * speed;
        }
        resistance = Math.min(resistance, speed);

        velocity = add(velocity, lift);
        velocity = add(velocity, scale(attitude.forward, thrust));
        velocity = add(velocity, scale(direction, -resistance));
        velocity[1] -= GRAVITY;

        double after = length(velocity);
        if (after > HARD_SPEED_LIMIT) {
            velocity = scale(velocity, HARD_SPEED_LIMIT / after);
            after = HARD_SPEED_LIMIT;
        }

        // the tail keeps the nose near the flight path; with little lift it drops
        if (after > 0.15) {
            boolean slow = after < p.stallSpeed();
            attitude.turnTowards(scale(velocity, 1 / after), slow ? 0.07 : 0.025);
        }
        if (speed < p.stallSpeed()) {
            double missing = 1 - speed / p.stallSpeed();
            attitude.turnTowards(new double[]{0, -1, 0}, 0.015 + 0.05 * missing); // the nose goes down
        }

        float[] angles = attitude.angles();
        s.yaw = angles[0];
        s.pitch = angles[1];
        s.roll = angles[2];
        if (in.pitch() == 0 && Math.abs(s.pitch) < 2 && Math.abs(s.roll) < 30) {
            s.pitch = approach(s.pitch, 0, 0.1f); // settles into level flight
        }
        s.vx = velocity[0];
        s.vy = velocity[1];
        s.vz = velocity[2];
        s.speed = after;
        s.limited = after < p.stallSpeed();
    }

    /** Whether touching the ground in this attitude wrecks the plane. */
    public static boolean crashesOnTouchdown(State s, double verticalSpeed, double speed) {
        boolean goodLanding = s.gearDown
                && verticalSpeed > -0.6
                && Math.abs(wrap(s.roll)) <= 25
                && s.pitch >= -25 && s.pitch <= 12;
        return !goodLanding && speed > CRASH_SPEED;
    }

    /** 1 is full control. */
    static double authority(double speed, Params p) {
        double above = (speed - p.steeringSpeed()) / AUTHORITY_RAMP;
        return clamp(SLOW_AUTHORITY + (1 - SLOW_AUTHORITY) * above, SLOW_AUTHORITY, 1);
    }

    /** The most the wings can pull, in G. */
    static double liftLimit(double speed, Params p) {
        double stall = p.stallSpeed();
        double steering = Math.max(p.steeringSpeed(), stall + 0.1);
        if (speed < stall) {
            return speed / stall * (speed / stall);
        }
        if (speed < steering) {
            return 1 + 0.3 * (speed - stall) / (steering - stall);
        }
        return Math.min(MAX_G, 1.3 + 3 * (speed - steering));
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float approach(float value, float target, float step) {
        return value < target ? Math.min(value + step, target) : Math.max(value - step, target);
    }

    private static float wrap(float degrees) {
        float d = degrees % 360;
        if (d >= 180) {
            d -= 360;
        }
        if (d < -180) {
            d += 360;
        }
        return d;
    }
}
