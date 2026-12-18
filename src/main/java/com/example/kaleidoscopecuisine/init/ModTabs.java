package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Отдельная вкладка креатива мода. */
public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KaleidoscopeCuisine.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.kaleidoscope_cuisine"))
                    .icon(() -> new ItemStack(ModItems.JUICER.get()))
                    .displayItems((params, out) -> {
                        out.accept(ModItems.JUICER.get());
                        out.accept(ModItems.COMMISSIONER_TABLE.get());
                        out.accept(ModItems.GLASS_JAR.get());
                        out.accept(ModItems.PORT_GRILL.get());
                        out.accept(ModItems.JUICE_BASIN.get());
                        out.accept(ModItems.LIQUID_BATTER.get());
                        out.accept(ModItems.WAFFLE.get());
                        out.accept(ModItems.CHOPPED_HERBS.get());
                        out.accept(ModItems.DRIED_BERRIES.get());
                        out.accept(ModItems.CINNAMON_STICK.get());
                        // продукты «Бриза» без данных (газировка, коктейль и т. д.) здесь не показываются: это заглушки для JEI,
                        // настоящие напитки и десерты создаются в Бризе из соков
                        out.accept(ModItems.WAFFLE_CONE.get());
                        out.accept(ModItems.SPICEMILL.get());
                        ModItems.SPICES.values().forEach(spice -> out.accept(spice.get()));
                    })
                    .build());

    private ModTabs() {}
}
