package dev.riftgun.acid;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class SprayerRefillRecipe extends CustomRecipe {
    //? if >=1.21.11 {
    /*static RecipeSerializer<SprayerRefillRecipe> serializer() {
        var recipe = new SprayerRefillRecipe();
        return new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(recipe),
            net.minecraft.network.codec.StreamCodec.unit(recipe));
    }
    *///?} else {
    public SprayerRefillRecipe(net.minecraft.world.item.crafting.CraftingBookCategory category) {
        super(category);
    }

    static RecipeSerializer<SprayerRefillRecipe> serializer() {
        return new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(SprayerRefillRecipe::new);
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
    //?}

    @Override public RecipeSerializer<? extends CustomRecipe> getSerializer() { return AcidContent.REFILL.get(); }

    private record Match(ItemStack sprayer, int slot, ItemStack remainder) {}

    private Match match(CraftingInput input) {
        ItemStack sprayer = ItemStack.EMPTY;
        int container = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack item = input.getItem(i);
            if (item.isEmpty()) continue;
            if (item.is(AcidContent.SPRAYER.get())) {
                if (!sprayer.isEmpty() || SprayerFluids.amount(item) >= SprayerFluids.CAPACITY) return null;
                sprayer = item;
            } else if (container == -1) container = i;
            else return null;
        }
        if (sprayer.isEmpty() || container < 0) return null;
        var remaining = SprayerFluids.drainedCopy(input.getItem(container));
        return remaining == null ? null : new Match(sprayer, container, remaining);
    }

    @Override public boolean matches(CraftingInput input, Level level) { return match(input) != null; }

    @Override
    //? if >=1.21.11 {
    /*public ItemStack assemble(CraftingInput input) {
    *///?} else {
    public ItemStack assemble(CraftingInput input, net.minecraft.core.HolderLookup.Provider registries) {
    //?}
        var match = match(input);
        if (match == null) return ItemStack.EMPTY;
        var result = match.sprayer().copyWithCount(1);
        SprayerFluids.fill(result);
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        var items = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        var match = match(input);
        if (match != null) items.set(match.slot(), match.remainder());
        return items;
    }
}
