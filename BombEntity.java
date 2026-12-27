package com.stiwta.entity;

import com.stiwta.StiwtaConfig;
import com.stiwta.nuke.Nuke;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A falling RN-24. The server flies it, and runs Kiloton's /nuke where it hits. */
public class BombEntity extends InterpolatedEntity implements GeoEntity {
    private static final double GRAVITY = 0.04;
    private static final double MAX_SPEED = 10;
    private static final int MAX_AGE = 2400;
    /** Keeps the chunks around the bomb ticking, so it cannot freeze in mid-air. */
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("stiwta_bomb", Comparator.comparingLong(ChunkPos::toLong), 200);

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private UUID owner;
    private int age;
    private boolean detonated;

    public BombEntity(EntityType<? extends BombEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int maxLerpSteps() {
        return 1;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    @Override
    public void tick() {
        super.tick();
        tickInterpolation();
        if (!(level() instanceof ServerLevel level) || detonated) {
            return;
        }

        double keep = 1 - StiwtaConfig.SERVER.bombDrag.get();
        Vec3 velocity = getDeltaMovement().scale(keep).add(0, -GRAVITY, 0);
        if (velocity.length() > MAX_SPEED) {
            velocity = velocity.normalize().scale(MAX_SPEED);
        }
        Vec3 from = position();
        Vec3 to = from.add(velocity);
        keepLoaded(level, from);
        keepLoaded(level, to.add(velocity.scale(10)));

        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, this));
        if (hit.getType() != HitResult.Type.MISS) {
            detonate(level, hit.getLocation());
            return;
        }

        setDeltaMovement(velocity);
        setPos(to.x, to.y, to.z);
        // point the nose along the flight path
        setYRot((float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z)));
        setXRot((float) -Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance())));

        if (getY() < level.getMinBuildHeight() - 32 || ++age > MAX_AGE) {
            discard();
        }
    }

    private static void keepLoaded(ServerLevel level, Vec3 at) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
        level.getChunkSource().addRegionTicket(TICKET, chunk, 3, chunk);
    }

    private void detonate(ServerLevel level, Vec3 impact) {
        detonated = true; // exactly once
        discard();
        ServerPlayer pilot = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        Nuke.detonate(level, impact, pilot);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putInt("Age", age);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        age = tag.getInt("Age");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
