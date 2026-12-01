package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = List.of(
        new AutoTotem(),
        new FastPlace(),
        new NoJumpDelay()
    );

    private ModuleManager() {}

    public static List<Module> all() { return MODULES; }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        for (Module m : MODULES) {
            if (m.isEnabled()) m.onTick(mc);
        }
    }
}
