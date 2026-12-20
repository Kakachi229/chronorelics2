package com.chronorelics;

import com.chronorelics.registry.ModCreativeTabs;
import com.chronorelics.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ChronoRelics.MODID)
public class ChronoRelics {
    public static final String MODID = "chronorelics";

    public ChronoRelics() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        // Forge-bus listeners (TimeFreeze) register themselves via @Mod.EventBusSubscriber.
    }
}
