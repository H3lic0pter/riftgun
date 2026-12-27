package dev.riftgun.adventure;

import com.mojang.logging.LogUtils;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Server thread only. A new definitions snapshot invalidates every machine together. */
public final class AnalysisCatalog {
    private AnalysisCatalog() {}

    //? if <1.21.11 {
    private record Index(Map<ResourceLocation, AdventureDimensions.Definition> definitions,
    //?} else {
    /*private record Index(Map<Identifier, AdventureDimensions.Definition> definitions,
    *///?}
                         List<RecipeHolder<AnalysisRecipe>> recipes) {}
    private static final Map<MinecraftServer, Index> INDEX = new WeakHashMap<>();

    public static List<RecipeHolder<AnalysisRecipe>> recipes(MinecraftServer server) {
        var current = AdventureDimensions.all();
        var index = INDEX.get(server);
        if (index == null || index.definitions() != current) {
            index = new Index(current, build(server, current));
            INDEX.put(server, index);
        }
        return index.recipes();
    }

    public static void clear(MinecraftServer server) {
        INDEX.remove(server);
    }

    private static List<RecipeHolder<AnalysisRecipe>> build(MinecraftServer server,
            //? if <1.21.11 {
            Map<ResourceLocation, AdventureDimensions.Definition> current) {
            //?} else {
            /*Map<Identifier, AdventureDimensions.Definition> current) {
            *///?}
        var recipes = new ArrayList<RecipeHolder<AnalysisRecipe>>();
        //? if <1.21.11 {
        for (var holder : server.getRecipeManager().getAllRecipesFor(Analyzer.TYPE.get())) {
        //?} else {
        /*for (var holder : AnalysisRecipe.collect(server.getRecipeManager().getRecipes())) {
        *///?}
            var recipe = holder.value();
            if (!current.containsKey(recipe.dimension()) || server.getLevel(
                    ResourceKey.create(Registries.DIMENSION, recipe.dimension())) == null
                    //? if <1.21.11 {
                    || recipe.materials().stream().anyMatch(i -> Arrays.stream(i.getItems())
                    //?} else {
                    /*|| recipe.materials().stream().anyMatch(i -> i.ingredient().items().map(holderItem -> holderItem.value().getDefaultInstance())
                    *///?}
                        .noneMatch(stack -> !stack.isEmpty() && stack.getMaxStackSize() >= i.count()))) {
                LogUtils.getLogger().warn("Ignoring unavailable coordinate analysis recipe {}", holder.id());
                continue;
            }
            recipes.add(holder);
        }
        recipes.sort(Comparator.<RecipeHolder<AnalysisRecipe>>comparingInt(h -> current.get(h.value().dimension()).order())
            //? if <1.21.11 {
            .thenComparing(RecipeHolder::id));
            //?} else {
            /*.thenComparing(h -> h.id().identifier()));
            *///?}
        return List.copyOf(recipes);
    }
}
