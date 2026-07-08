package com.screenshotmode.model;

public enum RuleTarget {
    REQUEST("request"),
    RESPONSE("response");

    private final String id;

    RuleTarget(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static RuleTarget fromId(String id) {
        for (RuleTarget t : values()) {
            if (t.id.equals(id)) return t;
        }
        return REQUEST;
    }
}
