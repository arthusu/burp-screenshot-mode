package com.screenshotmode.model;

public enum HeaderHideTarget {
    BOTH("both"),
    REQUEST("request"),
    RESPONSE("response");

    private final String id;

    HeaderHideTarget(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
