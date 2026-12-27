package com.stiwta.entity;

import com.stiwta.StiwtaConfig;
import com.stiwta.flight.Attitude;
import com.stiwta.flight.FlightModel;
import com.stiwta.flight.PlaneGeometry;
import com.stiwta.network.ActionPayload;
import com.stiwta.network.ControlPayload;
import com.stiwta.nuke.Nuke;
import com.stiwta.registry.ModEntities;
import com.stiwta.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The flyable MiG-21bis. Like a boat, it is simulated by the pilot's client;
 * the server takes over when nobody is in the seat.
 */
public class Mig21Entity extends InterpolatedEntity implements GeoEntity {
    private static final EntityDataAccessor<Float> THROTTLE = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> YAW = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PITCH = data(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> TRAILS = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AFTERBURNER = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GEAR_DOWN = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AIRBRAKE = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AIRBORNE = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BOMB_LOADED = data(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CONTROLS = data(EntityDataSerializers.INT);

    private static final float MAX_DAMAGE = 40;
    private static final int NEUTRAL_CONTROLS = 13;

    private static final RawAnimation GEAR_RETRACT = RawAnimation.begin().thenPlayAndHold("gear_retract");
    private static final RawAnimation GEAR_EXTEND = RawAnimation.begin().thenPlayAndHold("gear_extend");
    private static final RawAnimation CANOPY_OPEN = RawAnimation.begin().thenPlayAndHold("canopy_open");
    private static final RawAnimation CANOPY_CLOSE = RawAnimation.begin().thenPlayAndHold("canopy_close");
    private static final RawAnimation AIRBRAKE_OPEN = RawAnimation.begin().thenPlayAndHold("airbrake_open");
    private static final RawAnimation AIRBRAKE_CLOSE = RawAnimation.begin().thenPlayAndHold("airbrake_close");
    private static final RawAnimation AFTERBURNER_LOOP = RawAnimation.begin().thenLoop("afterburner_loop");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final FlightModel.State state = new FlightModel.State();
    private FlightModel.Input input = FlightModel.Input.NONE;
    private boolean stateLoaded;
    private boolean crashReported;
    private boolean crashing;
    private int airTicks;
    private float damage;

    // Client-side visuals, each with the previous tick's value for interpolation
    private float[] view = new float[3];
    private float[] viewO = new float[3];
    private boolean viewReady;
    private float seatYaw;
    private Vec3 lastTipLeft;
    private Vec3 lastTipRight;
    /** Server side: the velocity the pilot's client last reported. */
    private Vec3 reportedVelocity = Vec3.ZERO;
    private float stickPitch;
    private float stickPitchO;
    private float stickRoll;
    private float stickRollO;
    private float stickYaw;
    private float stickYawO;
    private float wheelAngle;
    private float wheelAngleO;
    private float flaps;
    private float flapsO;
    private boolean gearHasMoved;
    private boolean canopyHasOpened;
    private boolean airbrakeHasOpened;

    public Mig21Entity(EntityType<? extends Mig21Entity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        setNoGravity(true); // gravity is part of the flight model
    }

    private static <T> EntityDataAccessor<T> data(net.minecraft.network.syncher.EntityDataSerializer<T> serializer) {
        return SynchedEntityData.defineId(Mig21Entity.class, serializer);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(THROTTLE, 0f);
        builder.define(SPEED, 0f);
        builder.define(ROLL, 0f);
        builder.define(YAW, 0f);
        builder.define(PITCH, 0f);
        builder.define(TRAILS, false);
        builder.define(AFTERBURNER, false);
        builder.define(GEAR_DOWN, true);
        builder.define(AIRBRAKE, false);
        builder.define(AIRBORNE, false);
        builder.define(BOMB_LOADED, false);
        builder.define(CONTROLS, NEUTRAL_CONTROLS);
    }

    // ---------------------------------------------------------------- state

    public float getThrottle() {
        return stateLoaded ? state.throttle : entityData.get(THROTTLE);
    }

    public double getAirspeed() {
        return stateLoaded ? state.speed : entityData.get(SPEED);
    }

    /** Current {yaw, pitch, roll} of the airframe, from whoever knows it best. */
    public float[] attitude() {
        if (stateLoaded) {
            return new float[]{state.yaw, state.pitch, state.roll};
        }
        if (level().isClientSide && viewReady) {
            return view.clone();
        }
        return syncedAttitude();
    }

    /** For drawing: blended between ticks as a rotation, so loops do not flip. */
    public float[] attitude(float partialTick) {
        return viewReady ? Attitude.blend(viewO, view, partialTick) : attitude();
    }

    private float[] syncedAttitude() {
        return new float[]{entityData.get(YAW), entityData.get(PITCH), entityData.get(ROLL)};
    }

    /** Points a newly placed plane. */
    public void face(float yaw) {
        setYRot(yaw);
        entityData.set(YAW, yaw);
    }

    /** The heading already added to the local pilot's head angles. */
    public float seatYaw() {
        return seatYaw;
    }

    public boolean isAfterburnerOn() {
        return stateLoaded ? state.afterburner : entityData.get(AFTERBURNER);
    }

    public boolean isGearDown() {
        return stateLoaded ? state.gearDown : entityData.get(GEAR_DOWN);
    }

    public boolean isAirbrakeOut() {
        return stateLoaded ? state.airbrake : entityData.get(AIRBRAKE);
    }

    public boolean isAirborne() {
        return stateLoaded ? !state.onGround : entityData.get(AIRBORNE);
    }

    public boolean isBombLoaded() {
        return entityData.get(BOMB_LOADED);
    }

    /** Someone is in the seat, or the engine has not spooled down yet. */
    public boolean isEngineRunning() {
        return isVehicle() || getThrottle() > 0.01f || isAirborne();
    }

    /** Stalled: wingtip trails and the stall warning. */
    public boolean isStalled() {
        return isAirborne() && (stateLoaded ? state.limited : entityData.get(TRAILS));
    }

    public float getStickPitch(float partialTick) {
        return Mth.lerp(partialTick, stickPitchO, stickPitch);
    }

    public float getStickRoll(float partialTick) {
        return Mth.lerp(partialTick, stickRollO, stickRoll);
    }

    public float getStickYaw(float partialTick) {
        return Mth.lerp(partialTick, stickYawO, stickYaw);
    }

    public float getWheelAngle(float partialTick) {
        return Mth.lerp(partialTick, wheelAngleO, wheelAngle);
    }

    public float getFlaps(float partialTick) {
        return Mth.lerp(partialTick, flapsO, flaps);
    }

    /** Whether the gear has been retracted since this client started drawing the plane. */
    public boolean hasGearMoved() {
        return gearHasMoved;
    }

    public Vec3 worldPoint(double left, double up, double forward) {
        float[] attitude = attitude();
        double[] offset = PlaneGeometry.toWorldOffset(left, up, forward, attitude[0], attitude[1], attitude[2]);
        return position().add(offset[0], offset[1], offset[2]);
    }

    // ---------------------------------------------------------------- pilot controls (client side)

    public void setInput(FlightModel.Input input) {
        this.input = input;
    }

    public void toggleGear() {
        ensureStateLoaded();
        if (!state.onGround) {
            state.gearDown = !state.gearDown;
        }
    }

    public void toggleAfterburner() {
        ensureStateLoaded();
        state.afterburner = !state.afterburner;
        if (state.afterburner) {
            state.throttle = 1;
        }
    }

    public void toggleAirbrake() {
        ensureStateLoaded();
        state.airbrake = !state.airbrake;
    }

    // ---------------------------------------------------------------- simulation

    @Override
    public void tick() {
        super.tick();
        tickInterpolation();

        if (isControlledByLocalInstance()) {
            ensureStateLoaded();
            simulate();
        } else {
            stateLoaded = false;
        }

        if (level().isClientSide) {
            tickVisuals();
        } else if (damage > 0) {
            damage = Math.max(0, damage - 0.05f);
        }
    }

    private void ensureStateLoaded() {
        if (stateLoaded) {
            return;
        }
        float[] attitude = syncedAttitude();
        state.yaw = attitude[0];
        state.pitch = attitude[1];
        state.roll = attitude[2];
        state.pitchRate = state.rollRate = state.yawRate = 0;
        state.throttle = entityData.get(THROTTLE);
        state.speed = entityData.get(SPEED);
        state.afterburner = entityData.get(AFTERBURNER);
        state.gearDown = entityData.get(GEAR_DOWN);
        state.airbrake = entityData.get(AIRBRAKE);
        state.onGround = !entityData.get(AIRBORNE);
        Vec3 velocity = !level().isClientSide && reportedVelocity.lengthSqr() > 0 ? reportedVelocity
                : Vec3.directionFromRotation(state.pitch, state.yaw).scale(state.speed);
        state.vx = velocity.x;
        state.vy = velocity.y;
        state.vz = velocity.z;
        airTicks = state.onGround ? 0 : 100;
        stateLoaded = true;
    }

    private void simulate() {
        if (crashReported) {
            return;
        }
        boolean piloted = getControllingPassenger() != null;
        if (!piloted) {
            state.throttle = state.throttle > 0.02f ? state.throttle * 0.9f : 0;
            state.afterburner = false;
        }

        boolean wasOnGround = state.onGround;
        FlightModel.step(state, piloted ? input : FlightModel.Input.NONE, new FlightModel.Params(
                StiwtaConfig.SERVER.topSpeed.get(),
                StiwtaConfig.SERVER.afterburnerTopSpeed.get(),
                StiwtaConfig.SERVER.stallSpeedKmh.get() / 72,
                StiwtaConfig.SERVER.steeringSpeedKmh.get() / 72));
        setYRot(state.yaw);
        setXRot(state.pitch);

        double speed = state.speed;
        double climb = state.vy;
        setDeltaMovement(state.vx, state.vy, state.vz);
        boolean fast = speed > FlightModel.CRASH_SPEED;
        boolean crashed = fast && hitsEntity(getDeltaMovement()); // looked up along the way, before moving
        Vec3 before = position();
        move(MoverType.SELF, getDeltaMovement());

        boolean nowOnGround = onGround();
        // short hops off a bump or a ledge while taxiing are not landings
        if (!wasOnGround && nowOnGround && (airTicks > 10 || climb < -0.6)) {
            crashed |= FlightModel.crashesOnTouchdown(state, climb, speed);
        }
        if (horizontalCollision) {
            crashed |= fast;
            state.speed = Math.min(state.speed, 0.1);
        }
        if (verticalCollision && !nowOnGround && climb > 0) {
            crashed |= fast; // flew up into something
        }
        if (isInWater()) {
            crashed |= fast;
            state.speed *= 0.9;
        }
        crashed |= fast && clipsBlock(position().subtract(before));
        state.onGround = nowOnGround;
        airTicks = nowOnGround ? 0 : airTicks + 1;

        if (crashed && StiwtaConfig.SERVER.crashes.get()) {
            if (level().isClientSide) {
                crashReported = true;
                PacketDistributor.sendToServer(new ActionPayload(getId(), ActionPayload.CRASH,
                        getX(), getY(), getZ()));
            } else {
                crash(position());
            }
            return;
        }

        if (level().isClientSide) {
            PacketDistributor.sendToServer(new ControlPayload(getId(), state.throttle, (float) state.speed,
                    state.yaw, state.pitch, state.roll, (float) state.vx, (float) state.vy, (float) state.vz,
                    ControlPayload.flags(state.afterburner, state.gearDown, state.airbrake, !state.onGround,
                            state.limited),
                    encodeControls(input)));
        } else {
            entityData.set(THROTTLE, state.throttle);
            entityData.set(SPEED, (float) state.speed);
            entityData.set(ROLL, state.roll);
            entityData.set(YAW, state.yaw);
            entityData.set(PITCH, state.pitch);
            entityData.set(TRAILS, state.limited);
            reportedVelocity = new Vec3(state.vx, state.vy, state.vz);
            entityData.set(AFTERBURNER, state.afterburner);
            entityData.set(GEAR_DOWN, state.gearDown);
            entityData.set(AIRBRAKE, state.airbrake);
            entityData.set(AIRBORNE, !state.onGround);
            entityData.set(CONTROLS, NEUTRAL_CONTROLS);
        }
    }

    /** Mobs, players, boats and other things that do not stop the plane by themselves. */
    private boolean hitsEntity(Vec3 motion) {
        AABB box = getBoundingBox();
        Vec3 from = box.getCenter();
        Vec3 to = from.add(motion);
        return !level().getEntities(this, box.expandTowards(motion), other -> {
            if (!other.isPickable() || other.isSpectator() || other.getRootVehicle() == this) {
                return false;
            }
            AABB reach = other.getBoundingBox().inflate(box.getXsize() / 2, box.getYsize() / 2, box.getZsize() / 2);
            return reach.contains(from) || reach.clip(from, to).isPresent();
        }).isEmpty();
    }

    /** The nose and wingtips reach far outside the hitbox, so they are traced against blocks. */
    private boolean clipsBlock(Vec3 moved) {
        Vec3 middle = position().add(0, getBbHeight() / 2, 0);
        for (Vec3 point : new Vec3[]{
                worldPoint(0, PlaneGeometry.NOSE_UP, PlaneGeometry.NOSE_FORWARD),
                worldPoint(PlaneGeometry.WINGTIP_LEFT, PlaneGeometry.WINGTIP_UP, PlaneGeometry.WINGTIP_FORWARD),
                worldPoint(-PlaneGeometry.WINGTIP_LEFT, PlaneGeometry.WINGTIP_UP, PlaneGeometry.WINGTIP_FORWARD)}) {
            if (hitsSide(middle, point) || hitsSide(point.subtract(moved), point)) {
                return true;
            }
        }
        return false;
    }

    /** Tops of blocks do not count: touching the ground from above is judged as a landing. */
    private boolean hitsSide(Vec3 from, Vec3 to) {
        BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        return hit.getType() != HitResult.Type.MISS && hit.getDirection() != Direction.UP;
    }

    /** Server side: the state reported by the pilot's client. */
    public void applyControl(ControlPayload payload) {
        if (!Float.isFinite(payload.throttle()) || !Float.isFinite(payload.speed())
                || !Float.isFinite(payload.roll()) || !Float.isFinite(payload.yaw())
                || !Float.isFinite(payload.pitch())) {
            return;
        }
        entityData.set(THROTTLE, Mth.clamp(payload.throttle(), 0, 1));
        entityData.set(SPEED, Mth.clamp(payload.speed(), 0, 10));
        entityData.set(ROLL, Mth.wrapDegrees(payload.roll()));
        entityData.set(YAW, Mth.wrapDegrees(payload.yaw()));
        entityData.set(PITCH, Mth.clamp(payload.pitch(), -90, 90));
        entityData.set(TRAILS, payload.has(ControlPayload.TRAILS));
        entityData.set(AFTERBURNER, payload.has(ControlPayload.AFTERBURNER));
        entityData.set(GEAR_DOWN, payload.has(ControlPayload.GEAR_DOWN));
        entityData.set(AIRBRAKE, payload.has(ControlPayload.AIRBRAKE));
        entityData.set(AIRBORNE, payload.has(ControlPayload.AIRBORNE));
        entityData.set(CONTROLS, Mth.clamp(payload.controls(), 0, 26));

        Vec3 velocity = new Vec3(payload.vx(), payload.vy(), payload.vz());
        if (velocity.lengthSqr() < 144) { // also false for NaN
            reportedVelocity = velocity;
            // Vanilla rejects a vehicle that moves much further than its velocity suggests. Tripling
            // it leaves room for three movement packets arriving in one server tick at full speed.
            setDeltaMovement(velocity.scale(3));
        }
    }

    private static int encodeControls(FlightModel.Input in) {
        return (in.pitch() + 1) + 3 * (in.roll() + 1) + 9 * (in.yaw() + 1);
    }

    private void tickVisuals() {
        float[] target = stateLoaded ? new float[]{state.yaw, state.pitch, state.roll} : syncedAttitude();
        if (!viewReady) {
            view = target;
        }
        viewO = view;
        view = stateLoaded || !viewReady ? target : Attitude.blend(view, target, 0.6f);
        viewReady = true;

        int controls = stateLoaded ? encodeControls(input) : entityData.get(CONTROLS);
        stickPitchO = stickPitch;
        stickRollO = stickRoll;
        stickYawO = stickYaw;
        stickPitch += (controls % 3 - 1 - stickPitch) * 0.35f;
        stickRoll += (controls / 3 % 3 - 1 - stickRoll) * 0.35f;
        stickYaw += (controls / 9 - 1 - stickYaw) * 0.35f;

        flapsO = flaps;
        flaps = Mth.approach(flaps, isGearDown() ? 25 : 0, 1.5f); // flaps follow the gear

        wheelAngleO = wheelAngle;
        if (!isAirborne()) {
            double dx = getX() - xo;
            double dz = getZ() - zo;
            wheelAngle += (float) (Math.sqrt(dx * dx + dz * dz) / 0.4);
        }

        tickTrails();

        if (isAfterburnerOn()) {
            Vec3 nozzle = worldPoint(0, PlaneGeometry.EXHAUST_UP, PlaneGeometry.EXHAUST_FORWARD);
            Vec3 back = nozzle.subtract(worldPoint(0, PlaneGeometry.EXHAUST_UP, PlaneGeometry.EXHAUST_FORWARD + 1));
            level().addParticle(ParticleTypes.LARGE_SMOKE, nozzle.x + back.x * 2, nozzle.y + back.y * 2,
                    nozzle.z + back.z * 2, back.x * 0.4, back.y * 0.4, back.z * 0.4);
        }
    }

    private void tickTrails() {
        if (!isStalled() || getAirspeed() < 0.2) {
            lastTipLeft = lastTipRight = null;
            return;
        }
        lastTipLeft = trail(lastTipLeft, PlaneGeometry.WINGTIP_LEFT);
        lastTipRight = trail(lastTipRight, -PlaneGeometry.WINGTIP_LEFT);
    }

    /** Puffs along the path a wingtip took this tick. Every client draws its own, from the synced flag. */
    private Vec3 trail(Vec3 last, double left) {
        Vec3 tip = worldPoint(left, PlaneGeometry.WINGTIP_UP, PlaneGeometry.WINGTIP_FORWARD);
        Vec3 from = last == null || last.distanceToSqr(tip) > 144 ? tip : last;
        int puffs = Mth.clamp((int) Math.ceil(from.distanceTo(tip) / 0.45), 1, 16);
        for (int i = 1; i <= puffs; i++) {
            Vec3 at = from.lerp(tip, i / (double) puffs);
            level().addParticle(ParticleTypes.CLOUD, true, at.x, at.y, at.z, 0, 0, 0);
        }
        return tip;
    }

    // ---------------------------------------------------------------- seat

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        input = FlightModel.Input.NONE;
        crashReported = false;
        if (level().isClientSide && passenger instanceof Player player && player.isLocalPlayer()) {
            // start out looking down the nose
            seatYaw = attitude()[0];
            player.setYRot(seatYaw);
            player.setYHeadRot(seatYaw);
            player.setXRot(8);
            player.yRotO = seatYaw;
            player.yHeadRotO = seatYaw;
            player.xRotO = 8;
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        input = FlightModel.Input.NONE;
        if (!level().isClientSide && !crashing && passenger instanceof ServerPlayer player && player.isAlive()
                && isAirborne() && StiwtaConfig.SERVER.ejectionSlowFalling.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600));
        }
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (!hasPassenger(passenger)) {
            return;
        }
        // place the eyes in the cockpit, whatever attitude the plane is in
        Vec3 eyes = worldPoint(0, PlaneGeometry.PILOT_EYE_UP, PlaneGeometry.PILOT_FORWARD);
        callback.accept(passenger, eyes.x, eyes.y - passenger.getEyeHeight(), eyes.z);
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(attitude()[0]);
        }

        if (level().isClientSide && passenger instanceof Player player && player.isLocalPlayer()) {
            float heading = attitude()[0];
            float turned = Mth.wrapDegrees(heading - seatYaw);
            seatYaw = heading;
            player.setYRot(player.getYRot() + turned);
            player.setYHeadRot(player.getYHeadRot() + turned);
            if (Math.abs(turned) > 90) {
                // over the top of a loop the heading flips: do not blend the head through it
                player.yRotO += turned;
                player.yHeadRotO += turned;
                player.yBodyRotO = heading;
            }
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (!isAirborne()) {
            for (double side : new double[]{2.6, -2.6}) {
                double[] offset = PlaneGeometry.toWorldOffset(side, 0, PlaneGeometry.PILOT_FORWARD, getYRot(), 0, 0);
                Vec3 spot = position().add(offset[0], 0.1, offset[2]);
                AABB box = passenger.getBoundingBox().move(spot.subtract(passenger.position()));
                if (level().noCollision(passenger, box)) {
                    return spot;
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.RN24.get())) {
            if (!level().isClientSide) {
                if (isAirborne() || getAirspeed() > 0.05) {
                    tell(player, "message.stiwta.park_first");
                } else if (isBombLoaded()) {
                    tell(player, "message.stiwta.already_loaded");
                } else {
                    entityData.set(BOMB_LOADED, true);
                    held.consume(1, player);
                    level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS,
                            0.4f, 1.6f);
                    tell(player, "message.stiwta.loaded");
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive() || isVehicle()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    private static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    // ---------------------------------------------------------------- bomb

    /** Server side: the pilot pressed the release key. */
    public void releaseBomb(ServerPlayer player) {
        if (!isBombLoaded()) {
            tell(player, "message.stiwta.no_bomb");
            return;
        }
        if (!Nuke.mayDrop(player)) {
            tell(player, "message.stiwta.not_allowed");
            return;
        }
        if (!isAirborne()) {
            tell(player, "message.stiwta.drop_in_flight");
            return;
        }
        BombEntity bomb = ModEntities.RN24.get().create(level());
        if (bomb == null) {
            return;
        }
        Vec3 at = worldPoint(0, PlaneGeometry.BOMB_UP, PlaneGeometry.BOMB_FORWARD);
        float[] attitude = attitude();
        bomb.moveTo(at.x, at.y, at.z, attitude[0], attitude[1]);
        bomb.setDeltaMovement(reportedVelocity); // the bomb keeps the plane's velocity
        level().addFreshEntity(bomb);
        entityData.set(BOMB_LOADED, false);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS,
                1.5f, 0.6f);
        tell(player, "message.stiwta.bomb_away");
    }

    // ---------------------------------------------------------------- damage

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide || isRemoved()) {
            return true;
        }
        Entity attacker = source.getEntity();
        if (attacker != null && hasPassenger(attacker)) {
            return false;
        }
        if (attacker instanceof Player player && player.getAbilities().instabuild) {
            discard();
            return true;
        }
        damage += amount;
        markHurt();
        if (damage >= MAX_DAMAGE) {
            // only a player taking the plane apart gets the items back
            if (attacker instanceof Player && level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
                spawnAtLocation(new ItemStack(ModItems.MIG21.get()));
                if (isBombLoaded()) {
                    spawnAtLocation(new ItemStack(ModItems.RN24.get()));
                }
            }
            discard();
        }
        return true;
    }

    /**
     * Server side. A crash destroys the plane and any bomb on it, without a nuclear detonation.
     * The pilot's client is a tick ahead of the server, so it says where the impact was.
     */
    public void crash(Vec3 reported) {
        if (level().isClientSide || isRemoved()) {
            return;
        }
        crashing = true;
        Vec3 at = reported.distanceToSqr(position()) < 48 * 48 ? reported : position(); // also false for NaN
        ejectPassengers();
        discard();
        float power = StiwtaConfig.SERVER.crashPower.get().floatValue();
        if (power > 0) {
            level().explode(null, at.x, at.y + 1, at.z, power, StiwtaConfig.SERVER.crashDamagesBlocks.get()
                    ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false; // landings are judged by the flight model, not by fall distance
    }

    // ---------------------------------------------------------------- entity basics

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE; // no footsteps while taxiing
    }

    @Override
    public float maxUpStep() {
        // taxiing climbs a whole block, but at speed a ledge is something you hit
        return getAirspeed() > FlightModel.CRASH_SPEED ? 0.6f : 1.0f;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.MIG21.get());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(9, 6, 9);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("BombLoaded", isBombLoaded());
        tag.putBoolean("GearDown", isGearDown());
        tag.putBoolean("Airborne", isAirborne());
        tag.putFloat("Throttle", getThrottle());
        tag.putFloat("Speed", (float) getAirspeed());
        tag.putFloat("Roll", attitude()[2]);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(BOMB_LOADED, tag.getBoolean("BombLoaded"));
        entityData.set(GEAR_DOWN, !tag.contains("GearDown") || tag.getBoolean("GearDown"));
        entityData.set(AIRBORNE, tag.getBoolean("Airborne"));
        entityData.set(THROTTLE, tag.getFloat("Throttle"));
        entityData.set(SPEED, tag.getFloat("Speed"));
        entityData.set(ROLL, tag.getFloat("Roll"));
        entityData.set(YAW, getYRot());
        entityData.set(PITCH, getXRot());
        stateLoaded = false;
    }

    // ---------------------------------------------------------------- animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // A part that has never moved stays in its modelled pose instead of replaying its closing animation
        controllers.add(new AnimationController<Mig21Entity>(this, "gear", 0, animation -> {
            if (!isGearDown()) {
                gearHasMoved = true;
                return animation.setAndContinue(GEAR_RETRACT);
            }
            return gearHasMoved ? animation.setAndContinue(GEAR_EXTEND) : PlayState.STOP;
        }));
        controllers.add(new AnimationController<Mig21Entity>(this, "canopy", 0, animation -> {
            if (!isVehicle()) {
                canopyHasOpened = true;
                return animation.setAndContinue(CANOPY_OPEN);
            }
            return canopyHasOpened ? animation.setAndContinue(CANOPY_CLOSE) : PlayState.STOP;
        }));
        controllers.add(new AnimationController<Mig21Entity>(this, "airbrake", 0, animation -> {
            if (isAirbrakeOut()) {
                airbrakeHasOpened = true;
                return animation.setAndContinue(AIRBRAKE_OPEN);
            }
            return airbrakeHasOpened ? animation.setAndContinue(AIRBRAKE_CLOSE) : PlayState.STOP;
        }));
        controllers.add(new AnimationController<Mig21Entity>(this, "afterburner", 0, animation ->
                isAfterburnerOn() ? animation.setAndContinue(AFTERBURNER_LOOP) : PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
