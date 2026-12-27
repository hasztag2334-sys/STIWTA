package com.stiwta.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A non-living entity that moves smoothly on clients that are not simulating it. */
public abstract class InterpolatedEntity extends Entity {
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYaw;
    private float lerpPitch;

    protected InterpolatedEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yRot;
        lerpPitch = xRot;
        lerpSteps = Math.min(Math.max(steps, 1), maxLerpSteps());
    }

    /** Few steps: a fast entity trails behind by about this many ticks of flight. */
    protected int maxLerpSteps() {
        return 2;
    }

    /** Call once per tick. */
    protected void tickInterpolation() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            return;
        }
        if (lerpSteps > 0) {
            double f = 1.0 / lerpSteps;
            setPos(getX() + (lerpX - getX()) * f, getY() + (lerpY - getY()) * f, getZ() + (lerpZ - getZ()) * f);
            setYRot(getYRot() + (float) (Mth.wrapDegrees(lerpYaw - getYRot()) * f));
            setXRot(getXRot() + (float) ((lerpPitch - getXRot()) * f));
            lerpSteps--;
        }
    }
}
