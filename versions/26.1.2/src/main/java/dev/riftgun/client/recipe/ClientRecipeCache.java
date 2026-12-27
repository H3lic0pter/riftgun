package dev.riftgun.client.recipe;

import dev.riftgun.recipe.FluidTransmutationRecipe;
import dev.riftgun.recipe.RiftGunRecipes;
import java.util.List;
import dev.riftgun.adventure.AnalysisRecipe;
import dev.riftgun.adventure.Analyzer;
import java.util.Set;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Client-side copy of the fluid-transmutation recipes from the server's synced
 * recipe map ({@link RecipesReceivedEvent}). The server advertises the recipe
 * type via {@code OnDatapackSyncEvent}, so the synced map carries the recipes;
 * this mirrors AE2's approach of keeping the synced map gated on the type.
 */
public final class ClientRecipeCache {
    private static volatile List<RecipeHolder<FluidTransmutationRecipe>> recipes;

    private static volatile List<RecipeHolder<AnalysisRecipe>> analysis;

    public static List<RecipeHolder<AnalysisRecipe>> analysis() { return analysis; }

    /** Stores the fluid recipes found in the synced map, gated on the advertised type. */
    public static void setFrom(RecipeMap recipeMap, Set<RecipeType<?>> recipeTypes) {
        analysis = recipeTypes.contains(Analyzer.TYPE.get()) ? AnalysisRecipe.collect(recipeMap.values()) : null;
        if (!recipeTypes.contains(RiftGunRecipes.FLUID_TRANSMUTATION_TYPE.get())) {
            recipes = null;
            return;
        }
        List<RecipeHolder<FluidTransmutationRecipe>> matched = recipeMap.values().stream()
            .filter(holder -> holder.value() instanceof FluidTransmutationRecipe)
            .map(holder -> (RecipeHolder<FluidTransmutationRecipe>) (RecipeHolder<?>) holder)
            .toList();
        recipes = List.copyOf(matched);
    }

    /** @return the synced recipes, or null before the server has synced them. */
    public static List<RecipeHolder<FluidTransmutationRecipe>> get() {
        return recipes;
    }

    private ClientRecipeCache() {}
}
