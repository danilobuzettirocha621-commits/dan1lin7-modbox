package com.danilo.client.module;

import java.util.Locale;

public class Setting {
    public final String key, name;
    public final boolean bool;
    public final double min, max, step;
    public double value;
    public final double def;
    public boolean hidden;
    public String[] labels;

    private Setting(String key, String name, boolean bool, double def, double min, double max, double step) {
        this.key = key; this.name = name; this.bool = bool;
        this.value = def; this.def = def; this.min = min; this.max = max; this.step = step;
    }

    public static Setting bool(String key, String name, boolean def) {
        return new Setting(key, name, true, def ? 1 : 0, 0, 1, 1);
    }

    public static Setting num(String key, String name, double def, double min, double max, double step) {
        return new Setting(key, name, false, def, min, max, step);
    }

    public Setting labels(String... l) { this.labels = l; return this; }
    public Setting hide() { this.hidden = true; return this; }

    public boolean b() { return value > 0.5; }
    public float f() { return (float) value; }
    public int i() { return (int) Math.round(value); }

    public void set(double v) {
        if (bool) { value = v > 0.5 ? 1 : 0; return; }
        v = Math.max(min, Math.min(max, v));
        if (step > 0) v = Math.round((v - min) / step) * step + min;
        value = Math.max(min, Math.min(max, v));
    }

    public String display() {
        if (bool) return b() ? "ON" : "OFF";
        if (labels != null) {
            int idx = Math.max(0, Math.min(labels.length - 1, i()));
            return labels[idx];
        }
        return step >= 1 ? String.valueOf(i()) : String.format(Locale.ROOT, "%.2f", value);
    }
}
