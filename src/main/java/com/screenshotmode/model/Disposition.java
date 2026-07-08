package com.screenshotmode.model;

public enum Disposition {
    HORIZONTAL("horizontal"),
    VERTICAL("vertical");

    private final String id;

    Disposition(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Disposition fromId(String id) {
        for (Disposition d : values()) {
            if (d.id.equals(id)) return d;
        }
        return HORIZONTAL;
    }
}
