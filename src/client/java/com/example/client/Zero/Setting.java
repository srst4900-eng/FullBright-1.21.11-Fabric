package com.example.client.zero;

public class Setting {
	public enum Type { BOOL, NUMBER, MODE }

	public final String name;
	public final Type type;
	public boolean on;
	public double num, min, max, step;
	public String[] options;
	public int index;

	private Setting(String name, Type type) {
		this.name = name;
		this.type = type;
	}

	public static Setting ofBool(String name, boolean def) {
		Setting s = new Setting(name, Type.BOOL);
		s.on = def;
		return s;
	}

	public static Setting ofNum(String name, double def, double min, double max, double step) {
		Setting s = new Setting(name, Type.NUMBER);
		s.num = def;
		s.min = min;
		s.max = max;
		s.step = step;
		return s;
	}

	public static Setting ofMode(String name, String... options) {
		Setting s = new Setting(name, Type.MODE);
		s.options = options;
		return s;
	}

	public void inc() {
		num = Math.min(max, Math.round((num + step) * 1000.0) / 1000.0);
	}

	public void dec() {
		num = Math.max(min, Math.round((num - step) * 1000.0) / 1000.0);
	}

	public void next() {
		index = (index + 1) % options.length;
	}

	public String mode() {
		return options[index];
	}

	public String label() {
		switch (type) {
			case BOOL: return name + ": " + (on ? "ON" : "OFF");
			case MODE: return name + ": " + mode();
			default:
				String v = (num == Math.rint(num)) ? String.valueOf((int) num) : String.format("%.2f", num);
				return name + " " + v;
		}
	}
			}
