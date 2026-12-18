package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.data.BreezeInfo;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.init.ModSounds;
import com.example.kaleidoscopecuisine.juice.BreezeRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Разливной автомат «Бриз»: работает только через окно (3 входных слота, слот тары, слот начинки и выход) и только при
 * подаче редстоун-сигнала. Рецепты живут в BreezeRecipes. Сок давится и жир вытапливается в Тазе, поэтому у «Бриза» нет ни приёма предметов блоком, ни выброса, ни
 * редстоун-запуска: пока он запитан, слоты складываются в рецепт и выходной слот пуст, идёт работа 5 секунд со звуком, затем результат
 * ложится в выход.
 */
public class JuicerBlockEntity extends BlockEntity implements MenuProvider {
    /** Длительность любого рецепта: 5 секунд, звук работы (около 5.6 с) играет один раз и заканчивается к выдаче. */
    private static final int MACHINE_TICKS = 100;

    /** Слоты окна: 0-2 входные, 3 тара (бутылка, палочка, рожок или мороженое), 4 выход, 5 начинка. */
    private final SimpleContainer items = new SimpleContainer(JuicerMenu.CONTAINER_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            JuicerBlockEntity.this.setChanged();
        }
    };
    private int machineProgress;
    /** Рецепт, который сейчас выполняется (по составу результата): смена рецепта сбрасывает прогресс. */
    private BreezeInfo machineRecipe;

    /** Прогресс и длительность для окна (синхронизируются в меню через ContainerData). */
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? JuicerBlockEntity.this.machineProgress : MACHINE_TICKS;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                JuicerBlockEntity.this.machineProgress = value;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public JuicerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JUICER.get(), pos, state);
    }

    public SimpleContainer getItems() {
        return this.items;
    }

    public void serverTick(Level level) {
        if (!CuisineConfig.JUICER_ENABLED.get() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        this.tickMachine(serverLevel);
    }

    /**
     * Рецепт окна. Рецепты различаются по составу результата (BreezeInfo), а не по стеку: в еде стеков лежат лямбды эффектов,
     * и такие стеки никогда не равны друг другу (из-за этого прогресс сбрасывался каждый тик, а звук играл бесконечно). По
     * окончании тратится по одному предмету из задействованных слотов (остатки вроде пустого ведра возвращаются в слот или
     * выпадают).
     */
    private void tickMachine(ServerLevel level) {
        this.ejectOrphanTopping(level);
        if (!level.hasNeighborSignal(this.worldPosition)) {
            return; // без редстоун-сигнала рецепты не начинаются и не продвигаются
        }
        BreezeRecipes.Match match = BreezeRecipes.find(this.items);
        if (match == null || !this.items.getItem(JuicerMenu.OUTPUT_SLOT).isEmpty()) {
            if (this.machineProgress > 0 || this.machineRecipe != null) {
                this.machineProgress = 0;
                this.machineRecipe = null;
                this.setChanged();
            }
            return;
        }
        if (!match.info().equals(this.machineRecipe)) {
            this.machineRecipe = match.info();
            this.machineProgress = 0;
        }
        if (this.machineProgress == 0) {
            level.playSound(null, this.worldPosition, ModSounds.BREEZE_WORK.get(), SoundSource.BLOCKS, 0.7F, 1.0F);
        }
        if (this.machineProgress % 8 == 0) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.05,
                    this.worldPosition.getZ() + 0.5, 2, 0.2, 0.02, 0.2, 0.01);
        }
        if (++this.machineProgress < MACHINE_TICKS) {
            return;
        }
        for (int slot : match.consumed()) {
            ItemStack stack = this.items.getItem(slot);
            ItemStack remainder = stack.getCraftingRemainingItem();
            stack.shrink(1);
            if (!remainder.isEmpty()) {
                if (stack.isEmpty()) {
                    this.items.setItem(slot, remainder);
                } else {
                    Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0,
                            this.worldPosition.getZ() + 0.5, remainder);
                }
            }
        }
        this.items.setItem(JuicerMenu.OUTPUT_SLOT, match.output().copy());
        this.machineProgress = 0;
        this.machineRecipe = null;
        level.playSound(null, this.worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
        this.setChanged();
    }

    /** Слот начинки существует только при рожке в таре: если рожок убрали, начинка выпадает, а не застревает. */
    private void ejectOrphanTopping(ServerLevel level) {
        ItemStack topping = this.items.getItem(JuicerMenu.TOPPING_SLOT);
        if (!topping.isEmpty() && !BreezeRecipes.allowsTopping(this.items.getItem(JuicerMenu.CONTAINER_SLOT))) {
            Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0,
                    this.worldPosition.getZ() + 0.5, topping);
            this.items.setItem(JuicerMenu.TOPPING_SLOT, ItemStack.EMPTY);
        }
    }

    // ------------------------------------------------------------ сохранение и окно

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items.getItems(), registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.clearContent();
        ContainerHelper.loadAllItems(tag, this.items.getItems(), registries);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.kaleidoscope_cuisine.juicer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new JuicerMenu(id, inventory, this.items, this.menuData);
    }
}
