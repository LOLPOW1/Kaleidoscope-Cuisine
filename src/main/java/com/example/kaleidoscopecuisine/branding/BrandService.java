package com.example.kaleidoscopecuisine.branding;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.network.BrandActionPayload;
import com.example.kaleidoscopecuisine.network.BrandStatusPayload;
import com.example.kaleidoscopecuisine.network.BrandSyncPayload;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

/**
 * Серверная логика комиссии брендов. Каждое действие перепроверяется на сервере: комиссар, слот эмблемы, оплата, название.
 * Создание стоит branding.createCostEmeralds, смена названия — branding.renameCostEmeralds; смена эмблемы и оформления бесплатна.
 * Бренд ставится на блюдо не за столом, а в окне названия блюда (см. Naming).
 */
public final class BrandService {
    private static final TagKey<Item> FOODS = commonTag("foods");
    private static final TagKey<Item> FOOD = commonTag("food");
    private static final TagKey<Item> TOOLS = commonTag("tools");
    private static final TagKey<Item> WEAPONS = commonTag("weapons");

    private static TagKey<Item> commonTag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /**
     * Что годится в эмблему: баннер (с его цветом и узором), еда (#c:foods, #c:food и любая съедобная вещь), инструменты
     * (#c:tools), оружие (#c:weapons), двери и блоки, которые добываются топором. Используется и клиентом (слот), и сервером (проверка).
     */
    public static boolean isValidEmblem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.is(ItemTags.BANNERS) || stack.is(FOODS) || stack.is(FOOD) || stack.is(TOOLS) || stack.is(WEAPONS)
                || stack.is(ItemTags.DOORS) || stack.has(DataComponents.FOOD)
                || (stack.getItem() instanceof BlockItem block
                && block.getBlock().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE));
    }

    public static void apply(ServerPlayer player, BrandMenu menu, BrandActionPayload action) {
        if (!menu.checkBoundNow()) {
            status(player, "no_commissioner", true, 0);
            return;
        }
        BrandSavedData data = BrandSavedData.get(player.server);
        Optional<Brand> existing = data.byOwner(player.getUUID());
        switch (action.action()) {
            case CREATE -> create(player, menu, data, existing, action);
            case RENAME -> rename(player, data, existing, action);
            case UPDATE_EMBLEM -> updateEmblem(player, menu, data, existing);
        }
    }

    private static void create(ServerPlayer player, BrandMenu menu, BrandSavedData data, Optional<Brand> existing,
                               BrandActionPayload action) {
        if (existing.isPresent()) {
            status(player, "exists", true, 0);
            return;
        }
        String name = checkName(player, data, action.name());
        ItemStack emblem = checkEmblem(player, menu);
        if (name == null || emblem == null) {
            return;
        }
        int cost = CuisineConfig.BRAND_CREATE_COST.get();
        if (!pay(player, cost)) {
            status(player, "need_emeralds", true, cost);
            return;
        }
        commit(data, new Brand(player.getUUID(), name, action.bold(), action.underlined(), color(action.color()),
                emblem.copyWithCount(1)));
        status(player, "created", false, 0);
        ModAdvancements.award(player, ModAdvancements.OWN_BUSINESS);
    }

    /** Название и оформление. Платно только если меняется само название. */
    private static void rename(ServerPlayer player, BrandSavedData data, Optional<Brand> existing, BrandActionPayload action) {
        if (existing.isEmpty()) {
            status(player, "no_brand", true, 0);
            return;
        }
        Brand old = existing.get();
        String name = checkName(player, data, action.name());
        if (name == null) {
            return;
        }
        int cost = name.equals(old.name()) ? 0 : CuisineConfig.BRAND_RENAME_COST.get();
        if (!pay(player, cost)) {
            status(player, "need_emeralds", true, cost);
            return;
        }
        commit(data, new Brand(old.owner(), name, action.bold(), action.underlined(), color(action.color()), old.emblem()));
        status(player, "renamed", false, 0);
    }

    private static void updateEmblem(ServerPlayer player, BrandMenu menu, BrandSavedData data, Optional<Brand> existing) {
        if (existing.isEmpty()) {
            status(player, "no_brand", true, 0);
            return;
        }
        ItemStack emblem = checkEmblem(player, menu);
        if (emblem == null) {
            return;
        }
        Brand old = existing.get();
        commit(data, new Brand(old.owner(), old.name(), old.bold(), old.underlined(), old.color(), emblem.copyWithCount(1)));
        status(player, "emblem_updated", false, 0);
    }

    /** Допустимое название или null (причина уже отправлена игроку). Своё же прежнее название занятым не считается. */
    private static String checkName(ServerPlayer player, BrandSavedData data, String raw) {
        String name = raw.strip();
        if (name.isEmpty()) {
            status(player, "name_empty", true, 0);
            return null;
        }
        if (name.length() > CuisineConfig.BRAND_MAX_NAME_LENGTH.get() || name.chars().anyMatch(c -> c < 32 || c == '§')) {
            status(player, "name_invalid", true, 0);
            return null;
        }
        if (data.nameTaken(name, player.getUUID())) {
            status(player, "name_taken", true, 0);
            return null;
        }
        return name;
    }

    /** Предмет из слота эмблемы или null (причина уже отправлена игроку). */
    private static ItemStack checkEmblem(ServerPlayer player, BrandMenu menu) {
        ItemStack emblem = menu.emblemStack();
        if (emblem.isEmpty()) {
            status(player, "need_emblem", true, 0);
            return null;
        }
        if (!isValidEmblem(emblem)) {
            status(player, "bad_emblem", true, 0);
            return null;
        }
        return emblem;
    }

    private static void commit(BrandSavedData data, Brand brand) {
        data.put(brand);
        PacketDistributor.sendToAllPlayers(new BrandSyncPayload(false, List.of(brand)));
    }

    private static int color(int color) {
        return Mth.clamp(color, 0, Brand.COLORS - 1);
    }

    /** Списывает изумруды из инвентаря; в творческом режиме бесплатно. false = не хватает, ничего не списано. */
    private static boolean pay(ServerPlayer player, int cost) {
        if (cost <= 0 || player.getAbilities().instabuild) {
            return true;
        }
        Inventory inventory = player.getInventory();
        int have = 0;
        for (ItemStack stack : inventory.items) {
            if (stack.is(Items.EMERALD)) {
                have += stack.getCount();
            }
        }
        for (ItemStack stack : inventory.offhand) {
            if (stack.is(Items.EMERALD)) {
                have += stack.getCount();
            }
        }
        if (have < cost) {
            return false;
        }
        int left = cost;
        for (ItemStack stack : inventory.items) {
            if (left > 0 && stack.is(Items.EMERALD)) {
                int taken = Math.min(left, stack.getCount());
                stack.shrink(taken);
                left -= taken;
            }
        }
        for (ItemStack stack : inventory.offhand) {
            if (left > 0 && stack.is(Items.EMERALD)) {
                int taken = Math.min(left, stack.getCount());
                stack.shrink(taken);
                left -= taken;
            }
        }
        inventory.setChanged();
        return true;
    }

    /** Результат действия показывается внутри окна, а не в чате и не над хотбаром. */
    private static void status(ServerPlayer player, String key, boolean error, int arg) {
        PacketDistributor.sendToPlayer(player, new BrandStatusPayload(key, error, arg));
    }

    private BrandService() {}
}
