package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.block.PlacedDishBlock;
import com.example.kaleidoscopecuisine.block.PlacedDishType;
import com.example.kaleidoscopecuisine.cook.CookingLore;
import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/** Блюдо, приготовленное в нашем воке без рецепта Kaleidoscope. Еда и эффекты лежат в компоненте FOOD. */
public class DishItem extends Item {
    public DishItem(Properties properties) {
        super(properties);
    }

    /**
     * ПКМ по блоку ставит блюдо в мир 3D-блоком, как еду Kaleidoscope Cookery, если у его текстуры есть 3D-модель
     * (PlacedDishType). Все компоненты блюда сохраняются в блоке и возвращаются при поломке целого блюда. Если поставить
     * нельзя (или у текстуры нет 3D-модели), блюдо ест игрок, как раньше.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        PlacedDishType type = PlacedDishType.of(stack);
        if (type != null && PlacedDishBlock.place(new BlockPlaceContext(context), type, stack)) {
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }
        return super.useOn(context);
    }

    @Override
    public Component getName(ItemStack stack) {
        DishInfo info = stack.get(ModComponents.DISH_INFO.get());
        if (info == null || info.ingredients().isEmpty()) {
            return super.getName(stack);
        }
        return describe(info);
    }

    /**
     * Название по умолчанию: префикс способа приготовления (жаркое, фритюр, суп, варенье, консервы, соленья) + состав.
     * Банка, запечатанная с несколькими разными ингредиентами, называется «Соленья»; консервами остаётся банка с одним
     * и тем же ингредиентом (например, 4 одинаковых).
     */
    public static Component describe(DishInfo info) {
        List<ResourceLocation> ids = info.ingredients();
        String kind = info.charred() ? "charred" : info.method().getSerializedName();
        if (info.method() == CookMethod.CANNED && ids.size() > 1) {
            kind = "pickled";
        }
        Component first = BuiltInRegistries.ITEM.get(ids.get(0)).getDescription();
        if (ids.size() == 1) {
            return Component.translatable("item.kaleidoscope_cuisine.dish." + kind + ".1", first);
        }
        Component second = BuiltInRegistries.ITEM.get(ids.get(1)).getDescription();
        if (ids.size() == 2) {
            return Component.translatable("item.kaleidoscope_cuisine.dish." + kind + ".2", first, second);
        }
        return Component.translatable("item.kaleidoscope_cuisine.dish." + kind + ".n", first, second);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DishInfo info = stack.get(ModComponents.DISH_INFO.get());
        Component quality = QualityLabels.of(stack); // единая строка уровня; у блюд с мастерством её добавляет TooltipEvents
        if (quality != null) {
            tooltip.add(quality);
        }
        if (info != null) {
            for (ResourceLocation id : info.ingredients()) {
                tooltip.add(Component.literal("• ").append(BuiltInRegistries.ITEM.get(id).getDescription())
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
            tooltip.addAll(CookingLore.describe(info, stack)); // одна фраза о состоянии блюда и по одной об ингредиентах
        }
    }
}
