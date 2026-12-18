package com.example.kaleidoscopecuisine.compat.jei;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.init.ModItems;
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
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Категория JEI «Порт-Гриль»: жидкое тесто в вафлю. Самое тесто крафтится в верстаке (обычный рецепт, виден в JEI). */
public class PortGrillRecipeCategory implements IRecipeCategory<PortGrillJeiRecipe> {
    public static final RecipeType<PortGrillJeiRecipe> TYPE = RecipeType.create(KaleidoscopeCuisine.MODID, "port_grill", PortGrillJeiRecipe.class);
    private static final int WIDTH = 120;
    private static final int HEIGHT = 44;

    private final IDrawable icon;
    private final IDrawableAnimated arrow;
    private final IDrawable power;

    public PortGrillRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.PORT_GRILL.get()));
        this.power = guiHelper.createDrawableItemStack(new ItemStack(net.minecraft.world.item.Items.REDSTONE));
        this.arrow = guiHelper.createAnimatedRecipeArrow(100);
    }

    public static List<PortGrillJeiRecipe> recipes() {
        return List.of(new PortGrillJeiRecipe(new ItemStack(ModItems.LIQUID_BATTER.get()), new ItemStack(ModItems.WAFFLE.get())));
    }

    @Override
    public RecipeType<PortGrillJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.kaleidoscope_cuisine.port_grill");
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
    public void draw(PortGrillJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        this.arrow.draw(graphics, 47, 8);
        this.power.draw(graphics, 51, 26); // запуск редстоун-сигналом: только значок, без подписей
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PortGrillJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 8).addItemStack(recipe.batter()).setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.OUTPUT, 84, 8).addItemStack(recipe.waffle()).setOutputSlotBackground();
    }
}
