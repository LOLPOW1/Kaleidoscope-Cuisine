package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.block.JuicerMenu;
import com.example.kaleidoscopecuisine.branding.BrandMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, KaleidoscopeCuisine.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<BrandMenu>> BRAND =
            MENUS.register("brand", () -> new MenuType<>(BrandMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<JuicerMenu>> JUICER =
            MENUS.register("juicer", () -> new MenuType<>(JuicerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {}
}
