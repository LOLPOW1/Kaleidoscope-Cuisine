package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.cook.DishCategory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Блюда нашего мода, которые можно поставить в мир как 3D-блок. Их внешний вид целиком принадлежит Kaleidoscope Cookery:
 * блок ссылается на его модели block/food/&lt;блюдо&gt;/... по пространству имён (blockstates/placed_dish.json), ничего не копируя.
 * Тип выбирается по текстуре блюда (DishCategory.ENTRIES): только у этих текстур у Kaleidoscope есть 3D-блок.
 * Число укусов и двухблочность повторяют FoodBiteRegistry оригинала (число моделей блюда = укусы + 1).
 */
public enum PlacedDishType implements StringRepresentable {
    OIL_SPLASHED_FISH("oil_splashed_fish", 5, true, ShapeKind.PLATE),
    BRAISED_PORK_RIBS("braised_pork_ribs", 4, true, ShapeKind.PLATE),
    DONGPO_PORK("dongpo_pork", 3, false, ShapeKind.PLATE),
    SPICY_CHICKEN("spicy_chicken", 4, false, ShapeKind.PLATE),
    NUMBING_SPICY_CHICKEN("numbing_spicy_chicken", 3, false, ShapeKind.BOWL),
    GOLDEN_SALAD("golden_salad", 6, false, ShapeKind.PLATE),
    CANDIED_POTATO("candied_potato", 3, false, ShapeKind.PLATE),
    BROWN_MUSHROOM_POT_SOUP("brown_mushroom_pot_soup", 2, false, ShapeKind.POT),
    RED_MUSHROOM_POT_SOUP("red_mushroom_pot_soup", 2, false, ShapeKind.POT),
    DOUGH_DROP_SOUP("dough_drop_soup", 3, false, ShapeKind.BOWL),
    FOUR_JOY_MEATBALL_SOUP("four_joy_meatball_soup", 4, false, ShapeKind.BOWL),
    SPICY_BLOOD_STEW("spicy_blood_stew", 3, false, ShapeKind.BOWL);

    /** Форма коллизии, как у блоков Kaleidoscope: тарелка, миска, горшок с супом. */
    private enum ShapeKind {
        PLATE(Block.box(1, 0, 1, 15, 2, 15)),
        BOWL(Block.box(2, 0, 2, 14, 6, 14)),
        POT(Shapes.or(Block.box(1, 0, 1, 15, 1, 15), Block.box(4, 1, 4, 12, 7, 12)));

        private final VoxelShape shape;

        ShapeKind(VoxelShape shape) {
            this.shape = shape;
        }
    }

    /** Наибольшее число укусов среди всех блюд: размер диапазона свойства bites. */
    public static final int MAX_BITES = Arrays.stream(values()).mapToInt(PlacedDishType::maxBites).max().orElse(0);

    private static final Map<String, PlacedDishType> BY_TEXTURE =
            Arrays.stream(values()).collect(Collectors.toMap(type -> type.texture, Function.identity()));

    private final String texture;
    private final int maxBites;
    private final boolean twoBlock;
    private final ShapeKind shapeKind;

    PlacedDishType(String texture, int maxBites, boolean twoBlock, ShapeKind shapeKind) {
        this.texture = texture;
        this.maxBites = maxBites;
        this.twoBlock = twoBlock;
        this.shapeKind = shapeKind;
    }

    /** Сколько укусов в блюде; после последнего остаётся пустая посуда, которую забирают отдельным кликом. */
    public int maxBites() {
        return this.maxBites;
    }

    /** true = блюдо занимает два блока рядом (левая и правая половины). */
    public boolean twoBlock() {
        return this.twoBlock;
    }

    public VoxelShape shape() {
        return this.shapeKind.shape;
    }

    @Override
    public String getSerializedName() {
        return this.texture;
    }

    /** Тип 3D-блока для нашего блюда по его текстуре (custom_model_data) или null, если у текстуры нет 3D-блока. */
    @Nullable
    public static PlacedDishType of(ItemStack dish) {
        CustomModelData data = dish.get(DataComponents.CUSTOM_MODEL_DATA);
        if (data == null || data.value() < 1 || data.value() > DishCategory.ENTRIES.size()) {
            return null;
        }
        return BY_TEXTURE.get(DishCategory.ENTRIES.get(data.value() - 1).texture());
    }
}
