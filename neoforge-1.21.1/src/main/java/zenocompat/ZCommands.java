package zenocompat;

import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;

/** 26.1's command permission checks on 1.21.1's levels. */
public final class ZCommands {
    private ZCommands() {}

    /** 26.1's {@code Commands.hasPermission(level)}. */
    public static Predicate<CommandSourceStack> hasPermission(int level) {
        return source -> source.hasPermission(level);
    }
}
