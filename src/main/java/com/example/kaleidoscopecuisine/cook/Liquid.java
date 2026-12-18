package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.BreezeInfo;
import com.example.kaleidoscopecuisine.data.JuiceData;
import com.example.kaleidoscopecuisine.data.JuiceInfo;
import com.example.kaleidoscopecuisine.data.LiquidData;
import com.example.kaleidoscopecuisine.data.MixedInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModDataMaps;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import net.minecraft.world.food.FoodProperties;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Жидкость, которую можно налить в вок: вид + ключ + свойства. */
public record Liquid(LiquidKind kind, ResourceLocation key, LiquidData data, boolean storesData) {
    public Liquid(LiquidKind kind, ResourceLocation key, LiquidData data) {
        this(kind, key, data, false);
    }

    public static final ResourceLocation WATER_KEY = ResourceLocation.withDefaultNamespace("water");
    /** Ведро воды (минеральное, из тегов c:buckets/water и c:bucket_waters): та же вода, но 3 слоя. */
    private static final LiquidData WATER_BUCKET = new LiquidData(LiquidData.WATER.color(), 3, LiquidData.WATER.heat(), 0, 0.0F, List.of());

    /** Масло как жидкость (когда в воке уже есть вода): золотистое, без питательности. */
    private static final LiquidData OIL = new LiquidData(0xD9A441, 1, 1.0F, 0, 0.0F, List.of());

    /**
     * Свойства напитка из любого мода без записи в data map: цвет 0 (клиент возьмёт доминирующий цвет текстуры),
     * половина питательности и насыщения, эффекты из FOOD (как приготовленные, без сырых рисков).
     */
    private static LiquidData dynamicDrink(ItemStack drink) {
        FoodProperties food = drink.get(DataComponents.FOOD);
        int nutrition = food == null ? 0 : food.nutrition() / 2;
        float saturation = food == null ? 0.0F : food.saturation() / 2;
        return new LiquidData(0, 1, 1.0F, nutrition, saturation, FoodEffects.fromFood(food, 1.0F, true));
    }

    /**
     * Напиток «Бриза» в воке: питательность и насыщение вполовину, эффекты передаются блюду на 50% (длительность и уровень
     * уменьшены вдвое). Эффекты зависят от состава напитка, поэтому свойства сохраняются в слое (LiquidEntry.custom), а не
     * восстанавливаются по ключу. Цвет слоя берётся у первого продукта-источника (клиент определит его сам).
     */
    private static Liquid breezeDrink(ItemStack drink, BreezeInfo info, ResourceLocation itemId) {
        FoodProperties food = drink.get(DataComponents.FOOD);
        int nutrition = food == null ? 0 : food.nutrition() / 2;
        float saturation = food == null ? 0.0F : food.saturation() / 2;
        List<MobEffectInstance> effects = FoodEffects.halve(FoodEffects.fromFood(food, 1.0F, true));
        ResourceLocation key = info.sources().isEmpty() ? itemId : info.sources().get(0);
        LiquidData data = new LiquidData(info.color() & 0xFFFFFF, 1, 1.0F, nutrition, saturation, effects);
        return new Liquid(LiquidKind.ITEM, key, data, true);
    }

    /** Свойства слоя: сохранённые при наливе (напитки «Бриза») либо восстановленные по ключу. */
    @Nullable
    public static Liquid fromEntry(LiquidEntry entry) {
        return entry.custom() != null ? new Liquid(entry.kind(), entry.key(), entry.custom(), true) : fromKey(entry.kind(), entry.key());
    }

    /** Что нальётся из этого предмета, либо null. */
    @Nullable
    public static Liquid fromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(ModTags.WATER_BUCKETS)) {
            return new Liquid(LiquidKind.WATER, WATER_KEY, WATER_BUCKET);
        }
        MixedInfo mixed = stack.get(ModComponents.MIXED_INFO.get());
        if (mixed != null && stack.is(ModItems.MIXED_LIQUID.get())) {
            // смешанная жидкость из таза: эффекты полной длительности (потолок 10 с, у «Шедевра» 15 с применяется при выдаче блюда)
            LiquidData data = new LiquidData(mixed.color() == 0 ? 0 : mixed.color() & 0xFFFFFF, 1, 1.0F, mixed.nutrition() / 2,
                    mixed.saturation() / 2, mixed.effects(), mixed.sources());
            return new Liquid(LiquidKind.ITEM, BuiltInRegistries.ITEM.getKey(stack.getItem()), data, true);
        }
        JuiceInfo juice = stack.get(ModComponents.JUICE_INFO.get());
        if (juice != null && stack.is(ModItems.FAT_BOTTLE.get())) {
            return fromKey(LiquidKind.FAT, juice.source());
        }
        if (juice != null) {
            return fromKey(LiquidKind.JUICE, juice.source());
        }
        if (stack.is(Items.POTION)) {
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            return contents != null && contents.is(Potions.WATER) ? fromKey(LiquidKind.WATER, WATER_KEY) : null;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (stack.is(TagMod.OIL)) {
            return new Liquid(LiquidKind.ITEM, id, OIL);
        }
        LiquidData data = stack.getItemHolder().getData(ModDataMaps.LIQUID);
        if (data != null) {
            return new Liquid(LiquidKind.ITEM, id, data);
        }
        BreezeInfo breeze = stack.get(ModComponents.BREEZE_INFO.get());
        if (breeze != null && DrinkDetector.isDrink(stack)) {
            return breezeDrink(stack, breeze, id);
        }
        return DrinkDetector.isDrink(stack) ? new Liquid(LiquidKind.ITEM, id, dynamicDrink(stack)) : null;
    }

    @Nullable
    public static Liquid fromKey(LiquidKind kind, ResourceLocation key) {
        switch (kind) {
            case WATER:
                return new Liquid(LiquidKind.WATER, WATER_KEY, LiquidData.WATER);
            case FAT: {
                // жир вытоплен из мяса: цвет золотисто-кремовый, эффекты и питательность — из того же конвейера FoodEffects
                JuiceHelper.Resolved resolved = JuiceHelper.resolveFat(key, JuiceHelper.dataFor(key));
                LiquidData data = new LiquidData(resolved.color(), 1, 1.0F, resolved.nutrition(), resolved.saturation(), resolved.effects());
                return new Liquid(LiquidKind.FAT, key, data);
            }
            case JUICE: {
                JuiceData juice = JuiceHelper.dataFor(key);
                // сок в воке — добавка к вкусу, а не основная еда; цвет 0 = клиент определит его сам
                JuiceHelper.Resolved resolved = JuiceHelper.resolve(key, juice);
                LiquidData data = new LiquidData(resolved.color(), 1, 0.85F,
                        resolved.nutrition() / 2, resolved.saturation() / 2, resolved.effects());
                return new Liquid(LiquidKind.JUICE, key, data);
            }
            default: {
                if (!BuiltInRegistries.ITEM.containsKey(key)) {
                    return null; // предмета нет (мод удалён): слой без сохранённых свойств игнорируется
                }
                ItemStack stack = BuiltInRegistries.ITEM.get(key).getDefaultInstance();
                if (stack.is(TagMod.OIL)) {
                    return new Liquid(LiquidKind.ITEM, key, OIL);
                }
                LiquidData data = BuiltInRegistries.ITEM.getHolder(key)
                        .map(h -> h.getData(ModDataMaps.LIQUID)).orElse(null);
                if (data == null && DrinkDetector.isDrink(stack)) {
                    data = dynamicDrink(stack);
                }
                return data == null ? null : new Liquid(LiquidKind.ITEM, key, data);
            }
        }
    }
}
