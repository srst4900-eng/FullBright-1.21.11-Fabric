package com.example.client.zero;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public class Module {
	public final String name;
	public final Category category;
	public final List<Setting> settings = new ArrayList<>();
	private boolean enabled;

	public Module(String name, Category category) {
		this.name = name;
		this.category = category;
	}

	protected Setting addBool(String n, boolean def) {
		Setting s = Setting.ofBool(n, def);
		settings.add(s);
		return s;
	}

	protected Setting addNum(String n, double def, double min, double max, double step) {
		Setting s = Setting.ofNum(n, def, min, max, step);
		settings.add(s);
		return s;
	}

	protected Setting addMode(String n, String... options) {
		Setting s = Setting.ofMode(n, options);
		settings.add(s);
		return s;
	}

	protected Setting addHeader(String n) {
		Setting s = Setting.ofHeader(n);
		settings.add(s);
		return s;
	}

	public String description() {
		return Description.get(name);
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

	/** Runs at the END of every tick (your main client class calls this). */
	public void onTick(Minecraft mc) {}

	public void onPreTick(Minecraft mc) {}

	/**
	 * Runs at the START of every tick, before the game handles your mouse clicks.
	 * ModuleManager calls it, so modules that cancel or change clicks use this.
	 */
	public void onClick(Minecraft mc) {}
}
