package com.example.kaleidoscopecuisine.recipe;

import com.example.kaleidoscopecuisine.init.ModRecipes;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.item.CannedJarItem;
import com.example.kaleidoscopecuisine.item.GlassJarItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Упаковка в крафте: пустая банка (#c:glass_jars) + готовое блюдо или нарезка = наша банка с этим предметом внутри (как после
 * клика по инвентарю). Запечатывается Shift + ПКМ; только тогда она становится консервами и начинает выдерживаться.
 */
public class CanningRecipe extends CustomRecipe {
    public CanningRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !jar(input).isEmpty() && !food(input).isEmpty() && input.ingredientCount() == 2;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        // упаковка без запечатывания: банку нужно запечатать Shift + ПКМ, и тогда начнётся выдержка (время известно только в мире)
        return GlassJarItem.packed(food(input));
    }

    private static ItemStack jar(CraftingInput input) {
        for (ItemStack stack : input.items()) {
            if (stack.is(ModTags.GLASS_JARS)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack food(CraftingInput input) {
        for (ItemStack stack : input.items()) {
            if (CannedJarItem.canCan(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CANNING.get();
    }
}
