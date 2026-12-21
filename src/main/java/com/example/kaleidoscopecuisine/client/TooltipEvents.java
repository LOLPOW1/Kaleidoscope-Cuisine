package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Показывает вид нарезки и мастерство приготовления в подсказке предмета. */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID, value = Dist.CLIENT)
public final class TooltipEvents {
    /** Ключи строки качества Kaleidoscope Cookery (QualityUtils.getTooltip). */
    private static final String KALEIDOSCOPE_QUALITY_KEY = "tooltip.kaleidoscope_cookery.cuisine_quality.";

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();

        CutForm cut = stack.get(ModComponents.CUT_FORM.get());
        if (cut != null) {
            event.getToolTip().add(Component.translatable("tooltip.kaleidoscope_cuisine.cut",
                    Component.translatable("cut_type.kaleidoscope_cuisine." + cut.getSerializedName()))
                    .withStyle(ChatFormatting.GRAY));
        }

        // Единственная строка мастерства: только название ступени своим цветом, без префикса. Дублирующую строку качества
        // Kaleidoscope Cookery (Superb, Excellent...) у наших блюд убираем.
        Technique technique = stack.get(ModComponents.TECHNIQUE.get());
        if (technique != null) {
            event.getToolTip().removeIf(line -> line.getContents() instanceof TranslatableContents contents
                    && contents.getKey().startsWith(KALEIDOSCOPE_QUALITY_KEY));
            event.getToolTip().add(Component.translatable("technique.kaleidoscope_cuisine." + technique.getSerializedName())
                    .withStyle(technique.color()));
            if (technique == Technique.MASTERPIECE) {
                // намёк на скупку: комиссар берёт шедевры в сделках начального уровня (без каких-либо числовых подробностей)
                event.getToolTip().add(Component.translatable("tooltip.kaleidoscope_cuisine.commissioner_buys")
                        .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            }
        }
    }

    private TooltipEvents() {}
}
