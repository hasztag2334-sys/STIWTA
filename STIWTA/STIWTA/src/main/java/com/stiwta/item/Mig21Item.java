package com.stiwta.item;

import com.stiwta.entity.Mig21Entity;
import com.stiwta.registry.ModEntities;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Places a MiG-21 on the ground, nose pointing the way the player is looking. */
public class Mig21Item extends Item {
    public Mig21Item(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        Mig21Entity plane = ModEntities.MIG21.get().create(level);
        if (plane == null) {
            return InteractionResult.FAIL;
        }
        Vec3 at = context.getClickLocation();
        plane.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
        plane.face(player.getYRot());
        if (!level.noCollision(plane, plane.getBoundingBox())) {
            player.displayClientMessage(Component.translatable("message.stiwta.no_room"), true);
            return InteractionResult.FAIL;
        }
        level.addFreshEntity(plane);
        context.getItemInHand().consume(1, player);
        return InteractionResult.CONSUME;
    }
}
