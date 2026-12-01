package dev.mj.client.module;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public final class ModuleManager {
    private static final List<Module> MODULES = List.of(
        new AutoTotem(),
        new FastPlace(),
        new NoJumpDelay()
    );

    private static final Path CONFIG =
        FabricLoader.getInstance().getConfigDir().resolve("mrclient.properties");

    private ModuleManager() {}

    public static List<Module> all() { return MODULES; }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        long window = mc.getWindow().getHandle();
        boolean free = mc.currentScreen == null;
        for (Module m : MODULES) {
            int k = m.getKey();
            if (k >= 0) {
                boolean down = GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
                if (down && !m.wasDown && free) m.toggle();
                m.wasDown = down;
            }
            if (m.isEnabled()) m.onTick(mc);
        }
    }

    public static void load() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG)) {
            p.load(in);
        } catc
