package dev.riftgun.adventure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

public record AnalysisRecipe(Identifier dimension, List<SizedIngredient> materials,
                             int paper, int ticks) implements Recipe<RecipeInput> {
    public AnalysisRecipe {
        materials = List.copyOf(materials);
        if (materials.isEmpty() || materials.size() > 3 || paper < 1 || paper > 64 || ticks < 1 || ticks > 32767
            || materials.stream().anyMatch(i -> i.count() < 1 || i.count() > 64))
            throw new IllegalArgumentException("Invalid analysis recipe for " + dimension);
    }

    public boolean accepts(int index, ItemStack stack) {
        return index == 3 ? stack.is(Items.PAPER)
            : index >= 0 && index < materials.size() && materials.get(index).ingredient().test(stack);
    }

    public int required(int index) {
        return index == 3 ? paper : index < materials.size() ? materials.get(index).count() : 0;
    }

    public ItemStack[] examples(int index) {
        if (index == 3) return new ItemStack[]{new ItemStack(Items.PAPER, paper)};
        return index < materials.size() ? materials.get(index).ingredient().items()
            .map(item -> new ItemStack(item.value(), required(index))).toArray(ItemStack[]::new) : new ItemStack[0];
    }

    @Override public boolean matches(RecipeInput input, Level level) {
        if (input.size() < 4) return false;
        for (int i = 0; i < 4; i++) {
            var stack = input.getItem(i);
            if (required(i) == 0 ? !stack.isEmpty() : !accepts(i, stack) || stack.getCount() < required(i)) return false;
        }
        return true;
    }

    @Override public String group() { return ""; }
    @Override public boolean showNotification() { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public ItemStack assemble(RecipeInput input) { return AdventureNotes.create(dimension); }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
    @Override public RecipeSerializer<AnalysisRecipe> getSerializer() { return Analyzer.SERIALIZER.get(); }
    @Override public RecipeType<AnalysisRecipe> getType() { return Analyzer.TYPE.get(); }

    @SuppressWarnings("unchecked")
    public static List<RecipeHolder<AnalysisRecipe>> collect(java.util.Collection<RecipeHolder<?>> recipes) {
        return recipes.stream().filter(holder -> holder.value() instanceof AnalysisRecipe)
            .map(holder -> (RecipeHolder<AnalysisRecipe>) (RecipeHolder<?>) holder).toList();
    }

    private static final MapCodec<AnalysisRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Identifier.CODEC.fieldOf("dimension").forGetter(AnalysisRecipe::dimension),
        SizedIngredient.NESTED_CODEC.listOf(1, 3).fieldOf("materials").forGetter(AnalysisRecipe::materials),
        Codec.intRange(1, 64).fieldOf("paper").forGetter(AnalysisRecipe::paper),
        Codec.intRange(1, 32767).fieldOf("ticks").forGetter(AnalysisRecipe::ticks)
    ).apply(i, AnalysisRecipe::new));

    static final StreamCodec<RegistryFriendlyByteBuf, AnalysisRecipe> STREAM = StreamCodec.composite(
        Identifier.STREAM_CODEC, AnalysisRecipe::dimension,
        SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(3)), AnalysisRecipe::materials,
        ByteBufCodecs.VAR_INT, AnalysisRecipe::paper,
        ByteBufCodecs.VAR_INT, AnalysisRecipe::ticks, AnalysisRecipe::new);

    static final RecipeSerializer<AnalysisRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM);
}
