package com.example.kaleidoscopecuisine.branding;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.network.BrandSyncPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Команда /brand delete &lt;название&gt; (и её синоним /brand remove). Удалить бренд может только его владелец или оператор
 * (уровень прав 2 и выше). Бренд убирается из сохранённых данных, всем игрокам рассылается актуальный список. Владельцу,
 * ликвидировавшему свой бренд, выдаётся достижение «Банкротство».
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class BrandCommands {
    private BrandCommands() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("brand").then(sub("delete")).then(sub("remove")));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> sub(String literal) {
        return Commands.literal(literal).then(Commands.argument("name", StringArgumentType.greedyString())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                        BrandSavedData.get(context.getSource().getServer()).all().stream()
                                .filter(brand -> canDelete(context.getSource(), brand))
                                .map(Brand::name).toList(), builder))
                .executes(BrandCommands::delete));
    }

    /** Владелец бренда или оператор. */
    private static boolean canDelete(CommandSourceStack source, Brand brand) {
        return source.hasPermission(2)
                || (source.getEntity() instanceof ServerPlayer player && player.getUUID().equals(brand.owner()));
    }

    private static int delete(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "name").trim();
        BrandSavedData data = BrandSavedData.get(source.getServer());
        Optional<Brand> found = data.all().stream().filter(brand -> brand.name().toLowerCase(Locale.ROOT)
                .equals(name.toLowerCase(Locale.ROOT))).findFirst();
        if (found.isEmpty()) {
            source.sendFailure(Component.translatable("commands.kaleidoscope_cuisine.brand.not_found", name));
            return 0;
        }
        Brand brand = found.get();
        if (!canDelete(source, brand)) {
            source.sendFailure(Component.translatable("commands.kaleidoscope_cuisine.brand.no_permission", brand.name()));
            return 0;
        }
        data.remove(brand.owner());
        PacketDistributor.sendToAllPlayers(new BrandSyncPayload(true, List.copyOf(data.all())));
        source.sendSuccess(() -> Component.translatable("commands.kaleidoscope_cuisine.brand.deleted", brand.name()), true);
        if (source.getEntity() instanceof ServerPlayer player && player.getUUID().equals(brand.owner())) {
            ModAdvancements.award(player, ModAdvancements.BANKRUPTCY);
        }
        return 1;
    }
}
