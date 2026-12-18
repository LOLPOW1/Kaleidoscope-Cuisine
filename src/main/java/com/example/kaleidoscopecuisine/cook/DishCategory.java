package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.IngredientCategory;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Выбор текстуры готового блюда по преобладающей категории ингредиентов (рыба, мясо, овощи, грибы, рис, смесь) и способу
 * приготовления (суп или «сухое» блюдо).
 * Текстуры берутся напрямую у Kaleidoscope Cookery (assets/kaleidoscope_cookery/textures/item/*.png): в jar они не копируются,
 * модели assets/kaleidoscope_cuisine/models/item/dish_<N>.json ссылаются на них как на "kaleidoscope_cookery:item/...".
 * custom_model_data блюда = номер записи в ENTRIES (с 1); номера существующих записей не меняются, новые только дописываются.
 */
public final class DishCategory {
    /** FUNGI — только блюда, где грибов большинство: грибные супы не достаются овощным и смешанным блюдам. */
    public enum Group { FISH, MEAT, VEGES, FUNGI, RICE, MIXED }

    /** BOILED — жидкие блюда (супы, рагу, варёный рис); DRY — жареные, запечённые и прочие «сухие». */
    public enum Style { BOILED, DRY }

    public record Entry(Group group, Style style, String texture) {}

    /** Порядок важен: номер записи + 1 = custom_model_data и имя модели dish_N. */
    public static final List<Entry> ENTRIES = List.of(
            new Entry(Group.FISH, Style.DRY, "oil_splashed_fish"),
            new Entry(Group.FISH, Style.BOILED, "pufferfish_soup"),
            new Entry(Group.FISH, Style.BOILED, "seafood_miso_soup"),
            new Entry(Group.MEAT, Style.BOILED, "braised_beef"),
            new Entry(Group.MEAT, Style.DRY, "braised_pork_ribs"),
            new Entry(Group.MEAT, Style.DRY, "dongpo_pork"),
            new Entry(Group.MEAT, Style.DRY, "spicy_chicken"),
            new Entry(Group.MEAT, Style.BOILED, "numbing_spicy_chicken"),
            new Entry(Group.MEAT, Style.DRY, "stir_fried_pork_with_peppers"),
            new Entry(Group.VEGES, Style.DRY, "golden_salad"),
            new Entry(Group.VEGES, Style.DRY, "candied_potato"),
            new Entry(Group.FUNGI, Style.BOILED, "brown_mushroom_pot_soup"),
            new Entry(Group.FUNGI, Style.BOILED, "red_mushroom_pot_soup"),
            new Entry(Group.RICE, Style.BOILED, "cooked_rice"),
            new Entry(Group.RICE, Style.DRY, "egg_fried_rice"),
            new Entry(Group.RICE, Style.DRY, "braised_beef_rice_bowl"),
            new Entry(Group.MIXED, Style.BOILED, "chicken_and_mushroom_stew"),
            new Entry(Group.MIXED, Style.BOILED, "braised_beef_with_potatoes"),
            new Entry(Group.MIXED, Style.DRY, "scramble_egg_with_tomatoes"),
            new Entry(Group.MIXED, Style.DRY, "sweet_and_sour_pork"),
            new Entry(Group.MIXED, Style.DRY, "fish_flavored_shredded_pork"),
            new Entry(Group.MIXED, Style.BOILED, "beef_meatball_soup"),
            // записи 23-28: овощные и мясные супы (раньше овощной суп получал текстуру грибного)
            new Entry(Group.VEGES, Style.BOILED, "borscht"),
            new Entry(Group.VEGES, Style.BOILED, "dough_drop_soup"),
            new Entry(Group.MIXED, Style.BOILED, "lamb_and_radish_soup"),
            new Entry(Group.MEAT, Style.BOILED, "pork_bone_soup"),
            new Entry(Group.MIXED, Style.BOILED, "four_joy_meatball_soup"),
            new Entry(Group.MEAT, Style.BOILED, "spicy_blood_stew"));

    /**
     * custom_model_data (1..ENTRIES.size()) для набора продуктов и способа приготовления; вариант внутри категории зависит
     * от набора (стабильно). Суп (BOILED) получает текстуру супа, остальные способы — «сухого» блюда.
     */
    public static int modelData(List<ItemStack> inputs, int hash, CookMethod method) {
        int fish = 0, meat = 0, grain = 0, veges = 0, fungi = 0;
        for (ItemStack stack : inputs) {
            IngredientCategory category = IngredientRules.categoryOf(stack);
            switch (category) {
                case FISH -> fish++;
                case MEAT -> meat++;
                case GRAIN -> grain++;
                case VEGETABLE, FRUIT -> veges++;
                case FUNGUS -> fungi++;
                default -> { }
            }
        }
        int total = Math.max(1, inputs.size());
        Group group;
        if (fish * 2 >= total && fish > 0) group = Group.FISH;
        else if (meat * 2 >= total && meat > 0) group = Group.MEAT;
        else if (grain * 2 >= total && grain > 0) group = Group.RICE;
        else if (fungi * 2 > total) group = Group.FUNGI; // грибной суп только когда грибов строго больше половины
        else if ((veges + fungi) * 2 >= total && veges > 0) group = Group.VEGES;
        else group = Group.MIXED;

        List<Integer> candidates = candidates(group, method == CookMethod.BOILED ? Style.BOILED : Style.DRY);
        return candidates.get(Math.floorMod(hash, candidates.size())) + 1;
    }

    /** Записи группы нужного стиля; если такого нет, подходят любые записи группы (у грибов «сухим» блюдом служит овощное). */
    private static List<Integer> candidates(Group group, Style style) {
        List<Integer> exact = new ArrayList<>();
        List<Integer> any = new ArrayList<>();
        for (int i = 0; i < ENTRIES.size(); i++) {
            Entry entry = ENTRIES.get(i);
            if (entry.group() != group) {
                continue;
            }
            any.add(i);
            if (entry.style() == style) {
                exact.add(i);
            }
        }
        if (!exact.isEmpty()) {
            return exact;
        }
        return group == Group.FUNGI ? candidates(Group.VEGES, style) : any;
    }

    private DishCategory() {}
}
