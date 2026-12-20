package com.chronorelics.registry;

import com.chronorelics.ChronoRelics;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChronoRelics.MODID);

    public static final RegistryObject<CreativeModeTab> CHRONO_TAB = TABS.register("chrono_relics",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ChronoRelics.MODID))
                    .icon(() -> new ItemStack(ModItems.CHRONO_CORE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.CHRONO_CORE.get());
                        output.accept(ModItems.POCKET_SUNDIAL.get());
                        output.accept(ModItems.REWIND_WATCH.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
