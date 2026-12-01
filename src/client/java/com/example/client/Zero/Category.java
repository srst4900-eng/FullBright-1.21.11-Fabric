package com.example.client.zero;

public enum Category {
	COMBAT("Combat"), RENDER("Render"), PLAYER("Player"), CONFIG("Config"), MISC("Misc");

	public final String label;

	Category(String label) {
		this.label = label;
	}
}
