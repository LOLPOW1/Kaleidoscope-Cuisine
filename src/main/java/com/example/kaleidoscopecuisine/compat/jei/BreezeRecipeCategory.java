package com.example.kaleidoscopecuisine.compat.jei;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.block.JuicerMenu;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import com.example.kaleidoscopecuisine.juice.BreezeRecipes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Категория JEI для разливного автомата «Бриз»: рисует окно автомата (тот же breeze.png) с анимированными стрелкой и
 * пузырьками и показывает базовые рецепты без начинки: смузи, мороженое, коктейль, слаш, фруктовый лёд, газировка и
 * милкшейк. Рецепты собираются тем же BreezeRecipes, что и сам автомат, поэтому категория не расходится с игрой.
 */
public class BreezeRecipeCategory implements IRecipeCategory<BreezeJeiRecipe> {
    public static final RecipeType<BreezeJeiRecipe> TYPE = RecipeType.create(KaleidoscopeCuisine.MODID, "breeze", BreezeJeiRecipe.class);
    private static final ResourceLocation TEXTURE = KaleidoscopeCuisine.id("textures/gui/container/breeze.png");
    private static final int WIDTH = JuicerMenu.WIDTH;
    private static final int HEIGHT = 96;

    private final IDrawable icon;
    private final IDrawableAnimated arrow;
    private final IDrawableAnimated bubbles;
    private final IDrawable power;

    public BreezeRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.JUICER.get()));
        this.power = guiHelper.createDrawableItemStack(new ItemStack(Items.REDSTONE));
        this.arrow = guiHelper.drawableBuilder(TEXTURE, 176, 0, 24, 17).buildAnimated(100, IDrawableAnimated.StartDirection.LEFT, false);
        this.bubbles = guiHelper.drawableBuilder(TEXTURE, 176, 17, 12, 29).buildAnimated(100, IDrawableAnimated.StartDirection.BOTTOM, false);
    }

    private static final int MAX_LISTED = 32;

    /** Все фрукты, ягоды и овощи для соков и смузи (#kaleidoscope_cuisine:flavorings), которые умеет давить Таз. */
    private static List<ItemStack> fruits() {
        List<ItemStack> fruits = new ArrayList<>();
        BuiltInRegistries.ITEM.getTag(ModTags.FLAVORINGS).ifPresent(tag -> tag.stream().limit(MAX_LISTED).forEach(holder -> {
            if (JuiceHelper.dataFor(BuiltInRegistries.ITEM.getKey(holder.value())) != null) {
                fruits.add(new ItemStack(holder.value()));
            }
        }));
        return fruits;
    }

    /**
     * Базовые рецепты: образцы подбираются через настоящий BreezeRecipes.find, лишнее отбрасывается. Слот с фруктом листает
     * все фрукты, результаты листаются в том же порядке; сок во входах показан белым «любым соком».
     */
    public static List<BreezeJeiRecipe> recipes() {
        List<BreezeJeiRecipe> list = new ArrayList<>();
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        ItemStack any = BreezeJeiSamples.anyJuice();
        List<ItemStack> fruits = fruits();
        // смузи: каждый фрукт даёт свой смузи
        List<ItemStack> smoothies = new ArrayList<>();
        List<ItemStack> usedFruits = new ArrayList<>();
        for (ItemStack fruit : fruits) {
            ItemStack out = outputOf(List.of(fruit, milk), bottle);
            if (out != null) {
                usedFruits.add(fruit);
                smoothies.add(out);
            }
        }
        if (!usedFruits.isEmpty()) {
            list.add(new BreezeJeiRecipe(List.of(usedFruits, List.of(milk)), bottle, smoothies));
        }
        // рецепты на соке: результаты листаются по всем фруктам (сок каждого плода)
        addJuiceRecipe(list, fruits, List.of(List.of(any), List.of(new ItemStack(Items.REDSTONE)), List.of(new ItemStack(Items.SUGAR))), bottle); // газировка: сок + редстоун + сахар
        addJuiceRecipe(list, fruits, List.of(List.of(any), List.of(new ItemStack(Items.EGG))), bottle);                      // коктейль
        addJuiceRecipe(list, fruits, List.of(List.of(any), List.of(new ItemStack(Items.ICE)), List.of(new ItemStack(Items.SUGAR))), new ItemStack(Items.BOWL)); // слаш в миске
        addJuiceRecipe(list, fruits, List.of(List.of(any), List.of(new ItemStack(Items.HONEY_BOTTLE)), List.of(new ItemStack(Items.ICE))), new ItemStack(Items.STICK)); // фруктовый лёд
        // мороженое и милкшейк
        ItemStack cone = new ItemStack(ModItems.WAFFLE_CONE.get());
        ItemStack iceCream = outputOf(List.of(milk, new ItemStack(Items.SNOWBALL), new ItemStack(Items.SUGAR)), cone);
        if (iceCream != null) {
            list.add(new BreezeJeiRecipe(List.of(List.of(milk), List.of(new ItemStack(Items.SNOWBALL)), List.of(new ItemStack(Items.SUGAR))), cone, List.of(iceCream)));
            ItemStack shake = outputOf(List.of(iceCream, milk), bottle);
            if (shake != null) {
                list.add(new BreezeJeiRecipe(List.of(List.of(iceCream), List.of(milk)), bottle, List.of(shake)));
            }
        }
        return list;
    }

    /** Рецепт на соке: вход один (белый «любой сок»), результаты по соку из каждого фрукта. */
    private static void addJuiceRecipe(List<BreezeJeiRecipe> list, List<ItemStack> fruits, List<List<ItemStack>> slots, ItemStack container) {
        List<ItemStack> outputs = new ArrayList<>();
        for (ItemStack fruit : fruits) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(fruit.getItem());
            List<ItemStack> inputs = new ArrayList<>();
            for (List<ItemStack> slot : slots) {
                inputs.add(slot.get(0).is(com.example.kaleidoscopecuisine.init.ModItems.JUICE_BOTTLE.get())
                        ? JuiceHelper.makeBottle(id, JuiceHelper.dataFor(id)) : slot.get(0));
            }
            ItemStack out = outputOf(inputs, container);
            if (out != null) {
                outputs.add(out);
            }
        }
        if (!outputs.isEmpty()) {
            list.add(new BreezeJeiRecipe(slots, container, outputs));
        }
    }

    @javax.annotation.Nullable
    private static ItemStack outputOf(List<ItemStack> inputs, ItemStack container) {
        SimpleContainer slots = new SimpleContainer(JuicerMenu.CONTAINER_SIZE);
        for (int i = 0; i < inputs.size(); i++) {
            slots.setItem(i, inputs.get(i).copy());
        }
        slots.setItem(BreezeRecipes.CONTAINER_SLOT, container.copy());
        BreezeRecipes.Match match = BreezeRecipes.find(slots);
        return match == null ? null : match.output();
    }

    @Override
    public RecipeType<BreezeJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.kaleidoscope_cuisine.juicer");
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public void draw(BreezeJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        graphics.blit(TEXTURE, 0, 0, 0, 0, WIDTH, HEIGHT);
        this.arrow.draw(graphics, 64, 41);
        this.bubbles.draw(graphics, 94, 26);
        this.power.draw(graphics, 66, 62); // автомат работает только от редстоун-сигнала
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BreezeJeiRecipe recipe, IFocusGroup focuses) {
        for (int i = 0; i < recipe.inputs().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 26, 17 + i * 18).addItemStacks(recipe.inputs().get(i));
        }
        builder.addSlot(RecipeIngredientRole.INPUT, 26, 75).addItemStack(recipe.container());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 132, 40).addItemStacks(recipe.outputs());
    }
}
