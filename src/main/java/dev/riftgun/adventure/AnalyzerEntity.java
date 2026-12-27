package dev.riftgun.adventure;

import java.util.*;
import net.minecraft.core.*;
//? if <1.21.11 {
import net.minecraft.nbt.CompoundTag;
//?}
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class AnalyzerEntity extends BaseContainerBlockEntity implements WorldlyContainer, RecipeInput {
    private static final int[] TOP = {0, 1, 2}, SIDE = {3}, BOTTOM = {4};
    private NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    //? if <1.21.11 {
    private ResourceLocation selected;
    private Map<ResourceLocation, AdventureDimensions.Definition> definitions;
    //?} else {
    /*private Identifier selected;
    private Map<Identifier, AdventureDimensions.Definition> definitions;
    *///?}
    private List<RecipeHolder<AnalysisRecipe>> options = List.of();
    private int index = -1;
    private int progress;
    private boolean dirty = true;

    AnalyzerEntity(BlockPos pos, BlockState state) { super(Analyzer.ENTITY.get(), pos, state); }

    List<RecipeHolder<AnalysisRecipe>> options() {
        var current = AdventureDimensions.all();
        //? if <1.21.11 {
        if (current == definitions || level == null || level.isClientSide) return options;
        //?} else {
        /*if (current == definitions || level == null || level.isClientSide()) return options;
        *///?}
        definitions = current;
        options = AnalysisCatalog.recipes(level.getServer());
        index = -1;
        //? if <1.21.11 {
        for (int i = 0; i < options.size(); i++) if (options.get(i).id().equals(selected)) index = i;
        //?} else {
        /*for (int i = 0; i < options.size(); i++) if (options.get(i).id().identifier().equals(selected)) index = i;
        *///?}
        if (index < 0) {
            progress = 0;
            if (selected == null && !options.isEmpty()) select(0);
        }
        dirty = true;
        return options;
    }

    void writeOptions(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(options().size());
        for (var holder : options) {
            //? if <1.21.11 {
            buf.writeResourceLocation(holder.id());
            buf.writeResourceLocation(definitions.get(holder.value().dimension()).icon());
            //?} else {
            /*buf.writeIdentifier(holder.id().identifier());
            AnalysisRecipe.STREAM.encode(buf, holder.value());
            buf.writeIdentifier(definitions.get(holder.value().dimension()).icon());
            *///?}
        }
    }

    int index() { return index; }
    int progress() { return progress; }
    boolean select(int choice) {
        if (choice < 0 || choice >= options.size()) return false;
        if (index == choice) return true;
        var next = options.get(choice);
        for (int i = 0; i < 4; i++)
            if (!getItem(i).isEmpty() && !next.value().accepts(i, getItem(i))) return false;
        index = choice;
        //? if <1.21.11 {
        selected = next.id();
        //?} else {
        /*selected = next.id().identifier();
        *///?}
        progress = 0;
        setChanged();
        return true;
    }

    static void tick(Level level, BlockPos pos, BlockState state, AnalyzerEntity machine) {
        if (machine.definitions != AdventureDimensions.all()) machine.options();
        boolean lit = state.getValue(BlockStateProperties.LIT);
        if (!machine.dirty && !lit) return;
        machine.dirty = false;
        boolean working = machine.advance();
        if (working != lit) level.setBlock(pos, state.setValue(BlockStateProperties.LIT, working), 3);
    }

    private boolean advance() {
        var recipe = index < 0 ? null : options.get(index).value();
        if (recipe == null || !recipe.matches(this, level)) {
            if (progress != 0) { progress = 0; super.setChanged(); }
            return false;
        }
        if (!getItem(4).isEmpty()) return false;
        if (++progress < recipe.ticks()) {
            level.blockEntityChanged(worldPosition);
            return true;
        }
        var result = AdventureNotes.create(recipe.dimension());
        for (int i = 0; i < 4; i++) getItem(i).shrink(recipe.required(i));
        items.set(4, result);
        progress = 0;
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 0.35f, 1.4f);
        return false;
    }

    @Override public void setChanged() { dirty = true; super.setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack item) {
        options();
        return index >= 0 && options.get(index).value().accepts(slot, item);
    }
    @Override public int[] getSlotsForFace(Direction side) { return side == Direction.UP ? TOP : side == Direction.DOWN ? BOTTOM : SIDE; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack item, Direction side) {
        return (side == Direction.UP ? slot < 3 : side != Direction.DOWN && slot == 3) && canPlaceItem(slot, item);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack item, Direction side) { return slot == 4 && side == Direction.DOWN; }
    @Override public boolean isEmpty() { return super.isEmpty(); }
    @Override public int size() { return 4; }
    @Override public int getContainerSize() { return 5; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return Component.translatable("block.riftgun.coordinate_analyzer"); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return new AnalyzerMenu(id, inv, this); }
    //? if <1.21.11 {
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        ContainerHelper.saveAllItems(tag, items, lookup);
    //?} else {
    /*@Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    *///?}
        if (selected != null) tag.putString("Selected", selected.toString());
        tag.putInt("Progress", progress);
    }
    //? if <1.21.11 {
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
    //?} else {
    /*@Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput tag) {
        super.loadAdditional(tag);
    *///?}
        items = NonNullList.withSize(5, ItemStack.EMPTY);
        //? if <1.21.11 {
        ContainerHelper.loadAllItems(tag, items, lookup);
        selected = ResourceLocation.tryParse(tag.getString("Selected"));
        progress = Math.max(0, tag.getInt("Progress"));
        //?} else {
        /*ContainerHelper.loadAllItems(tag, items);
        selected = Identifier.tryParse(tag.getStringOr("Selected", ""));
        progress = Math.max(0, tag.getIntOr("Progress", 0));
        *///?}
        definitions = null;
        dirty = true;
    }
}
