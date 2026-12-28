package dev.riftgun.adventure.structure;

import net.minecraft.network.chat.Component;

/** Preserve the translation and its arguments until the command reaches the player's client. */
public final class BuildError extends IllegalArgumentException {
    private final Component message;

    public BuildError(String key, Object... arguments) {
        this(key, null, arguments);
    }

    public BuildError(String key, Throwable cause, Object... arguments) {
        super(key + " " + java.util.Arrays.toString(arguments), cause);
        message = Component.translatable(key, arguments);
    }

    public static Component describe(Throwable failure) {
        if (failure instanceof BuildError error) return error.message;
        if (failure.getCause() instanceof BuildError error) return error.message;
        return Component.literal(java.util.Objects.toString(failure.getMessage(), failure.getClass().getSimpleName()));
    }
}
