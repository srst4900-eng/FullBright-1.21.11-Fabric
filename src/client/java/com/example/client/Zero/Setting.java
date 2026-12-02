package com.example.client.zero;

public class Setting {
	public enum Type { BOOL, NUMBER, MODE, HEADER }

	public final String name;
	public final Type type;
	public boolean on;
	public double num, min, max, step = 1;
	public String[] options;
	public int index;
	public String unit = "";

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

	public static Setting ofHeader(String name) {
		return new Setting(name, Type.HEADER);
	}

	public Setting unit(String u) {
		this.unit = u;
		return this;
	}

	public void setFraction(double f) {
		double raw = min + Math.max(0.0, Math.min(1.0, f)) * (max - min);
		double snapped = min + Math.round((raw - min) / step) * step;
		num = Math.max(min, Math.min(max, Math.round(snapped * 1000.0) / 1000.0));
	}

	public double fraction() {
		return max == min ? 0.0 : (num - min) / (max - min);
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

	public String valueText() {
		if (type == Type.BOOL) return on ? "ON" : "OFF";
		if (type == Type.MODE) return mode();
		String v = (num == Math.rint(num)) ? String.valueOf((int) num) : String.format("%.2f", num);
		return v + unit;
	}

	public String label() {
		return name + ": " + valueText();
	}
	}
