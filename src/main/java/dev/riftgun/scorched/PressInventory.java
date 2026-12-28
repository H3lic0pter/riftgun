package dev.riftgun.scorched;

import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PressInventory extends BlockEntity implements WorldlyContainer {
    private final NonNullList<ItemStack> slots=NonNullList.withSize(3,ItemStack.EMPTY);
    private int elapsed;

    PressInventory(BlockPos pos,BlockState s) { super(CityContent.INVENTORY.get(),pos,s); }
    void process(ServerLevel world,BlockState state) {
        int fill=state.getValue(StonePress.FILL);
        if(fill<8 && slots.get(0).is(Items.GLOW_BERRIES)) {
            slots.get(0).shrink(1);
            StonePress.add(world,worldPosition,state);
        } else if(fill==8) {
            if(++elapsed%20==0) StonePress.sound(world,worldPosition,SoundEvents.HONEY_BLOCK_HIT,.65f);
            if(elapsed>=100) {
                elapsed=0;
                world.setBlock(worldPosition,state.setValue(StonePress.FILL,9),3);
                StonePress.sound(world,worldPosition,SoundEvents.COMPOSTER_READY,1);
                world.blockEvent(worldPosition,state.getBlock(),1,0);
            }
        } else if(fill==9 && slots.get(1).is(Items.BUCKET) && slots.get(2).isEmpty()) {
            slots.get(1).shrink(1);
            slots.set(2,new ItemStack(GlowJuice.BUCKET.get()));
            StonePress.empty(world,worldPosition,state);
        } else return;
        setChanged();
    }

    //? if <1.21.11 {
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider provider) {
        super.saveAdditional(tag,provider);
        ContainerHelper.saveAllItems(tag,slots,provider);
    //?} else {
    /*@Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag,slots);
    *///?}
        tag.putInt("Elapsed",elapsed);
    }
    //? if <1.21.11 {
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider provider) {
        super.loadAdditional(tag,provider);
    //?} else {
    /*@Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput tag) {
        super.loadAdditional(tag);
    *///?}
        slots.clear();
        //? if <1.21.11 {
        ContainerHelper.loadAllItems(tag,slots,provider);
        elapsed=tag.getInt("Elapsed");
        //?} else {
        /*ContainerHelper.loadAllItems(tag,slots);
        elapsed=tag.getIntOr("Elapsed",0);
        *///?}
    }
    @Override public int getContainerSize() { return slots.size(); }
    @Override public boolean isEmpty() { return slots.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return slots.get(slot); }
    @Override public ItemStack removeItem(int slot,int count) {
        var item=ContainerHelper.removeItem(slots,slot,count);
        if(!item.isEmpty()) setChanged();
        return item;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(slots,slot); }
    @Override public void setItem(int slot,ItemStack stack) { slots.set(slot,stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this,player); }
    @Override public void clearContent() { slots.clear(); setChanged(); }
    @Override public int[] getSlotsForFace(Direction d) {
        return new int[]{d==Direction.UP ? 0 : d==Direction.DOWN ? 2 : 1};
    }
    @Override public boolean canPlaceItem(int slot,ItemStack stack) {
        return slot==0 && stack.is(Items.GLOW_BERRIES) || slot==1 && stack.is(Items.BUCKET);
    }
    @Override public boolean canPlaceItemThroughFace(int slot,ItemStack stack,Direction d) {
        return canPlaceItem(slot,stack) && (slot==0 ? d==Direction.UP : d!=null && d.getAxis().isHorizontal());
    }
    @Override public boolean canTakeItemThroughFace(int slot,ItemStack stack,Direction d) {
        return slot==2 && d==Direction.DOWN;
    }
}
