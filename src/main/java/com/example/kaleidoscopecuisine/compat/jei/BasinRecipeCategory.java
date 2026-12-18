package com.example.kaleidoscopecuisine.compat.jei;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.data.SpiceType;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Категория JEI «Таз»: для сока рисует схему с ногами (сапоги) и поршнем, то есть оба способа давить; для жира и соли
 * показывает воду, мясо и источник тепла. Ингредиенты и результаты листаются синхронными парами: сок подходит из любого
 * плода или овоща.
 */
public class BasinRecipeCategory implements IRecipeCategory<BasinJeiRecipe> {
    public static final RecipeType<BasinJeiRecipe> TYPE = RecipeType.create(KaleidoscopeCuisine.MODID, "basin", BasinJeiRecipe.class);
    private static final int WIDTH = 170;
    private static final int HEIGHT = 74;
    private static final int MAX_LISTED = 24;

    private final IDrawable icon;
    private final IDrawable boots;
    private final IDrawable piston;
    private final IDrawable basin;
    private final IDrawable heat;
    private final IDrawableAnimated arrow;

    public BasinRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.JUICE_BASIN.get()));
        this.boots = guiHelper.createDrawableItemStack(new ItemStack(Items.LEATHER_BOOTS));
        this.piston = guiHelper.createDrawableItemStack(new ItemStack(Items.PISTON));
        this.basin = guiHelper.createDrawableItemStack(new ItemStack(ModItems.JUICE_BASIN.get()));
        this.heat = guiHelper.createDrawableItemStack(new ItemStack(Items.CAMPFIRE));
        this.arrow = guiHelper.createAnimatedRecipeArrow(100);
    }

    public static List<BasinJeiRecipe> recipes() {
        List<ItemStack> fruits = new ArrayList<>();
        List<ItemStack> juices = new ArrayList<>();
        BuiltInRegistries.ITEM.getTag(ModTags.FLAVORINGS).ifPresent(tag -> tag.stream().limit(MAX_LISTED).forEach(holder -> {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(holder.value());
            if (JuiceHelper.dataFor(id) != null && !JuiceHelper.isFatSource(id)) {
                fruits.add(new ItemStack(holder.value()));
                juices.add(JuiceHelper.makeBottle(id, JuiceHelper.dataFor(id)));
            }
        }));
        List<ItemStack> meats = new ArrayList<>();
        List<ItemStack> fats = new ArrayList<>();
        BuiltInRegistries.ITEM.getTag(ModTags.FAT_SOURCES).ifPresent(tag -> tag.stream().limit(MAX_LISTED).forEach(holder -> {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(holder.value());
            if (JuiceHelper.dataFor(id) != null) {
                meats.add(new ItemStack(holder.value()));
                fats.add(JuiceHelper.makeFatBottle(id, JuiceHelper.dataFor(id)));
            }
        }));
        List<BasinJeiRecipe> list = new ArrayList<>();
        if (!fruits.isEmpty()) {
            list.add(new BasinJeiRecipe(BasinJeiRecipe.Kind.JUICE, fruits, List.of(new ItemStack(Items.GLASS_BOTTLE)), juices));
        }
        if (!meats.isEmpty()) {
            list.add(new BasinJeiRecipe(BasinJeiRecipe.Kind.FAT, meats, List.of(new ItemStack(Items.WATER_BUCKET)), fats));
        }
        list.add(new BasinJeiRecipe(BasinJeiRecipe.Kind.SALT, List.of(new ItemStack(Items.WATER_BUCKET)), List.of(),
                List.of(new ItemStack(ModItems.SPICES.get(SpiceType.SALT).get(), 3))));
        return list;
    }

    @Override
    public RecipeType<BasinJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.kaleidoscope_cuisine.juice_basin");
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
    public void setRecipe(IRecipeLayoutBuilder builder, BasinJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 6, 8).addItemStacks(recipe.inputs()).setStandardSlotBackground();
        if (!recipe.extras().isEmpty()) {
            // для сока: стеклянная бутылка, которой разливают; для жира: ведро воды
            builder.addSlot(RecipeIngredientRole.CATALYST, 6, 44).addItemStacks(recipe.extras()).setStandardSlotBackground();
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 146, 28).addItemStacks(recipe.outputs()).setOutputSlotBackground();
        // сам Таз как катализатор рецепта
        builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemStack(new ItemStack(ModItems.JUICE_BASIN.get()));
    }

    @Override
    public void draw(BasinJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        this.basin.draw(graphics, 98, 28);
        this.arrow.draw(graphics, 120, 28);
        if (recipe.kind() == BasinJeiRecipe.Kind.JUICE) {
            // ноги (2 прыжка на слой) и поршень (все слои сразу): только значки и цифра
            this.boots.draw(graphics, 40, 8);
            graphics.drawString(font, "2", 58, 12, 0xFF555555, false);
            this.piston.draw(graphics, 40, 32);
        } else {
            this.heat.draw(graphics, 40, 8); // источник тепла под тазом
        }
    }
}
