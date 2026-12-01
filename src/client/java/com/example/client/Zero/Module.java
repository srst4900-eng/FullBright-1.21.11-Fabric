package com.example.client.zero;

import net.minecraft.client.Minecraft;

public class Module {
	public final String name;
	public final Category category;
	private boolean enabled;

	public Module(String name, Category category) {
		this.name = name;
		this.category = category;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean value) {
		if (value == enabled) return;
		enabled = value;
		if (enabled) onEnable(); else onDisable();
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public void onEnable() {}

	public void onDisable() {}

	public void onTick(Minecraft mc) {}
}
