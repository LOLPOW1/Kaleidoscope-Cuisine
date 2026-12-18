package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.data.AgedFood;
import com.example.kaleidoscopecuisine.data.BreezeInfo;
import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.JuiceInfo;
import com.example.kaleidoscopecuisine.data.SauceData;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.data.MixedInfo;
import com.example.kaleidoscopecuisine.data.Technique;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.UUID;

public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, KaleidoscopeCuisine.MODID);

    /** Состояние нарезки ингредиента. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CutForm>> CUT_FORM =
            COMPONENTS.register("cut_type", () -> DataComponentType.<CutForm>builder()
                    .persistent(CutForm.CODEC)
                    .networkSynchronized(CutForm.STREAM_CODEC)
                    .build());

    /** Одноразовая метка «этот предмет ждёт названия». Снимается после ввода. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> NAMING_TOKEN =
            COMPONENTS.register("naming_token", () -> DataComponentType.<UUID>builder()
                    .persistent(UUIDUtil.CODEC)
                    .networkSynchronized(UUIDUtil.STREAM_CODEC)
                    .build());

    /** Запечатанная банка стерилизована (true) или нет (false: еда сырая и опасна). Нет компонента = банка старой версии, безопасна. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> STERILIZED =
            COMPONENTS.register("sterilized", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    /** Что осталось в бутылке соуса. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SauceData>> SAUCE_DATA =
            COMPONENTS.register("sauce_data", () -> DataComponentType.<SauceData>builder()
                    .persistent(SauceData.CODEC)
                    .networkSynchronized(SauceData.STREAM_CODEC)
                    .build());

    /** Одиночное значение старых сохранений читается как список из одного элемента. */
    private static final Codec<List<ResourceLocation>> ID_LIST_CODEC = Codec.withAlternative(
            ResourceLocation.CODEC.listOf(), ResourceLocation.CODEC.xmap(List::of, list -> list.get(0)));

    /** Блюдо приправлено соусами (id предметов-соусов, не больше двух): показываются в подсказке. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<ResourceLocation>>> SAUCED =
            COMPONENTS.register("sauced", () -> DataComponentType.<List<ResourceLocation>>builder()
                    .persistent(ID_LIST_CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .build());

    /** Бренд на предмете: владелец бренда; название и эмблему клиент берёт из синхронизированного реестра брендов. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> BRAND =
            COMPONENTS.register("brand", () -> DataComponentType.<UUID>builder()
                    .persistent(UUIDUtil.CODEC)
                    .networkSynchronized(UUIDUtil.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<JuiceInfo>> JUICE_INFO =
            COMPONENTS.register("juice_info", () -> DataComponentType.<JuiceInfo>builder()
                    .persistent(JuiceInfo.CODEC)
                    .networkSynchronized(JuiceInfo.STREAM_CODEC)
                    .build());

    /** Мастерство приготовления блюда (см. Technique). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Technique>> TECHNIQUE =
            COMPONENTS.register("technique", () -> DataComponentType.<Technique>builder()
                    .persistent(Technique.CODEC)
                    .networkSynchronized(Technique.STREAM_CODEC)
                    .build());

    /** Смешанная жидкость из таза: источники, цвет, два эффекта и питательность. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MixedInfo>> MIXED_INFO =
            COMPONENTS.register("mixed_info", () -> DataComponentType.<MixedInfo>builder()
                    .persistent(MixedInfo.CODEC)
                    .networkSynchronized(MixedInfo.STREAM_CODEC)
                    .build());

    /** Скрытый состав шуточных ингредиентов блюда (id -> сколько штук): в подсказке не показывается, см. StuffyFuns. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.Map<ResourceLocation, Integer>>> STUFFY =
            COMPONENTS.register("stuffy", () -> DataComponentType.<java.util.Map<ResourceLocation, Integer>>builder()
                    .persistent(Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT))
                    .networkSynchronized(ByteBufCodecs.map(java.util.HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT))
                    .build());

    /** Состав и степень готовности блюда без рецепта Kaleidoscope. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DishInfo>> DISH_INFO =
            COMPONENTS.register("dish_info", () -> DataComponentType.<DishInfo>builder()
                    .persistent(DishInfo.CODEC)
                    .networkSynchronized(DishInfo.STREAM_CODEC)
                    .build());

    /** Добавка вкуса от жидкостей, залитых в вок. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LiquidFlavor>> LIQUID_FLAVOR =
            COMPONENTS.register("liquid_flavor", () -> DataComponentType.<LiquidFlavor>builder()
                    .persistent(LiquidFlavor.CODEC)
                    .networkSynchronized(LiquidFlavor.STREAM_CODEC)
                    .build());

    /** Из какого продукта получена нарезка (форма и цвет берутся от него). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> CUT_SOURCE =
            COMPONENTS.register("cut_source", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC)
                    .build());

    /** Степень готовности нарезки в воке (ступенями, только для окраски: сырое -> готовое -> чёрное). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DONENESS =
            COMPONENTS.register("doneness", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** Игровое время (getGameTime), когда запечатанная банка созреет; считается без тиков и работает где угодно. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> MATURE_AT =
            COMPONENTS.register("mature_at", () -> DataComponentType.<Long>builder()
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG)
                    .build());

    /** Что даёт созревшая банка: усиленные эффекты и добавка к питательности. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AgedFood>> AGED_FOOD =
            COMPONENTS.register("aged_food", () -> DataComponentType.<AgedFood>builder()
                    .persistent(AgedFood.CODEC)
                    .networkSynchronized(AgedFood.STREAM_CODEC)
                    .build());

    /** Блюдо приправлено специями (id предметов-специй, не больше двух разных): показываются в подсказке. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<ResourceLocation>>> SPICED =
            COMPONENTS.register("spiced", () -> DataComponentType.<List<ResourceLocation>>builder()
                    .persistent(ID_LIST_CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .build());

    /** Состав продукта разливного автомата «Бриз» (вид, источники вкуса, цвет): смузи, газировка, коктейль, мороженое. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BreezeInfo>> BREEZE_INFO =
            COMPONENTS.register("breeze_info", () -> DataComponentType.<BreezeInfo>builder()
                    .persistent(BreezeInfo.CODEC)
                    .networkSynchronized(BreezeInfo.STREAM_CODEC)
                    .build());

    /** Варенье на вафле: состав банки (цвет слоя варенья красится ItemColor, как содержимое банки). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DishInfo>> JAM_LAYER =
            COMPONENTS.register("jam_layer", () -> DataComponentType.<DishInfo>builder()
                    .persistent(DishInfo.CODEC)
                    .networkSynchronized(DishInfo.STREAM_CODEC)
                    .build());

    private ModComponents() {}
}
