package com.screenshotmode.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class RedactionRule {

    public enum Mode {
        BLUR("blur"),
        OPAQUE("opaque"),
        REPLACE("replace");

        private final String id;

        Mode(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Mode fromId(String id) {
            for (Mode m : values()) {
                if (m.id.equals(id)) return m;
            }
            return BLUR;
        }
    }

    private String id;
    private String regex;
    private RuleTarget target;
    private boolean useCaptureGroups;
    private List<Integer> selectedGroups;
    private MatchMode matchMode;
    private Mode mode;
    private String color;            // OPAQUE
    private String replacementText;  // REPLACE

    public RedactionRule() {
        this.id = UUID.randomUUID().toString();
        this.regex = "";
        this.target = RuleTarget.REQUEST;
        this.useCaptureGroups = false;
        this.selectedGroups = new ArrayList<>();
        this.matchMode = MatchMode.REGEX;
        this.mode = Mode.BLUR;
        this.color = "#000000";
        this.replacementText = "[REDACTED]";
    }

    public RedactionRule(String id, String regex, RuleTarget target, boolean useCaptureGroups,
                         List<Integer> selectedGroups, MatchMode matchMode, Mode mode,
                         String color, String replacementText) {
        this.id = id;
        this.regex = regex;
        this.target = target;
        this.useCaptureGroups = useCaptureGroups;
        this.selectedGroups = new ArrayList<>(selectedGroups);
        this.matchMode = matchMode;
        this.mode = mode;
        this.color = color;
        this.replacementText = replacementText;
    }

    public RedactionRule copy() {
        return new RedactionRule(id, regex, target, useCaptureGroups,
                new ArrayList<>(selectedGroups), matchMode, mode, color, replacementText);
    }

    public String id() { return id; }
    public String regex() { return regex; }
    public RuleTarget target() { return target; }
    public boolean useCaptureGroups() { return useCaptureGroups; }
    public List<Integer> selectedGroups() { return selectedGroups; }
    public MatchMode matchMode() { return matchMode; }
    public Mode mode() { return mode; }
    public String color() { return color; }
    public String replacementText() { return replacementText; }

    public void setRegex(String regex) { this.regex = regex; }
    public void setTarget(RuleTarget target) { this.target = target; }
    public void setUseCaptureGroups(boolean useCaptureGroups) { this.useCaptureGroups = useCaptureGroups; }
    public void setSelectedGroups(List<Integer> selectedGroups) {
        this.selectedGroups = new ArrayList<>(selectedGroups);
    }
    public void setMatchMode(MatchMode matchMode) { this.matchMode = matchMode; }
    public void setMode(Mode mode) { this.mode = mode; }
    public void setColor(String color) { this.color = color; }
    public void setReplacementText(String replacementText) { this.replacementText = replacementText; }
}
