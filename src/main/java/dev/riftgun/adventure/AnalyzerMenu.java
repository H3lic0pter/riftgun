package dev.riftgun.adventure;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class AnalyzerMenu extends AbstractContainerMenu {
    public static final int INVENTORY_X = 122, INVENTORY_Y = 111;
    public static final int INPUT_X = 126, INPUT_STEP = 24, OUTPUT_X = 262, PROCESS_Y = 68;
    public final List<RecipeHolder<AnalysisRecipe>> recipes;
    public final List<ItemStack> icons = new ArrayList<>();
    private final Container inventory;
    private final DataSlot selection;
    private final DataSlot elapsed;

    public AnalyzerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, new SimpleContainer(5));
        int count = buf.readVarInt();
        for (int i = 0; i < count; i++) {
            //? if <1.21.11 {
            var key = buf.readResourceLocation();
            var holder = inv.player.level().getRecipeManager().byKey(key).orElseThrow();
            recipes.add(new RecipeHolder<>(key, (AnalysisRecipe) holder.value()));
            icons.add(BuiltInRegistries.ITEM.get(buf.readResourceLocation()).getDefaultInstance());
            //?} else {
            /*var key = buf.readIdentifier();
            var recipeId = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, key);
            recipes.add(new RecipeHolder<>(recipeId, AnalysisRecipe.STREAM.decode(buf)));
            icons.add(BuiltInRegistries.ITEM.getValue(buf.readIdentifier()).getDefaultInstance());
            *///?}
        }
    }

    AnalyzerMenu(int id, Inventory inv, Container inventory) {
        super(Analyzer.MENU.get(), id);
        this.inventory = inventory;
        recipes = inventory instanceof AnalyzerEntity machine ? machine.options() : new ArrayList<>();
        selection = addDataSlot(field(true));
        elapsed = addDataSlot(field(false));
        for (int i = 0; i < 5; i++) {
            int x = i < 4 ? INPUT_X + i * INPUT_STEP : OUTPUT_X;
            addSlot(new Slot(inventory, i, x, PROCESS_Y) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return current() != null && current().accepts(getContainerSlot(), stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
    }

    private DataSlot field(boolean selected) {
        return new DataSlot() {
            private int value;
            @Override public int get() {
                if (inventory instanceof AnalyzerEntity machine) return selected ? machine.index() : machine.progress();
                return value;
            }
            @Override public void set(int next) { value = next; }
        };
    }

    public int selected() { return selection.get(); }
    public int progress() { return elapsed.get(); }
    public AnalysisRecipe current() {
        return selected() < 0 || selected() >= recipes.size() ? null : recipes.get(selected()).value();
    }

    @Override public boolean stillValid(Player player) {
        return inventory.stillValid(player) && (!(inventory instanceof AnalyzerEntity machine) || recipes == machine.options());
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(inventory instanceof AnalyzerEntity machine) || !stillValid(player) || id < 0 || id >= recipes.size()) return false;
        if (machine.select(id)) return true;
        //? if <1.21.11 {
        player.displayClientMessage(Component.translatable("message.riftgun.incompatible_inputs"), true);
        //?} else {
        /*if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
            serverPlayer.sendOverlayMessage(Component.translatable("message.riftgun.incompatible_inputs"));
        *///?}
        return false;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        var source = slots.get(slot);
        var stack = source.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (slot < 5) {
            if (!moveItemStackTo(stack, 5, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            var recipe = current();
            if (recipe == null) return ItemStack.EMPTY;
            for (int i = 0; i < 4 && !stack.isEmpty(); i++) {
                if (!recipe.accepts(i, stack)) continue;
                int need = recipe.required(i) - slots.get(i).getItem().getCount();
                if (need <= 0) continue;
                var portion = stack.split(need);
                moveItemStackTo(portion, i, i + 1, false);
                stack.grow(portion.getCount());
            }
            if (copy.getCount() == stack.getCount() && !moveItemStackTo(stack, 0, 4, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return copy;
    }
}
