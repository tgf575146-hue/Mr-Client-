package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;

public abstract class Module {
    private final String name;
    private boolean enabled;
    private int key = -1;
    boolean wasDown;

    protected Module(String name) { this.name = name; }

    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean value) {
        boolean was = enabled;
        enabled = value;
        if (was && !value) onDisable();
    }

    public void toggle() { setEnabled(!enabled); }
    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; }

    public void onTick(MinecraftClient mc) {}
    protected void onDisable() {}
}
