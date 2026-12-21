package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Скрытое «усилие» повара: единственная основа качества блюда («Обычное», «Хорошее», «Отличное», «Шедевр»). Число нигде не
 * показывается (ни в подсказках, ни в HUD, ни в чате, ни в логах): оно считается молча, а игрок видит только итоговую ступень.
 * <pre>
 * 1.0 база
 * +2.0 варенье                       +1.5 за редкий ингредиент (не больше 3)
 * +1.2 за каждую специю              +2.0 овощной соус
 * +3.8 бёр-монте или демиглас        +3.0 готовка на масле (не фритюр)
 * +0.3 за слой жира (не больше 3)    +0.2 жидкость с питательностью или эффектами
 * +2.0 три и больше разных форм нарезки среди ингредиентов
 * +0.8 не меньше 70% ингредиентов дошли до идеальной готовности (90..110); складывается с бонусом ниже
 * +1.5 все ингредиенты дошли ровно до идеальной готовности (нет сырых и нет пережаренных)
 * +1.0 не меньше 70% ингредиентов дошли до «готово» в томлении (медленная аккуратная готовка, без масла и нарезки иначе не набрать)
 * +2.0 свежая рубленая зелень: добавлена вовремя и настаивалась не дольше 3 секунд (60 тиков) до конца готовки
 * -1.0 за каждый сгоревший ингредиент (сахар прощает до 2 сгоревших, если ингредиентов меньше 5)
 * </pre>
 * Ступени: 9.6 и больше «Шедевр», 6.8 «Отличное», 4.5 «Хорошее», ниже «Обычное». Жёсткие правила после порогов: фритюр всегда
 * «Обычное», меньше 4 твёрдых ингредиентов не выше «Хорошего», блюдо только из муки всегда «Обычное».
 */
public final class Effort {
    public static final double BASE = 1.0D;
    public static final double MASTERWORK_AT = 9.6D;
    public static final double EXCELLENT_AT = 6.8D;
    public static final double GOOD_AT = 4.5D;
    /** Меньше стольких твёрдых ингредиентов блюдо не поднимется выше «Хорошего». */
    public static final int MIN_INGREDIENTS_FOR_EXCELLENT = 4;
    /** Доля ингредиентов в идеальной готовности (90..110), с которой блюдо получает +0.8 усилия. */
    public static final float IDEAL_SHARE_BONUS_AT = 0.7F;
    /** Бонус усилия за томление (не меньше 70% ингредиентов дошли до «готово» под крышкой в одном слое жидкости). */
    public static final double SIMMER_EFFORT = 1.0D;

    /**
     * Всё, что влияет на усилие в момент выдачи блюда. jam: варят варенье (в горшке его основа это сахар и мёд, предмета с
     * «jam» в составе нет); now: игровое время конца готовки (для свежей зелени, отрицательное значение = время неизвестно).
     */
    public record Input(List<ItemStack> filled, List<ItemStack> inputs, SlotCooking slots, List<LiquidEntry> liquids,
                        Seasoning seasoning, boolean oil, boolean deepFried, int fatLayers, boolean jam, long now) {}

    /** Усилие повара (молча; нигде не выводится). */
    public static double of(Input in) {
        double effort = BASE;
        if (in.jam() || hasJam(in)) {
            effort += 2.0D;
        }
        effort += 1.5D * Math.min(3, rareCount(in.filled()));
        effort += 1.2D * in.seasoning().spices();
        if (in.seasoning().hasSauce("vegetable_sauce")) {
            effort += 2.0D;
        }
        if (in.seasoning().hasSauce("beurre_monte") || in.seasoning().hasSauce("demi_glace")) {
            effort += 3.8D;
        }
        if (in.oil() && !in.deepFried()) {
            effort += 3.0D;
        }
        effort += 0.3D * Math.min(3, in.fatLayers());
        if (hasNutritiousLiquid(in.liquids())) {
            effort += 0.2D;
        }
        if (cutDiversity(in.inputs()) >= 3) {
            effort += 2.0D;
        }
        if (in.slots().idealShare(in.inputs()) >= IDEAL_SHARE_BONUS_AT) {
            effort += 0.8D; // не меньше 70% ингредиентов в идеальной готовности
        }
        if (in.slots().allIdeal(in.inputs())) {
            effort += 1.5D;
        }
        if (in.slots().simmeredShare(in.inputs()) >= IDEAL_SHARE_BONUS_AT) {
            effort += SIMMER_EFFORT; // сытное блюдо целиком из цельных продуктов без масла иначе не дотягивает до «Хорошего»
        }
        if (in.now() >= 0L && in.seasoning().hasFreshHerbs(in.now())) {
            effort += 2.0D; // рубленая зелень, настоявшаяся не дольше 3 секунд
        }
        int forgiven = in.seasoning().burnForgiveness(SlotCooking.filled(in.inputs())); // сахар: до 2 сгоревших прощено
        effort -= 1.0D * in.slots().burned(in.inputs(), forgiven);
        return effort;
    }

    /** Ступень качества по усилию с жёсткими правилами поверх порогов. */
    public static Technique tier(Input in) {
        Technique tier = byThreshold(of(in));
        if (in.deepFried() || isFlourOnly(in.filled())) {
            return Technique.POOR; // фритюр и блюдо только из муки всегда «Обычное»
        }
        if (ingredientCount(in.inputs()) < MIN_INGREDIENTS_FOR_EXCELLENT && tier.ordinal() > Technique.GOOD.ordinal()) {
            return Technique.GOOD; // меньше 4 ингредиентов: выше «Хорошего» нельзя
        }
        return tier;
    }

    public static Technique byThreshold(double effort) {
        if (effort >= MASTERWORK_AT) {
            return Technique.MASTERPIECE;
        }
        if (effort >= EXCELLENT_AT) {
            return Technique.EXCELLENT;
        }
        return effort >= GOOD_AT ? Technique.GOOD : Technique.POOR;
    }

    /** Условная числовая оценка ступени (0..100) для кода, которому нужно число (в подсказках она не показывается). */
    public static float scoreOf(Technique tier) {
        return switch (tier) {
            case POOR -> 20.0F;
            case GOOD -> 50.0F;
            case EXCELLENT -> 72.0F;
            case MASTERPIECE -> 92.0F;
        };
    }

    // ------------------------------------------------------------ слагаемые

    /** Варенье: предмет варенья, банка с вареньем или жидкость-варенье. */
    private static boolean hasJam(Input in) {
        for (ItemStack stack : in.filled()) {
            if (isJam(stack)) {
                return true;
            }
        }
        for (LiquidEntry liquid : in.liquids()) {
            if (liquid.key().getPath().contains("jam")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isJam(ItemStack stack) {
        if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("jam")) {
            return true;
        }
        DishInfo info = stack.get(ModComponents.DISH_INFO.get());
        return stack.is(ModItems.CANNED_JAR.get()) && info != null && info.method() == CookMethod.JAM;
    }

    /** Редкий ингредиент: редкость предмета «редкая» и выше или бонус мастерства (ценность) в ingredient_modifiers. */
    private static int rareCount(List<ItemStack> filled) {
        int rare = 0;
        for (ItemStack stack : filled) {
            Rarity rarity = stack.getRarity();
            // редкий или изысканный (деликатес) ингредиент: ванильная редкость RARE/EPIC либо "elegant": true в ingredient_modifiers
            if (rarity == Rarity.RARE || rarity == Rarity.EPIC || IngredientModifiers.server(stack.getItem()).elegant()) {
                rare++;
            }
        }
        return rare;
    }

    /** Жидкость, у которой есть питательность или эффекты (не просто вода, масло и жир без свойств). */
    private static boolean hasNutritiousLiquid(List<LiquidEntry> liquids) {
        for (LiquidEntry entry : liquids) {
            Liquid liquid = Liquid.fromEntry(entry);
            if (liquid != null && (liquid.data().nutrition() > 0 || !liquid.data().effects().isEmpty())) {
                return true;
            }
        }
        return false;
    }

    /** Сколько разных форм нарезки среди ингредиентов блюда. */
    private static int cutDiversity(List<ItemStack> inputs) {
        Set<CutForm> forms = EnumSet.noneOf(CutForm.class);
        for (ItemStack stack : inputs) {
            CutForm cut = stack.get(ModComponents.CUT_FORM.get());
            if (cut != null) {
                forms.add(cut);
            }
        }
        return forms.size();
    }

    /** Сколько твёрдых ингредиентов в блюде (считаются штуки). */
    private static int ingredientCount(List<ItemStack> inputs) {
        int count = 0;
        for (ItemStack stack : inputs) {
            count += stack.isEmpty() ? 0 : Math.max(1, stack.getCount());
        }
        return count;
    }

    /** Блюдо целиком из муки: других твёрдых ингредиентов нет. */
    public static boolean isFlourOnly(List<ItemStack> filled) {
        if (filled.isEmpty()) {
            return false;
        }
        for (ItemStack stack : filled) {
            if (!IngredientRules.isFlour(stack)) {
                return false;
            }
        }
        return true;
    }

    private Effort() {}
}
