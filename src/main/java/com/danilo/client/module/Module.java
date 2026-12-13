package com.danilo.client.module;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String id, name, category;
    public final boolean defEnabled;
    public boolean enabled;
    public final List<Setting> settings = new ArrayList<>();

    public Module(String id, String name, String category, boolean enabled) {
        this.id = id; this.name = name; this.category = category;
        this.enabled = enabled; this.defEnabled = enabled;
    }

    public Module add(Setting s) { settings.add(s); return this; }

    public Setting get(String key) {
        for (Setting s : settings) if (s.key.equals(key)) return s;
        throw new IllegalArgumentException("Setting nao existe: " + key);
    }

    public float f(String key) { return get(key).f(); }
    public boolean b(String key) { return get(key).b(); }
    public int i(String key) { return get(key).i(); }

    public void reset() {
        enabled = defEnabled;
        for (Setting s : settings) s.value = s.def;
    }
}
