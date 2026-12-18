package com.example.kaleidoscopecuisine.compat.jei;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.init.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/**
 * Страницы информации JEI для наших инструментов и станций. Плагин подхватывается JEI по аннотации, если JEI установлен;
 * сам мод от JEI не зависит. Тексты лежат в lang (jei.kaleidoscope_cuisine.info.*.N, абзацы по порядку).
 */
@JeiPlugin
public class KaleidoscopeCuisineJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return KaleidoscopeCuisine.id("jei_plugin");
    }

    /**
     * Образцы «любой сок» (белая бутылка) и бутылки жира нужны JEI только как предметы-заглушки в слотах рецептов: по ним
     * находятся рецепты «где получить» и «где используется», но самостоятельными предметами они быть не должны. Поэтому они
     * регистрируются (чтобы JEI знал их для поиска рецептов) и сразу скрываются из боковой панели ингредиентов вместе с
     * «голыми» заготовками продуктов «Бриза» (газировка, коктейль и так далее без данных), которые тоже выступают лишь образцами.
     */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        List<ItemStack> placeholders = List.of(BreezeJeiSamples.anyJuice(), BreezeJeiSamples.fat());
        runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, placeholders);
        List<ItemStack> hidden = new java.util.ArrayList<>(placeholders);
        for (ItemLike generic : List.of(ModItems.SODA.get(), ModItems.SMOOTHIE.get(), ModItems.MILKSHAKE.get(),
                ModItems.COCKTAIL.get(), ModItems.SLUSH.get(), ModItems.POPSICLE.get(), ModItems.ICE_CREAM.get())) {
            hidden.add(new ItemStack(generic));
        }
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new BreezeRecipeCategory(guiHelper), new PortGrillRecipeCategory(guiHelper),
                new BasinRecipeCategory(guiHelper), new FryingRecipeCategory(guiHelper));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModItems.JUICER.get()), BreezeRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.PORT_GRILL.get()), PortGrillRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.JUICE_BASIN.get()), BasinRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.POT.get()), FryingRecipeCategory.TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(BreezeRecipeCategory.TYPE, BreezeRecipeCategory.recipes());
        registration.addRecipes(PortGrillRecipeCategory.TYPE, PortGrillRecipeCategory.recipes());
        registration.addRecipes(BasinRecipeCategory.TYPE, BasinRecipeCategory.recipes());
        registration.addRecipes(FryingRecipeCategory.TYPE, FryingRecipeCategory.recipes());
        // нож и разделочная доска (предметы базового мода Kaleidoscope Cookery)
        info(registration, "cutting", 4,
                com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.CHOPPING_BOARD.get(),
                com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.IRON_KITCHEN_KNIFE.get(),
                com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.GOLD_KITCHEN_KNIFE.get(),
                com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.DIAMOND_KITCHEN_KNIFE.get(),
                com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.NETHERITE_KITCHEN_KNIFE.get());
        info(registration, "herbs", 1, ModItems.CHOPPED_HERBS.get());
        info(registration, "wok", 7, com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.POT.get());
        info(registration, "pot", 5, com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.STOCKPOT.get());
        info(registration, "juicer", 3, ModItems.JUICER.get(), ModItems.FAT_BOTTLE.get());
        info(registration, "spicemill", 1, ModItems.SPICEMILL.get());
        info(registration, "juice_basin", 2, ModItems.JUICE_BASIN.get());
        info(registration, "seasoning", 1, ModItems.VEGETABLE_SAUCE.get(), ModItems.DEMI_GLACE.get(), ModItems.BEURRE_MONTE.get(),
                ModItems.SPICEMILL.get());
        info(registration, "sauce", 3, ModItems.VEGETABLE_SAUCE.get(), ModItems.DEMI_GLACE.get(), ModItems.BEURRE_MONTE.get());
        info(registration, "jar", 4, ModItems.GLASS_JAR.get(), ModItems.CANNED_JAR.get());
        info(registration, "cauldron", 1, net.minecraft.world.item.Items.CAULDRON);
        info(registration, "commissioner", 3, ModItems.COMMISSIONER_TABLE.get());
    }

    /** Одна страница на группу предметов; абзацы берутся из lang по ключам jei.kaleidoscope_cuisine.info.<name>.1..count. */
    private static void info(IRecipeRegistration registration, String name, int paragraphs, ItemLike... items) {
        List<ItemStack> stacks = java.util.Arrays.stream(items).map(ItemStack::new).toList();
        Component[] text = new Component[paragraphs];
        for (int i = 0; i < paragraphs; i++) {
            text[i] = Component.translatable("jei.kaleidoscope_cuisine.info." + name + "." + (i + 1));
        }
        registration.addIngredientInfo(stacks, VanillaTypes.ITEM_STACK, text);
    }
}
