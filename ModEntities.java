package com.stiwta.registry;

import com.stiwta.Stiwta;
import com.stiwta.entity.BombEntity;
import com.stiwta.entity.Mig21Entity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Stiwta.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Mig21Entity>> MIG21 =
            ENTITIES.register("mig21", () -> EntityType.Builder.<Mig21Entity>of(Mig21Entity::new, MobCategory.MISC)
                    .sized(3.0f, 3.0f)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("mig21"));

    public static final DeferredHolder<EntityType<?>, EntityType<BombEntity>> RN24 =
            ENTITIES.register("rn24", () -> EntityType.Builder.<BombEntity>of(BombEntity::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("rn24"));

    private ModEntities() {
    }
}
