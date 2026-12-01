
package com.example.examplemod;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FogAccessoryItems {

    private static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(ExampleMod.MODID);

    // Áo choàng Hắc Dạ
    public static final DeferredItem<Item> BLACK_NIGHT_CLOAK =
            ITEMS.registerItem(
                    "black_night_cloak",
                    properties -> new Item(properties.stacksTo(1))
            );

    // Nhẫn Phong Cấm
    public static final DeferredItem<Item> FORBIDDEN_RING =
            ITEMS.registerItem(
                    "forbidden_ring",
                    properties -> new Item(properties.stacksTo(1))
            );

    private FogAccessoryItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
