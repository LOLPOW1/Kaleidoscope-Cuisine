package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.MixedInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Один слой смешанной жидкости в тазу: три ингредиента, настоянные в воде над огнём, сливаются в единую жидкость.
 * Цвет смешивается по трём продуктам (клиент берёт цвет каждого из текстуры, поэтому здесь только список источников; цвет
 * заранее известен, лишь если у всех трёх есть raw_color в ingredient_modifiers), два эффекта выбираются случайно из общего
 * набора трёх ингредиентов (зерно выбора зависит от состава и места таза, значит, выбор для одной партии детерминирован)
 * и сохраняются на {@link MixedInfo#STORED_TICKS}; при питье напрямую из бутылки они ограничены 10 секундами.
 */
public record MixedLiquid(List<ResourceLocation> sources, int color, List<MobEffectInstance> effects, int nutrition, float saturation) {
    public static final int INGREDIENTS = 3;
    public static final int PICKED_EFFECTS = 2;

    /** Готовит слой из трёх ингредиентов. seed: например, hash состава и позиции таза. */
    public static MixedLiquid brew(List<ItemStack> ingredients, long seed) {
        List<ResourceLocation> sources = new ArrayList<>();
        List<MobEffectInstance> pool = new ArrayList<>();
        int nutrition = 0;
        float saturation = 0.0F;
        int r = 0, g = 0, b = 0;
        boolean known = true;
        for (ItemStack stack : ingredients) {
            ResourceLocation id = JuiceHelper.sourceId(stack);
            sources.add(id);
            JuiceHelper.Resolved resolved = JuiceHelper.resolve(id, JuiceHelper.dataFor(id));
            nutrition += resolved.nutrition();
            saturation += resolved.saturation();
            for (MobEffectInstance effect : resolved.effects()) {
                if (pool.stream().noneMatch(e -> e.getEffect().equals(effect.getEffect()))) {
                    pool.add(effect);
                }
            }
            var raw = BuiltInRegistries.ITEM.containsKey(id)
                    ? IngredientModifiers.server(BuiltInRegistries.ITEM.get(id)).rawColor() : java.util.OptionalInt.empty();
            if (raw.isPresent()) {
                r += raw.getAsInt() >> 16 & 0xFF;
                g += raw.getAsInt() >> 8 & 0xFF;
                b += raw.getAsInt() & 0xFF;
            } else {
                known = false;
            }
        }
        Collections.shuffle(pool, new Random(seed)); // детерминированный выбор двух эффектов для партии
        List<MobEffectInstance> picked = new ArrayList<>();
        for (MobEffectInstance effect : pool.subList(0, Math.min(PICKED_EFFECTS, pool.size()))) {
            picked.add(new MobEffectInstance(effect.getEffect(), MixedInfo.STORED_TICKS, effect.getAmplifier(), effect.isAmbient(),
                    effect.isVisible(), effect.showIcon()));
        }
        int n = ingredients.size();
        int color = known && n > 0 ? 0xFF000000 | (r / n) << 16 | (g / n) << 8 | b / n : 0;
        return new MixedLiquid(List.copyOf(sources), color, List.copyOf(picked), Math.max(1, Math.min(6, nutrition / 2)),
                Math.min(4.0F, saturation * 0.5F));
    }

    /** Слой из данных жидкости в воке (при забирании бутылкой): источники и эффекты те же, питательность восстанавливается. */
    public static MixedLiquid fromData(com.example.kaleidoscopecuisine.data.LiquidData data, int color) {
        return new MixedLiquid(data.sources(), color == 0 ? 0 : color, data.effects(), Math.max(1, data.nutrition() * 2), data.saturation() * 2);
    }

    /** Зерно выбора эффектов: состав и позиция таза. */
    public static long seedOf(List<ItemStack> ingredients, long pos) {
        long seed = pos;
        for (ItemStack stack : ingredients) {
            seed = seed * 31 + JuiceHelper.sourceId(stack).hashCode();
        }
        return seed;
    }

    /** Бутылка этого слоя. Напрямую пьётся с эффектами до 10 секунд, а в вок отдаёт их на полные 15 (раскрывается в «Шедевре»). */
    public ItemStack toBottle() {
        ItemStack bottle = new ItemStack(ModItems.MIXED_LIQUID.get());
        bottle.set(ModComponents.MIXED_INFO.get(), new MixedInfo(this.sources, this.color, this.effects, this.nutrition, this.saturation));
        List<FoodProperties.PossibleEffect> drink = FoodEffects.capTicks(this.effects, MixedInfo.DRINK_TICKS).stream()
                .map(e -> new FoodProperties.PossibleEffect(() -> new MobEffectInstance(e), 1.0F)).toList();
        bottle.set(DataComponents.FOOD, new FoodProperties(this.nutrition, this.saturation, true, 1.6F,
                Optional.of(new ItemStack(Items.GLASS_BOTTLE)), drink));
        return bottle;
    }

    // ------------------------------------------------------------ NBT (только простые теги)

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        this.sources.forEach(source -> list.add(StringTag.valueOf(source.toString())));
        tag.put("Sources", list);
        tag.putInt("Color", this.color);
        tag.put("Effects", LiquidEntry.saveEffects(this.effects));
        tag.putInt("Nutrition", this.nutrition);
        tag.putFloat("Saturation", this.saturation);
        return tag;
    }

    /** Чтение слоя; источники из удалённых модов пропускаются, пустой слой (без источников) отбрасывается. */
    public static MixedLiquid load(CompoundTag tag) {
        List<ResourceLocation> sources = new ArrayList<>();
        for (Tag raw : tag.getList("Sources", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(raw.getAsString());
            if (SafeNbt.itemExists(id)) {
                sources.add(id);
            }
        }
        if (sources.isEmpty()) {
            return null;
        }
        return new MixedLiquid(List.copyOf(sources), tag.getInt("Color"), LiquidEntry.loadEffects(tag.getList("Effects", Tag.TAG_COMPOUND)),
                Math.max(1, tag.getInt("Nutrition")), tag.getFloat("Saturation"));
    }
}
