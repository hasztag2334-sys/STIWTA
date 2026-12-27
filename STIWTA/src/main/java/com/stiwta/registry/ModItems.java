package com.stiwta.registry;

import com.stiwta.Stiwta;
import com.stiwta.item.Mig21Item;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Stiwta.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Stiwta.MODID);

    public static final DeferredItem<Mig21Item> MIG21 =
            ITEMS.register("mig21", () -> new Mig21Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RN24 =
            ITEMS.register("rn24", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.stiwta"))
                    .icon(() -> new ItemStack(MIG21.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(MIG21.get());
                        output.accept(RN24.get());
                    })
                    .build());

    private ModItems() {
    }
}
