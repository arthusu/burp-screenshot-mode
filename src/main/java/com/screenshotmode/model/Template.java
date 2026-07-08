package com.screenshotmode.model;

import java.util.UUID;

public final class Template {
    private String id;
    private String name;
    private Settings settings;

    public Template() {
        this.id = UUID.randomUUID().toString();
        this.name = "Default";
        this.settings = Settings.defaults();
    }

    public Template(String id, String name, Settings settings) {
        this.id = id;
        this.name = name;
        this.settings = settings;
    }

    public String id() { return id; }
    public String name() { return name; }
    public Settings settings() { return settings; }

    public void setName(String name) { this.name = name; }
    public void setSettings(Settings settings) { this.settings = settings; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Template t)) return false;
        return id != null && id.equals(t.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Override
    public String toString() {
        return name;
    }
}
