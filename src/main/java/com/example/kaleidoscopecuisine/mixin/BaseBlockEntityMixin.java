package com.example.kaleidoscopecuisine.mixin;

import com.example.kaleidoscopecuisine.util.PotData;
import com.example.kaleidoscopecuisine.util.StockpotData;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Синхронизация вока и горшка для варки: клиенту не уходят проценты готовности, только ступень.
 * Оригинальный getUpdatePacket() собирает пакет через saveWithoutMetadata (там проценты есть),
 * поэтому для вока пакет пересобирается из getUpdateTag(), а в нём проценты вырезаны.
 */
@Mixin(BaseBlockEntity.class)
public abstract class BaseBlockEntityMixin {
    @Inject(method = "getUpdateTag", at = @At("RETURN"))
    private void kcuisine$hideProgress(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        Object self = this;
        int stage;
        if (self instanceof PotData data) {
            stage = data.kcuisine$getStage();
        } else if (self instanceof StockpotData data) {
            stage = data.kcuisine$getStage();
        } else {
            return;
        }
        CompoundTag tag = cir.getReturnValue();
        tag.remove("KcuProgress");
        tag.remove("KcuBaseTicks");
        tag.remove("KcuCutRate");
        tag.remove("KcuSinceFlip");
        tag.remove("KcuFlips");
        tag.remove("KcuScorch");
        tag.remove("KcuCustom");
        tag.remove("KcuEvap");
        tag.remove("KcuDry");
        tag.remove("KcuJars");
        tag.remove("KcuBeurre");
        tag.remove("KcuTicks");
        tag.remove("KcuDemi");
        tag.remove("KcuSterilDone");
        tag.remove("KcuSteril");
        tag.putInt("KcuStage", stage);
    }

    @Inject(method = "getUpdatePacket", at = @At("RETURN"), cancellable = true)
    private void kcuisine$packetWithoutProgress(CallbackInfoReturnable<Packet<ClientGamePacketListener>> cir) {
        if (!(((Object) this) instanceof PotData) && !(((Object) this) instanceof StockpotData)) {
            return;
        }
        BlockEntity self = (BlockEntity) (Object) this;
        cir.setReturnValue(ClientboundBlockEntityDataPacket.create(self, (be, registries) -> be.getUpdateTag(registries)));
    }
}
