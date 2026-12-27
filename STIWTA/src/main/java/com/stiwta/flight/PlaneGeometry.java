package com.stiwta.flight;

/**
 * Where things are on the airframe, in blocks, as (left, up, forward) from the plane's origin.
 * The renderer applies the same rotations in the same order, so keep the two in step.
 */
public final class PlaneGeometry {
    /** Pitch and roll turn about this point: fuselage axis height, above the main wheels. */
    public static final double PIVOT_UP = 1.75;
    public static final double PIVOT_FORWARD = -21.5 / 16;

    /** The pilot's eyes. The seat sits at (0, 1.5, 1.5). */
    public static final double PILOT_EYE_UP = 2.52;
    public static final double PILOT_FORWARD = 1.5;

    /** Underside of the mounted RN-24, which is the origin of the bomb model. */
    public static final double BOMB_UP = 5.91 / 16;
    public static final double BOMB_FORWARD = -7.0 / 16;

    public static final double EXHAUST_UP = 28.0 / 16;
    public static final double EXHAUST_FORWARD = -122.0 / 16;

    public static final double WINGTIP_LEFT = 56.5 / 16;
    public static final double WINGTIP_UP = 24.4 / 16;
    public static final double WINGTIP_FORWARD = -60.0 / 16;

    /** Tip of the nose cone, without the thin probe in front of it. */
    public static final double NOSE_UP = 36.0 / 16;
    public static final double NOSE_FORWARD = 86.0 / 16;

    private PlaneGeometry() {
    }

    /** World-space offset {x, y, z} of an airframe point from the plane's position. */
    public static double[] toWorldOffset(double left, double up, double forward,
                                         float yaw, float pitch, float roll) {
        double x = left;
        double y = up - PIVOT_UP;
        double z = forward - PIVOT_FORWARD;

        // roll (about the nose axis)
        double r = Math.toRadians(roll);
        double x1 = x * Math.cos(r) - y * Math.sin(r);
        double y1 = x * Math.sin(r) + y * Math.cos(r);

        // pitch (about the wing axis)
        double p = Math.toRadians(pitch);
        double y2 = y1 * Math.cos(p) - z * Math.sin(p);
        double z2 = y1 * Math.sin(p) + z * Math.cos(p);

        y2 += PIVOT_UP;
        z2 += PIVOT_FORWARD;

        // yaw (about the vertical axis)
        double w = Math.toRadians(yaw);
        double x3 = x1 * Math.cos(w) - z2 * Math.sin(w);
        double z3 = x1 * Math.sin(w) + z2 * Math.cos(w);

        return new double[]{x3, y2, z3};
    }

    /**
     * The view of someone sitting in the cockpit. Their head angles are taken relative to the
     * airframe and turned into world {yaw, pitch, roll} for the camera, so looking straight
     * ahead means looking down the nose whatever the plane is doing.
     */
    public static float[] cockpitView(float planeYaw, float planePitch, float planeRoll,
                                      float headYaw, float headPitch) {
        Attitude plane = new Attitude(planeYaw, planePitch, planeRoll);
        plane.yawRight(Math.toRadians(headYaw));
        plane.pitchUp(-Math.toRadians(headPitch));
        return plane.angles();
    }
}
