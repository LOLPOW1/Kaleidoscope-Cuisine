package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.data.SauceData;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Создание бутылок соусов (по 4 порции). Сила шефских соусов задаётся здесь, один раз. */
public final class SauceFactory {
    private static final int DEMI_COLOR = 0x5A2D14;
    private static final int BEURRE_COLOR = 0xF2DE8A;

    /** Овощной соус из вока (сок + мука): цвет, питательность и эффекты берутся у овощей, названия овощей запоминаются. */
    public static ItemStack vegetableSauce(int color, int nutrition, float saturation, List<MobEffectInstance> effects,
                                           List<ResourceLocation> sources) {
        return bottle(ModItems.VEGETABLE_SAUCE.get(), new SauceData(SauceData.USES_PER_BOTTLE, color & 0xFFFFFF,
                Math.max(1, nutrition), saturation, effects, List.copyOf(sources)));
    }

    /**
     * Демиглас: чем дольше варился (potency от 1.0 за 7 минут до 2.0 за 28), тем дольше и сильнее Сопротивление и Сила и тем
     * больше Насыщение.
     */
    public static ItemStack demiGlace(float potency) {
        List<MobEffectInstance> effects = List.of(
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Math.round(20 * 60 * potency), potency >= 1.6F ? 1 : 0),
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, Math.round(20 * 45 * potency), potency >= 1.8F ? 1 : 0),
                new MobEffectInstance(MobEffects.SATURATION, Math.round(20 * potency), 0));
        return bottle(ModItems.DEMI_GLACE.get(), new SauceData(SauceData.USES_PER_BOTTLE, DEMI_COLOR, 3, 4.0F * potency, effects));
    }

    /** Бёр-монте: сильная Регенерация и Скорость, плюс заметная добавка питательности блюду. */
    public static ItemStack beurreMonte() {
        List<MobEffectInstance> effects = List.of(
                new MobEffectInstance(MobEffects.REGENERATION, 20 * 30, 1),
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60, 0));
        return bottle(ModItems.BEURRE_MONTE.get(), new SauceData(SauceData.USES_PER_BOTTLE, BEURRE_COLOR, 4, 3.0F, effects));
    }

    private static ItemStack bottle(Item item, SauceData data) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.SAUCE_DATA.get(), data);
        return stack;
    }

    private SauceFactory() {}
}
