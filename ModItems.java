package com.chronorelics.registry;

import com.chronorelics.ChronoRelics;
import com.chronorelics.item.PocketSundialItem;
import com.chronorelics.item.RewindWatchItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ChronoRelics.MODID);

    public static final RegistryObject<Item> CHRONO_CORE = ITEMS.register("chrono_core",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> POCKET_SUNDIAL = ITEMS.register("pocket_sundial",
            () -> new PocketSundialItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> REWIND_WATCH = ITEMS.register("rewind_watch",
            () -> new RewindWatchItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    private ModItems() {}
}
