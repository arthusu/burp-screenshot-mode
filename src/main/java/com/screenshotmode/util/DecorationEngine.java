package com.screenshotmode.util;

import com.screenshotmode.model.RedactionRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DecorationEngine {

    private DecorationEngine() {}

    public enum Kind {
        REDACT_BLUR,
        REDACT_OPAQUE,
        REDACT_REPLACE
    }

    public static final class Range {
        public final int from;
        public final int to;
        public final Kind kind;
        public final String color;
        public final String replacementText;
        public final int order;

        public Range(int from, int to, Kind kind, String color, String replacementText, int order) {
            this.from = from;
            this.to = to;
            this.kind = kind;
            this.color = color;
            this.replacementText = replacementText;
            this.order = order;
        }
    }

    private static final class Match {
        final int from;
        final int to;
        final List<int[]> groups;

        Match(int from, int to, List<int[]> groups) {
            this.from = from;
            this.to = to;
            this.groups = groups;
        }
    }

    private static List<Match> findMatches(String text, String rawPattern) {
        List<Match> out = new ArrayList<>();
        if (rawPattern == null || rawPattern.isEmpty()) return out;

        Pattern pattern = RegexUtil.compileSafe(rawPattern);
        if (pattern == null) return out;

        Matcher m = pattern.matcher(text);
        int safety = 0;
        while (m.find()) {
            int start = m.start();
            int end = m.end();
            if (end > start) {
                List<int[]> groups = new ArrayList<>();
                int gc = m.groupCount();
                for (int i = 1; i <= gc; i++) {
                    if (m.group(i) != null) {
                        int gs = m.start(i);
                        int ge = m.end(i);
                        if (gs >= 0 && ge >= gs) {
                            groups.add(new int[]{gs, ge, i});
                        }
                    }
                }
                out.add(new Match(start, end, groups));
            }
            if (m.end() == m.start()) {
                if (m.end() >= text.length()) break;
                m.region(m.end() + 1, text.length());
            }
            if (++safety > 100_000) break;
        }
        return out;
    }

    private static List<int[]> getRedactionRanges(Match match, boolean useCaptureGroups,
                                                  List<Integer> selectedGroups) {
        List<int[]> result = new ArrayList<>();
        if (!useCaptureGroups || match.groups.isEmpty()) {
            result.add(new int[]{match.from, match.to});
            return result;
        }
        for (int[] g : match.groups) {
            if (selectedGroups.contains(g[2])) {
                result.add(new int[]{g[0], g[1]});
            }
        }
        return result;
    }

    public static List<Range> compute(String text, List<RedactionRule> redactions) {
        List<Range> result = new ArrayList<>();
        int order = 0;

        for (RedactionRule rule : redactions) {
            String pattern = RegexUtil.resolvePattern(rule.regex(), rule.matchMode());
            List<Match> matches = findMatches(text, pattern);
            Kind kind = switch (rule.mode()) {
                case BLUR -> Kind.REDACT_BLUR;
                case OPAQUE -> Kind.REDACT_OPAQUE;
                case REPLACE -> Kind.REDACT_REPLACE;
            };
            String color = rule.mode() == RedactionRule.Mode.OPAQUE ? rule.color() : null;
            String replacement = rule.mode() == RedactionRule.Mode.REPLACE ? rule.replacementText() : null;
            for (Match match : matches) {
                List<int[]> ranges = getRedactionRanges(match, rule.useCaptureGroups(), rule.selectedGroups());
                for (int[] r : ranges) {
                    result.add(new Range(r[0], r[1], kind, color, replacement, order++));
                }
            }
        }

        Collections.sort(result, (a, b) -> {
            int c = Integer.compare(a.from, b.from);
            if (c != 0) return c;
            c = Integer.compare(a.to, b.to);
            if (c != 0) return c;
            return Integer.compare(a.order, b.order);
        });
        return result;
    }
}
