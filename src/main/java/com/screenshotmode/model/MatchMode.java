package com.screenshotmode.model;

public enum MatchMode {
    REGEX("regex"),
    STRING("string");

    private final String id;

    MatchMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static MatchMode fromId(String id) {
        for (MatchMode m : values()) {
            if (m.id.equals(id)) return m;
        }
        return REGEX;
    }
}
