package dev.riftgun.client.compat.jei;

import dev.riftgun.core.RiftConstants;
import dev.riftgun.client.recipe.ClientRecipeCache;
import dev.riftgun.RiftGun;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import dev.riftgun.adventure.AdventureNotes;
import dev.riftgun.adventure.AnalysisRecipe;
import dev.riftgun.adventure.Analyzer;
import dev.riftgun.fuel.PortalGunComponents;
import dev.riftgun.recipe.FluidTransmutationRecipe;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Optional JEI bridge. This class is discovered only when JEI is installed.
 *
 * <p>The special crafting recipes (advanced basic module chain) are non-special
 * with a placeable {@code placementInfo}, so JEI's crafting category collects
 * them automatically exactly like the 1.21.1 build; the plugin supplies the custom
 * transmutation and coordinate analysis categories.
 */
@JeiPlugin
public final class RiftGunJeiPlugin implements IModPlugin {
    private static final Identifier UID = id("jei_plugin");
    private static final RecipeType<RecipeHolder<AnalysisRecipe>> ANALYSIS =
        RecipeType.createRecipeHolderType(id("analysis"));

    private static ItemStack genericNote() {
        var stack = AdventureNotes.create(id("all_entrances"));
        stack.set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.translatable("item.riftgun.generic_entrance"));
        stack.remove(net.minecraft.core.component.DataComponents.LORE);
        return stack;
    }

    @Override public void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(RiftGun.coordinateNote(),
            new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<ItemStack>() {
                @Override public Object getSubtypeData(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                    return AdventureNotes.special(stack) ? "entrance/" +
                        stack.get(PortalGunComponents.COORDINATE_SNAPSHOT).getStringOr("Dimension", "") : null;
                }
            });
    }

    @Override public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
        // JEI also discovers stacks from the parent creative tab. Keep their subtype
        // recipe indexes but expose only the generic note in the ingredient list.
        var manager = runtime.getIngredientManager();
        var specific = manager.getAllIngredients(VanillaTypes.ITEM_STACK).stream()
            .filter(AdventureNotes::special)
            .filter(stack -> !stack.get(PortalGunComponents.COORDINATE_SNAPSHOT)
                .getStringOr("Dimension", "").equals("riftgun:all_entrances"))
            .toList();
        if (!specific.isEmpty()) manager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, specific);
    }

    @Override public void registerExtraIngredients(mezz.jei.api.registration.IExtraIngredientRegistration registration) {
        registration.addExtraItemStacks(List.of(genericNote()));
    }
    private static final RecipeType<RecipeHolder<FluidTransmutationRecipe>> TRANSMUTATION =
        RecipeType.createRecipeHolderType(id("fluid_transmutation"));

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(RiftConstants.MOD_ID, path);
    }

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new AnalysisCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new FluidTransmutationCategory(
            registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registerTransmutationRecipes(registration, fluidRecipeSource());
        var analysis = ClientRecipeCache.analysis();
        var manager = singleplayerRecipeManager();
        if (analysis == null && manager != null) analysis = AnalysisRecipe.collect(manager.getRecipes());
        if (analysis != null && !analysis.isEmpty()) registration.addRecipes(ANALYSIS, analysis.stream()
            .filter(holder -> dev.riftgun.client.DimensionLabelState.validAnalysis(holder.id().identifier().toString())).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(Items.WATER_BUCKET, TRANSMUTATION);
        registration.addRecipeCatalyst(Analyzer.ITEM.get(), ANALYSIS);
    }

    private static final class AnalysisCategory implements IRecipeCategory<RecipeHolder<AnalysisRecipe>> {
        private final IDrawable icon;
        private final IDrawable arrow;
        AnalysisCategory(IGuiHelper gui) {
            icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, Analyzer.ITEM.get().getDefaultInstance());
            arrow = gui.getRecipeArrow();
        }
        @Override public RecipeType<RecipeHolder<AnalysisRecipe>> getRecipeType() { return ANALYSIS; }
        @Override public Component getTitle() { return Component.translatable("jei.riftgun.analysis"); }
        @Override public int getWidth() { return 144; }
        @Override public int getHeight() { return 54; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public Identifier getRegistryName(RecipeHolder<AnalysisRecipe> holder) { return holder.id().identifier(); }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<AnalysisRecipe> holder, IFocusGroup focuses) {
            var recipe = holder.value();
            for (int i = 0; i < 4; i++) {
                if (recipe.required(i) == 0) continue;
                builder.addInputSlot(3 + i * 20, 18).addItemStacks(java.util.Arrays.asList(recipe.examples(i))).setStandardSlotBackground();
            }
            builder.addOutputSlot(122, 18).addItemStack(AdventureNotes.create(recipe.dimension())).setStandardSlotBackground();
            builder.addInvisibleIngredients(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT).addItemStack(genericNote());
        }

        @Override public void draw(RecipeHolder<AnalysisRecipe> holder, mezz.jei.api.gui.ingredient.IRecipeSlotsView slots,
                                   GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;
            arrow.draw(graphics, 89, 18);
            graphics.text(font, AdventureNotes.label(holder.value().dimension()), 2, 2, 0xFF404040, false);
            graphics.text(font, Component.translatable("jei.riftgun.seconds", holder.value().ticks() / 20.0), 2, 42, 0xFF404040, false);
        }
    }

    // Package-visible seam so the recipe registration is testable without a client level.
    static void registerTransmutationRecipes(IRecipeRegistration registration,
                                             List<RecipeHolder<FluidTransmutationRecipe>> recipes) {
        if (!recipes.isEmpty()) registration.addRecipes(TRANSMUTATION, recipes);
    }

    private static List<RecipeHolder<FluidTransmutationRecipe>> fluidRecipeSource() {
        List<RecipeHolder<FluidTransmutationRecipe>> synced = ClientRecipeCache.get();
        if (synced != null) return synced;
        // Before a server sent its recipe map, the integrated server's manager
        // is authoritative (singleplayer).
        RecipeManager manager = singleplayerRecipeManager();
        return manager == null ? List.of() : fluidRecipes(manager);
    }

    private static RecipeManager singleplayerRecipeManager() {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        return server == null ? null : server.getRecipeManager();
    }

    private static List<RecipeHolder<FluidTransmutationRecipe>> fluidRecipes(RecipeManager manager) {
        return manager.getRecipes().stream()
            .filter(holder -> holder.value() instanceof FluidTransmutationRecipe)
            .map(holder -> (RecipeHolder<FluidTransmutationRecipe>) (RecipeHolder<?>) holder)
            .toList();
    }

    private static final class FluidTransmutationCategory
        implements IRecipeCategory<RecipeHolder<FluidTransmutationRecipe>> {
        private static final int WIDTH = 134;
        private static final int HEIGHT = 56;
        private static final int FLUID_SLOT_X = 2;
        private static final int SLOT_ROW_Y = 7;
        private static final int INPUT_GRID_X = 30;
        private static final int INPUT_GRID_Y = 2;
        private static final int INPUT_SLOT_SPACING = 18;
        private static final int OUTPUT_SLOT_X = 112;
        private static final int ARROW_X = 78;
        private static final int ARROW_Y = 20;
        private final IDrawable icon;
        private final IDrawable arrow;

        private FluidTransmutationCategory(IGuiHelper guiHelper) {
            icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(Items.WATER_BUCKET));
            arrow = guiHelper.getRecipeArrow();
        }

        @Override
        public IRecipeType<RecipeHolder<FluidTransmutationRecipe>> getRecipeType() {
            return TRANSMUTATION;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.riftgun.fluid_transmutation");
        }

        @Override
        public int getWidth() {
            return WIDTH;
        }

        @Override
        public int getHeight() {
            return HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public Identifier getIdentifier(RecipeHolder<FluidTransmutationRecipe> recipe) {
            return recipe.id().identifier();
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder,
                              RecipeHolder<FluidTransmutationRecipe> holder,
                              IFocusGroup focuses) {
            builder.addInputSlot(FLUID_SLOT_X, SLOT_ROW_Y)
                .addIngredient(NeoForgeTypes.FLUID_STACK, new FluidStack(Fluids.WATER, 1000))
                .setFluidRenderer(1000, true, 16, 40)
                .addRichTooltipCallback((slot, tooltip) -> tooltip.add(
                    Component.translatable("jei.riftgun.fluid_transmutation.water_source")));

            var ingredients = holder.value().ingredients();
            for (int index = 0; index < ingredients.size(); index++) {
                int x = INPUT_GRID_X + (index % 2) * INPUT_SLOT_SPACING;
                int y = INPUT_GRID_Y + (index / 2) * INPUT_SLOT_SPACING;
                builder.addInputSlot(x, y)
                    .addItemStacks(ingredients.get(index).ingredient().items()
                        .map(holder2 -> new ItemStack(holder2.value()))
                        .toList())
                    .setStandardSlotBackground();
            }

            builder.addOutputSlot(OUTPUT_SLOT_X, SLOT_ROW_Y)
                .addIngredient(NeoForgeTypes.FLUID_STACK, holder.value().result())
                .setFluidRenderer(1000, true, 16, 40);
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder extras,
                                       RecipeHolder<FluidTransmutationRecipe> recipe,
                                       IFocusGroup focuses) {
            extras.addDrawable(arrow, ARROW_X, ARROW_Y);
        }
    }
}
