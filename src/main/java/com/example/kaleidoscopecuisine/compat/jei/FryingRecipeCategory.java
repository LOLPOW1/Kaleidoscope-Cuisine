package com.example.kaleidoscopecuisine.compat.jei;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.init.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Категория JEI «Фритюр»: фон берётся прямо у JEI-экрана вока Kaleidoscope Cookery (kaleidoscope_cookery:textures/gui/jei/pot.png,
 * без копирования файла). Над воком показан жир с числом слоёв: 1-3 это жарка в жире, 4-5 это фритюр. Без единого слова,
 * только значки и числа.
 */
public class FryingRecipeCategory implements IRecipeCategory<FryingJeiRecipe> {
    public static final RecipeType<FryingJeiRecipe> TYPE = RecipeType.create(KaleidoscopeCuisine.MODID, "frying", FryingJeiRecipe.class);
    /** Фон: нативная текстура JEI вока Kaleidoscope Cookery (ссылка по имени, ресурс не копируется). */
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "textures/gui/jei/pot.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 102;
    /** Где на фоне нарисован вок (по текстуре Kaleidoscope): жир показывается над ним. */
    private static final int FAT_X = 90;
    private static final int FAT_Y = 4;

    private final IDrawable background;
    private final IDrawable icon;

    public FryingRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND, 0, 0, WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.POT.get()));
    }

    public static List<FryingJeiRecipe> recipes() {
        return List.of(new FryingJeiRecipe(false), new FryingJeiRecipe(true));
    }

    @Override
    public RecipeType<FryingJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.kaleidoscope_cuisine.frying");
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
    public void draw(FryingJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        this.background.draw(graphics);
        // число слоёв жира над воком: 1-3 жарка, 4-5 фритюр (только цифры)
        graphics.drawString(Minecraft.getInstance().font, recipe.deep() ? "4-5" : "1-3", FAT_X + 20, FAT_Y + 4, 0xFF555555, false);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FryingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 15, 24)
                .addItemStacks(List.of(new ItemStack(Items.POTATO), new ItemStack(Items.CHICKEN), new ItemStack(Items.COD)))
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.INPUT, FAT_X, FAT_Y).addItemStack(BreezeJeiSamples.fat()); // жир над воком
        builder.addSlot(RecipeIngredientRole.OUTPUT, 143, 60).addItemStack(new ItemStack(ModItems.DISH.get())).setOutputSlotBackground();
        builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST)
                .addItemStack(new ItemStack(com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.POT.get()));
    }
}
