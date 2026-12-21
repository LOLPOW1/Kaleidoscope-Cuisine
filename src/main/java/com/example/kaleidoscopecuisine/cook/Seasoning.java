package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.SauceData;
import com.example.kaleidoscopecuisine.data.SpiceType;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.item.SauceBottleItem;
import com.example.kaleidoscopecuisine.item.SpiceHelper;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Приправы, добавленные в сосуд ВО ВРЕМЯ готовки (Shift + ПКМ соусом или Спецмолом, а также рубленая зелень): вок, горшок и
 * котёл хранят это и переносят в готовое блюдо при выдаче. Те же правила, что у блюда в инвентаре: не больше 2 соусов, не
 * больше 2 разных специй, а эффекты тратят скрытый бюджет добавок (AdditiveBudget: жидкости сосуда идут первыми).
 * <p>
 * Рубленая зелень: если её добавили в самом конце готовки (ингредиенты уже готовы) и она настоялась {@link #HERB_STEEP_TICKS}
 * (2 секунды) до выдачи, блюдо получает +2.0 насыщения и +0.5 шкалы голода (1 очко); добавленная рано увядает и портит вкус:
 * минус {@link #HERB_WILT_PENALTY} очка питательности.
 */
public final class Seasoning {
    public static final int HERB_STEEP_TICKS = 40;
    /** Свежая зелень для усилия повара: добавлена вовремя и настаивалась не дольше 3 секунд (60 тиков) до конца готовки. */
    public static final int HERB_FRESH_MAX_TICKS = 60;
    public static final int HERB_WILT_PENALTY = 2;
    /** Сахар: прощает до 2 сгоревших ингредиентов, если ингредиентов меньше 5. */
    public static final int SUGAR_FORGIVEN_BURNS = 2;
    public static final int SUGAR_MAX_INGREDIENTS_EXCLUSIVE = 5;
    public static final float HERB_SATURATION = 2.0F;
    public static final int HERB_NUTRITION = 1;

    /** Одна добавка: соус (с данными порции) или специя. */
    public record Entry(boolean sauce, ResourceLocation id, @Nullable SauceData data) {}

    private final List<Entry> entries = new ArrayList<>();
    private boolean herbs;
    private boolean herbsEarly;
    private long herbsTime;
    /** Лист, из которого нарублена зелень: от него зависит цвет крапинок на блюде. */
    @Nullable private ResourceLocation herbsSource;

    // ------------------------------------------------------------ состояние

    public boolean isEmpty() {
        return this.entries.isEmpty() && !this.herbs;
    }

    /** Есть ли у блюда настоящее усилие повара: соусы, специи или вовремя добавленная зелень (для оценки качества). */
    public boolean countsAsEffort() {
        return !this.entries.isEmpty() || (this.herbs && !this.herbsEarly);
    }

    /** Сколько специй добавлено (для скрытого усилия повара). */
    public int spices() {
        return this.count(false);
    }

    /** Есть ли соус, чей id содержит эту часть пути (vegetable_sauce, beurre_monte, demi_glace). */
    public boolean hasSauce(String pathPart) {
        for (Entry entry : this.entries) {
            if (entry.sauce() && entry.id().getPath().contains(pathPart)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasHerbs() {
        return this.herbs;
    }

    /** Сахар в приправах этой готовки (минеральный minecraft:sugar через Спецмол). */
    public boolean hasSugar() {
        for (Entry entry : this.entries) {
            if (!entry.sauce() && SpiceHelper.typeOf(entry.id()) == SpiceType.SUGAR) {
                return true;
            }
        }
        return false;
    }

    /**
     * Сахар прощает подгоревшее: если в блюде меньше {@link #SUGAR_MAX_INGREDIENTS_EXCLUSIVE} ингредиентов, до
     * {@link #SUGAR_FORGIVEN_BURNS} сгоревших не дают штрафа усилию, не портят блюдо и не тянут его в «сгорело».
     * Возвращает, сколько сгоревших ингредиентов нужно не учитывать (0, если сахара нет или состав большой).
     */
    public int burnForgiveness(int ingredientCount) {
        return this.hasSugar() && ingredientCount < SUGAR_MAX_INGREDIENTS_EXCLUSIVE ? SUGAR_FORGIVEN_BURNS : 0;
    }

    /**
     * Свежая рубленая зелень: добавлена не слишком рано (не увяла) и к моменту now (конец готовки) настаивалась не дольше
     * {@link #HERB_FRESH_MAX_TICKS} тиков. Даёт +2.0 к скрытому усилию повара (Effort).
     */
    public boolean hasFreshHerbs(long now) {
        if (!this.herbs || this.herbsEarly || now < this.herbsTime) {
            return false;
        }
        return now - this.herbsTime <= HERB_FRESH_MAX_TICKS;
    }

    @Nullable
    public ResourceLocation herbSource() {
        return this.herbsSource;
    }

    public void clear() {
        this.entries.clear();
        this.herbs = false;
        this.herbsEarly = false;
        this.herbsTime = 0L;
        this.herbsSource = null;
    }

    private int count(boolean sauce) {
        int n = 0;
        for (Entry entry : this.entries) {
            if (entry.sauce() == sauce) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------ проверки и добавление

    /** Ключ сообщения, почему соус нельзя добавить, или null. */
    @Nullable
    public String sauceProblem() {
        return this.count(true) >= SauceBottleItem.MAX_SAUCES ? "message.kaleidoscope_cuisine.sauce.limit" : null;
    }

    /** Ключ сообщения, почему специю нельзя добавить, или null: не больше двух, и одна и та же специя дважды нельзя. */
    @Nullable
    public String spiceProblem(SpiceType type) {
        if (this.count(false) >= SpiceHelper.MAX_SPICES) {
            return "message.kaleidoscope_cuisine.spice.limit";
        }
        for (Entry entry : this.entries) {
            if (!entry.sauce() && SafeNbt.itemExists(entry.id()) && SpiceHelper.typeOf(entry.id()) == type) {
                return "message.kaleidoscope_cuisine.spice.duplicate";
            }
        }
        return null;
    }

    public void addSauce(ResourceLocation id, SauceData data) {
        this.entries.add(new Entry(true, id, data));
    }

    public void addSpice(ResourceLocation id) {
        this.entries.add(new Entry(false, id, null));
    }

    /** Одна порция зелени за приготовление; early = добавлена до готовности ингредиентов. */
    public boolean addHerbs(boolean early, long gameTime, @Nullable ResourceLocation source) {
        if (this.herbs) {
            return false;
        }
        this.herbs = true;
        this.herbsEarly = early;
        this.herbsTime = gameTime;
        this.herbsSource = source;
        return true;
    }

    // ------------------------------------------------------------ перенос в блюдо

    /** Переносит добавки в готовое блюдо: соусы и специи через бюджет добавок, затем итог по зелени. */
    public void applyTo(ItemStack dish, long now) {
        for (Entry entry : this.entries) {
            if (entry.sauce() && entry.data() != null) {
                SauceData data = entry.data();
                AdditiveBudget.add(dish, AdditiveBudget.SAUCE, data.effects(), data.nutrition(), data.saturation(), 0.0F);
                List<ResourceLocation> sauces = new ArrayList<>(SauceBottleItem.saucesOf(dish));
                sauces.add(entry.id());
                dish.set(ModComponents.SAUCED.get(), List.copyOf(sauces));
            } else if (!entry.sauce() && SafeNbt.itemExists(entry.id()) && SpiceHelper.typeOf(entry.id()) != null) {
                SpiceHelper.apply(dish, SpiceHelper.typeOf(entry.id()), entry.id());
            }
        }
        if (this.herbs) {
            FoodProperties food = dish.get(DataComponents.FOOD);
            if (food != null) {
                int nutrition = food.nutrition();
                float saturation = food.saturation();
                if (this.herbsEarly) {
                    nutrition = Math.max(1, nutrition - HERB_WILT_PENALTY); // увяла: минус питательность
                } else if (now - this.herbsTime >= HERB_STEEP_TICKS) {
                    nutrition += HERB_NUTRITION;
                    saturation += HERB_SATURATION; // настоялась 2 секунды: бонус
                }
                dish.set(DataComponents.FOOD, new FoodProperties(nutrition, saturation, food.canAlwaysEat(), food.eatSeconds(),
                        food.usingConvertsTo(), food.effects()));
            }
        }
    }

    // ------------------------------------------------------------ NBT

    public void save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry entry : this.entries) {
            CompoundTag e = new CompoundTag();
            e.putBoolean("Sauce", entry.sauce());
            e.putString("Id", entry.id().toString());
            if (entry.data() != null) {
                SauceData.CODEC.encodeStart(NbtOps.INSTANCE, entry.data()).result().ifPresent(t -> e.put("Data", t));
            }
            list.add(e);
        }
        tag.put("KcuSeasoning", list);
        tag.putBoolean("KcuHerbs", this.herbs);
        tag.putBoolean("KcuHerbsEarly", this.herbsEarly);
        tag.putLong("KcuHerbsTime", this.herbsTime);
        if (this.herbsSource != null) {
            tag.putString("KcuHerbsSource", this.herbsSource.toString());
        }
    }

    public void load(CompoundTag tag) {
        this.clear();
        for (Tag raw : tag.getList("KcuSeasoning", Tag.TAG_COMPOUND)) {
            try {
                CompoundTag e = (CompoundTag) raw;
                ResourceLocation id = ResourceLocation.tryParse(e.getString("Id"));
                if (!SafeNbt.itemExists(id)) {
                    SafeNbt.warn("Приправа {} не найдена (мод удалён?), она пропущена", e.getString("Id"));
                    continue;
                }
                SauceData data = e.contains("Data")
                        ? SauceData.CODEC.parse(NbtOps.INSTANCE, e.get("Data")).result().orElse(null) : null;
                if (e.getBoolean("Sauce") && data == null) {
                    continue; // соус без данных порции применить нечем
                }
                this.entries.add(new Entry(e.getBoolean("Sauce"), id, data));
            } catch (RuntimeException ex) {
                SafeNbt.warn("Запись приправы пропущена: {}", ex.toString());
            }
        }
        this.herbs = tag.getBoolean("KcuHerbs");
        this.herbsEarly = tag.getBoolean("KcuHerbsEarly");
        this.herbsTime = tag.getLong("KcuHerbsTime");
        this.herbsSource = tag.contains("KcuHerbsSource") ? ResourceLocation.tryParse(tag.getString("KcuHerbsSource")) : null;
    }
}
