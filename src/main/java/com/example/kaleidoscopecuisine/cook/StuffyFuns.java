package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.effect.ModEffects;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Модуль «Stuffy'n'Funs»: шуточные ингредиенты со скрытыми эффектами при поедании блюда (в подсказке их нет).
 * Состав запоминается в скрытом компоненте STUFFY (id -> число штук): целый TNT, порох, жемчуг Края, плод хоруса,
 * панцирь шалкера, щиток и шлем черепахи. Включается конфигом enableStuffyAndFuns.
 * <p>
 * Для античит- и грифер-логов (CoreProtect, GriefLogger и подобных) всё приписывается съевшему игроку: взрывы получают
 * его как источник (Level#explode с entity = игрок, штатные ExplosionEvent), поджоги идут через его сущность, телепорты
 * через события EntityTeleportEvent, плюс игровые события GameEvent с игроком в качестве причины и запись в лог сервера.
 */
public final class StuffyFuns {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation TNT = ResourceLocation.withDefaultNamespace("tnt");
    private static final ResourceLocation GUNPOWDER = ResourceLocation.withDefaultNamespace("gunpowder");
    private static final ResourceLocation ENDER_PEARL = ResourceLocation.withDefaultNamespace("ender_pearl");
    private static final ResourceLocation CHORUS_FRUIT = ResourceLocation.withDefaultNamespace("chorus_fruit");
    private static final ResourceLocation SHULKER_SHELL = ResourceLocation.withDefaultNamespace("shulker_shell");
    private static final ResourceLocation TURTLE_SCUTE = ResourceLocation.withDefaultNamespace("turtle_scute");
    private static final ResourceLocation TURTLE_HELMET = ResourceLocation.withDefaultNamespace("turtle_helmet");

    private static final float TNT_POWER = 6.0F;
    private static final float GUNPOWDER_BLAST_POWER = 2.0F;
    private static final float SNEEZE_DAMAGE = 12.0F; // 6 сердец
    private static final double SNEEZE_RANGE = 2.0;
    private static final float PEARL_RANGE = 20.0F;
    /** Скорость запуска: подъём около 26 блоков (было около 11 без медленного падения): на 15 блоков выше прежнего. */
    private static final double SHULKER_LAUNCH = 2.3;
    /** Метка полёта в постоянных данных игрока: пока она есть, Медленное падение ещё не включено (см. StuffyEvents). */
    public static final String SHULKER_FLIGHT_KEY = "kcuisine_shulker_flight";
    private static final int TURTLE_TICKS = 600;

    /** Записывает состав шуточных ингредиентов в блюдо (все они кладутся в сосуд только целиком). Компонент не показывается. */
    public static void attach(ItemStack dish, List<ItemStack> ingredients) {
        if (!CuisineConfig.ENABLE_STUFFY_AND_FUNS.get()) {
            return;
        }
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        for (ItemStack stack : ingredients) {
            if (!stack.is(ModTags.STUFFY)) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            counts.merge(id, 1, Integer::sum);
        }
        if (!counts.isEmpty()) {
            dish.set(ModComponents.STUFFY.get(), counts);
        }
    }

    /** Срабатывание при поедании блюда или откусывании куска (только сервер, только игрок). */
    public static void trigger(LivingEntity eater, ItemStack dish) {
        if (!(eater instanceof ServerPlayer player) || !CuisineConfig.ENABLE_STUFFY_AND_FUNS.get()) {
            return;
        }
        Map<ResourceLocation, Integer> counts = dish.get(ModComponents.STUFFY.get());
        if (counts == null || counts.isEmpty()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (counts.containsKey(GUNPOWDER)) {
            gunpowder(level, player, counts.get(GUNPOWDER));
        }
        if (counts.containsKey(SHULKER_SHELL)) {
            log(player, "shulker_launch");
            player.setDeltaMovement(player.getDeltaMovement().x, SHULKER_LAUNCH, player.getDeltaMovement().z);
            player.hurtMarked = true;
            player.resetFallDistance();
            player.getPersistentData().putInt(SHULKER_FLIGHT_KEY, 0); // Медленное падение включится, когда игрок начнёт падать
            level.playSound(null, player.blockPosition(), SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.ENTITY_ACTION, player.position());
        }
        if (counts.containsKey(TURTLE_SCUTE) || counts.containsKey(TURTLE_HELMET)) {
            log(player, "turtle");
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TURTLE_TICKS, 3));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, TURTLE_TICKS, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, TURTLE_TICKS, 0));
            player.addEffect(new MobEffectInstance(ModEffects.TURTLE_FORM, TURTLE_TICKS, 0, false, false, true)); // поза плавания на суше
        }
        if (counts.containsKey(ENDER_PEARL)) {
            pearl(level, player);
        }
        if (counts.containsKey(CHORUS_FRUIT)) {
            chorus(level, player);
        }
        if (counts.containsKey(TNT)) {
            log(player, "tnt_explosion");
            lethalBlast(level, player);
        }
    }

    /**
     * Смертельный взрыв съеденного TNT: никакой защиты от него нет. Эффекты, смягчающие урон (Сопротивление,
     * Поглощение), снимаются, взрыв происходит в центре тела игрока на полную мощность (настоящий урон от взрыва с игроком
     * в роли источника: ExplosionEvent и грифер-логи видят, кто взорвал), а если броня или чары всё же оставили игрока живым,
     * добавляется взрывной урон, равный запасу здоровья. Спасти может только тотем бессмертия, как и от любого другого урона.
     */
    private static void lethalBlast(ServerLevel level, ServerPlayer player) {
        player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        player.removeEffect(MobEffects.ABSORPTION);
        player.setAbsorptionAmount(0.0F);
        level.explode(player, player.getX(), player.getY(0.5), player.getZ(), TNT_POWER, Level.ExplosionInteraction.TNT);
        if (player.isAlive()) {
            player.hurt(level.damageSources().explosion(player, player), player.getMaxHealth() * 4.0F);
        }
    }

    private static void gunpowder(ServerLevel level, ServerPlayer player, int count) {
        if (count >= 4) {
            log(player, "gunpowder_blast");
            level.explode(player, player.getX(), player.getY(0.5), player.getZ(), GUNPOWDER_BLAST_POWER, Level.ExplosionInteraction.NONE);
        } else if (count == 3) {
            log(player, "gunpowder_sneeze");
            sneezeFire(level, player);
            player.hurt(level.damageSources().onFire(), SNEEZE_DAMAGE);
        } else {
            log(player, "gunpowder_ignite");
            player.igniteForSeconds(4.0F * count);
        }
    }

    /** «Чих огнём»: конус в 2 блока по взгляду: частицы пламени, поджог существ и огонь на подходящих блоках. */
    private static void sneezeFire(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        for (int i = 0; i < 40; i++) {
            double dist = level.random.nextDouble() * SNEEZE_RANGE;
            double spread = 0.35 * dist;
            Vec3 point = eye.add(look.scale(dist)).add(
                    (level.random.nextDouble() - 0.5) * spread, (level.random.nextDouble() - 0.5) * spread, (level.random.nextDouble() - 0.5) * spread);
            level.sendParticles(ParticleTypes.FLAME, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.02);
        }
        Vec3 end = eye.add(look.scale(SNEEZE_RANGE));
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(0.7), e -> e != player)) {
            Vec3 toTarget = target.getEyePosition().subtract(eye);
            if (toTarget.length() <= SNEEZE_RANGE + 0.5 && toTarget.normalize().dot(look) > 0.7) {
                target.igniteForSeconds(4.0F); // огонь приписывается игроку: он же и поджёг
                target.setLastHurtByMob(player);
            }
        }
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK)) {
            for (double d = 1.0; d <= SNEEZE_RANGE; d += 1.0) {
                BlockPos pos = BlockPos.containing(eye.add(look.scale(d)));
                if (level.isEmptyBlock(pos) && BaseFireBlock.canBePlacedAt(level, pos, player.getDirection())) {
                    level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
                    level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
                }
            }
        }
    }

    /** Жемчуг Края: рывок вперёд по взгляду (до дальности броска), без застревания в стенах. */
    private static void pearl(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 target = eye.add(look.scale(PEARL_RANGE));
        var hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double reach = hit.getType() == HitResult.Type.MISS ? PEARL_RANGE : Math.max(0.0, hit.getLocation().distanceTo(eye) - 0.6);
        // отступаем от точки удара назад по лучу, пока игроку не хватит места
        for (double d = reach; d >= 0.0; d -= 0.5) {
            Vec3 dest = eye.add(look.scale(d)).subtract(0.0, player.getEyeHeight(), 0.0);
            AABB box = player.getBoundingBox().move(dest.subtract(player.position()));
            if (level.noCollision(player, box)) {
                teleport(level, player, dest, "ender_pearl_teleport");
                return;
            }
        }
    }

    /** Плод хоруса: стандартный случайный телепорт (до 16 попыток в радиусе 16 блоков). */
    private static void chorus(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < 16; i++) {
            double x = player.getX() + (level.random.nextDouble() - 0.5) * 16.0;
            double y = Mth.clamp(player.getY() + (level.random.nextInt(16) - 8), level.getMinBuildHeight(),
                    level.getMinBuildHeight() + level.getLogicalHeight() - 1);
            double z = player.getZ() + (level.random.nextDouble() - 0.5) * 16.0;
            if (player.isPassenger()) {
                player.stopRiding();
            }
            Vec3 old = player.position();
            EntityTeleportEvent.ChorusFruit event = new EntityTeleportEvent.ChorusFruit(player, x, y, z);
            if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
                return;
            }
            if (player.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true)) {
                log(player, "chorus_teleport");
                level.gameEvent(GameEvent.TELEPORT, old, GameEvent.Context.of(player));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }
        }
    }

    private static void teleport(ServerLevel level, ServerPlayer player, Vec3 dest, String what) {
        EntityTeleportEvent.EnderEntity event = new EntityTeleportEvent.EnderEntity(player, dest.x, dest.y, dest.z);
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
            return;
        }
        log(player, what);
        Vec3 old = player.position();
        player.teleportTo(event.getTargetX(), event.getTargetY(), event.getTargetZ());
        player.resetFallDistance();
        level.gameEvent(GameEvent.TELEPORT, old, GameEvent.Context.of(player));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void log(ServerPlayer player, String effect) {
        LOGGER.info("[Stuffy'n'Funs] Player {} at {} triggered {} via dish", player.getGameProfile().getName(),
                player.blockPosition().toShortString(), effect);
    }

    private StuffyFuns() {}
}
