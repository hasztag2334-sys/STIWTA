package com.stiwta.flight;

/**
 * Orientation as the airframe's own axes. Yaw, pitch and roll (Minecraft's signs) are only how it
 * is stored and drawn: rotations are applied to these axes, so loops pass through the vertical.
 */
public final class Attitude {
    public double[] forward;
    public double[] left;
    public double[] up;

    public Attitude(float yaw, float pitch, float roll) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        double r = Math.toRadians(roll);
        forward = new double[]{-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p)};
        double[] right0 = {-Math.cos(y), 0, -Math.sin(y)};
        double[] up0 = cross(right0, forward);
        up = add(scale(up0, Math.cos(r)), scale(right0, Math.sin(r)));
        left = cross(up, forward);
    }

    private Attitude(double[] forward, double[] up) {
        this.forward = normalize(forward);
        this.up = normalize(add(up, scale(this.forward, -dot(up, this.forward))));
        this.left = cross(this.up, this.forward);
    }

    /** Nose towards the wing-up side. */
    public void pitchUp(double radians) {
        double[] f = add(scale(forward, Math.cos(radians)), scale(up, Math.sin(radians)));
        up = add(scale(up, Math.cos(radians)), scale(forward, -Math.sin(radians)));
        forward = f;
    }

    /** Right wing down. */
    public void rollRight(double radians) {
        double[] u = add(scale(up, Math.cos(radians)), scale(left, -Math.sin(radians)));
        left = add(scale(left, Math.cos(radians)), scale(up, Math.sin(radians)));
        up = u;
    }

    /** Nose towards the right wing. */
    public void yawRight(double radians) {
        double[] f = add(scale(forward, Math.cos(radians)), scale(left, -Math.sin(radians)));
        left = add(scale(left, Math.cos(radians)), scale(forward, Math.sin(radians)));
        forward = f;
    }

    /** Swings the nose part of the way towards a direction, without adding roll. */
    public void turnTowards(double[] direction, double fraction) {
        double[] axis = cross(forward, direction);
        double sin = length(axis);
        if (sin < 1e-9) {
            return;
        }
        double angle = Math.atan2(sin, dot(forward, direction)) * fraction;
        double[] k = scale(axis, 1 / sin);
        forward = rotate(forward, k, angle);
        up = rotate(up, k, angle);
        left = rotate(left, k, angle);
    }

    /** {yaw, pitch, roll} in degrees. */
    public float[] angles() {
        double horizontal = Math.hypot(forward[0], forward[2]);
        double yaw;
        if (horizontal > 1e-9) {
            yaw = Math.atan2(-forward[0], forward[2]);
        } else if (forward[1] > 0) { // straight up: the top of the airframe points backwards
            yaw = Math.atan2(up[0], -up[2]);
        } else { // straight down: the top points forwards
            yaw = Math.atan2(-up[0], up[2]);
        }
        double pitch = Math.atan2(-forward[1], horizontal);
        double[] right0 = {-Math.cos(yaw), 0, -Math.sin(yaw)};
        double[] up0 = cross(right0, forward);
        double roll = Math.atan2(dot(up, right0), dot(up, up0));
        return new float[]{(float) Math.toDegrees(yaw), (float) Math.toDegrees(pitch), (float) Math.toDegrees(roll)};
    }

    /** Blends two {yaw, pitch, roll} attitudes as rotations, which stays smooth through the vertical. */
    public static float[] blend(float[] from, float[] to, float fraction) {
        Attitude a = new Attitude(from[0], from[1], from[2]);
        Attitude b = new Attitude(to[0], to[1], to[2]);
        double[] f = add(scale(a.forward, 1 - fraction), scale(b.forward, fraction));
        double[] u = add(scale(a.up, 1 - fraction), scale(b.up, fraction));
        if (length(f) < 1e-6 || length(u) < 1e-6) {
            return fraction < 0.5f ? from.clone() : to.clone();
        }
        return new Attitude(f, u).angles();
    }

    static double[] add(double[] a, double[] b) {
        return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    static double[] scale(double[] a, double s) {
        return new double[]{a[0] * s, a[1] * s, a[2] * s};
    }

    static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    static double length(double[] a) {
        return Math.sqrt(dot(a, a));
    }

    static double[] normalize(double[] a) {
        double length = length(a);
        return length < 1e-12 ? new double[]{0, 0, 0} : scale(a, 1 / length);
    }

    static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] rotate(double[] v, double[] k, double angle) {
        return add(add(scale(v, Math.cos(angle)), scale(cross(k, v), Math.sin(angle))),
                scale(k, dot(k, v) * (1 - Math.cos(angle))));
    }
}
