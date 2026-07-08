package com.screenshotmode.util;

import com.screenshotmode.model.MatchMode;

import java.util.regex.Pattern;

public final class RegexUtil {

    private RegexUtil() {}

    private static final String SPECIALS = "-/\\^$*+?.()|[]{}";

    public static String escapeRegex(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (SPECIALS.indexOf(c) >= 0) {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.toString();
    }

    public static String resolvePattern(String pattern, MatchMode matchMode) {
        return matchMode == MatchMode.STRING ? escapeRegex(pattern) : pattern;
    }

    public static Pattern compileSafe(String pattern) {
        try {
            return Pattern.compile(pattern);
        } catch (Exception ex) {
            return null;
        }
    }

    public static int countCaptureGroups(String pattern) {
        int count = 0;
        boolean inCharClass = false;
        boolean escaped = false;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\') {
                escaped = true;
                continue;
            }
            if (c == '[') {
                inCharClass = true;
                continue;
            }
            if (c == ']' && inCharClass) {
                inCharClass = false;
                continue;
            }
            if (inCharClass) {
                continue;
            }
            if (c == '(' && i + 1 < pattern.length()) {
                char next = pattern.charAt(i + 1);
                if (next != '?') {
                    count++;
                } else if (i + 3 < pattern.length()
                        && pattern.charAt(i + 2) == '<'
                        && pattern.charAt(i + 3) != '='
                        && pattern.charAt(i + 3) != '!') {
                    count++;
                }
            }
        }
        return count;
    }
}
