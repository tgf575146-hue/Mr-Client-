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
        new Combat.Hitbox(),
        new Combat.AntiKnockback(),
        new Combat.Criticals(),
        new Combat.Blink(),
        new Aura.CrystalAura(),
        new Aura.AnchorAura(),
        new Aura.AirPlace(),
        new Aura.AutoMace(),
        new Pvp.TargetStrafe(),
        new Pvp.AutoObsidian(),
        new Pvp.MaceAura(),
        new Pvp.AutoWeb(),
        new Moves.Sprint(),
        new Moves.Speed(),
        new Moves.Bhop(),
        new Moves.Fly(),
        new Moves.Jetpack(),
        new Moves.HighJump(),
        new Moves.Step(),
        new Moves.Spider(),
        new Moves.Jesus(),
        new Moves.NoFall(),
        new Moves.AutoWalk(),
        new Moves.Glide(),
        new Moves.AirJump(),
        new Moves.SafeWalk(),
        new Moves.Sneak(),
        new Moves.InventoryMove(),
        new Misc.FullBright(),
        new Misc.Zoom(),
        new Misc.AutoRespawn(),
        new Misc.AutoEat(),
        new Misc.AutoTool(),
        new Misc.AutoFish(),
        new Misc.AutoArmor(),
        new Misc.ChestStealer(),
        new Misc.Nuker(),
        new Misc.Spammer(),
        new Misc.AntiAfk(),
        new Attack.KillAura(),
        new Attack.TriggerBot(),
        new Attack.AutoClicker(),
        new More.MaceReach(),
        new More.MaceCriticals(),
        new More.TargetHud(),
        new More.AntiMiss(),
        new Visuals.Esp(),
        new Visuals.PlayerEsp(),
        new Visuals.ItemEsp(),
        new Extra.Timer(),
        new Extra.Scaffold(),
        new Extra.AntiAim(),
        new AutoTotem(),
        new FastPlace(),
        new NoJumpDelay(),
        new Assist.AimAssist(),
        new Assist.ShieldBreaker(),
        new Hud.PotionHud(),
        new Hud.Waypoints(),
        new Hud.FpsPing(),
        new Hud.Coords(),
        new Hud.Cps(),
        new Hud.Keystrokes(),
        new Hud.ArmorHud(),
        new Hud.Combo()
    );

    private static final Path CONFIG =
        FabricLoader.getInstance().getConfigDir().resolve("mrclient.properties");

    private ModuleManager() {}

    public static List<Module> all() { return MODULES; }

    public static <T extends Module> T get(Class<T> cls) {
        for (Module m : MODULES) {
            if (cls.isInstance(m)) return cls.cast(m);
        }
        return null;
    }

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
        } catch (IOException e) {
            return;
        }
        for (Module m : MODULES) {
            m.setEnabled(Boolean.parseBoolean(p.getProperty(m.getName() + ".enabled", "false")));
            try {
                m.setKey(Integer.parseInt(p.getProperty(m.getName() + ".key", "-1")));
            } catch (NumberFormatException ignored) {}
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Module m : MODULES) {
            p.setProperty(m.getName() + ".enabled", String.valueOf(m.isEnabled()));
            p.setProperty(m.getName() + ".key", String.valueOf(m.getKey()));
        }
        try (OutputStream out = Files.newOutputStream(CONFIG)) {
            p.store(out, "Mr Boouss Client");
        } catch (IOException ignored) {}
    }
}
