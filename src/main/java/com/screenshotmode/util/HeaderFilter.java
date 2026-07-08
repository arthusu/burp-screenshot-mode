package com.screenshotmode.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class HeaderFilter {

    private HeaderFilter() {}

    /**
     * Mirrors Caido's filterHeaders():
     *   - rules starting with '!' are an allowlist (always show)
     *   - other rules are a denylist (hide)
     *   - everything matched by name (case-insensitive)
     *   - body (after first blank line) untouched
     */
    public static String filterHeaders(String raw, List<String> headerRules) {
        if (raw == null || raw.isEmpty() || headerRules == null || headerRules.isEmpty()) {
            return raw == null ? "" : raw;
        }

        Set<String> hideSet = new HashSet<>();
        Set<String> showSet = new HashSet<>();
        for (String rule : headerRules) {
            if (rule == null || rule.isEmpty()) continue;
            if (rule.startsWith("!")) {
                showSet.add(rule.substring(1).toLowerCase(Locale.ROOT));
            } else {
                hideSet.add(rule.toLowerCase(Locale.ROOT));
            }
        }

        String[] lines = raw.split("\r\n", -1);
        List<String> out = new ArrayList<>(lines.length);
        boolean inBody = false;
        for (String line : lines) {
            if (inBody) {
                out.add(line);
                continue;
            }
            if (line.isEmpty()) {
                inBody = true;
                out.add(line);
                continue;
            }
            int colon = line.indexOf(':');
            if (colon > 0) {
                String name = line.substring(0, colon).toLowerCase(Locale.ROOT);
                if (showSet.contains(name)) {
                    out.add(line);
                } else if (!hideSet.contains(name)) {
                    out.add(line);
                }
            } else {
                out.add(line);
            }
        }
        return String.join("\r\n", out);
    }
}
