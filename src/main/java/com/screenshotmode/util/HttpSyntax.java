package com.screenshotmode.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lightweight syntax tokenizer for raw HTTP request/response strings.
 * Produces a sorted, non-overlapping list of token ranges that the renderer
 * can colorize.
 */
public final class HttpSyntax {

    private HttpSyntax() {}

    public enum Token {
        METHOD,
        PATH,
        VERSION,
        STATUS_2XX,
        STATUS_3XX,
        STATUS_4XX,
        STATUS_5XX,
        STATUS_OTHER,
        REASON,
        HEADER_NAME,
        HEADER_VALUE,
        BODY_KEY,
        BODY_STRING,
        BODY_NUMBER,
        BODY_BOOL,
        DEFAULT
    }

    public static final class Range {
        public final int from;
        public final int to;
        public final Token token;

        public Range(int from, int to, Token token) {
            this.from = from;
            this.to = to;
            this.token = token;
        }
    }

    public static List<Range> tokenize(String text) {
        List<Range> ranges = new ArrayList<>();
        if (text == null || text.isEmpty()) return ranges;

        // Find header/body boundary (first CRLF CRLF or LF LF)
        int bodyStart = -1;
        int sep4 = text.indexOf("\r\n\r\n");
        int sep2 = text.indexOf("\n\n");
        if (sep4 >= 0 && (sep2 < 0 || sep4 < sep2)) {
            bodyStart = sep4 + 4;
        } else if (sep2 >= 0) {
            bodyStart = sep2 + 2;
        }
        int headerEnd = bodyStart < 0 ? text.length() : bodyStart;

        // First line: request or status line
        int firstNewline = text.indexOf('\n', 0);
        if (firstNewline < 0) firstNewline = text.length();
        int firstLineEnd = firstNewline > 0 && text.charAt(firstNewline - 1) == '\r'
                ? firstNewline - 1 : firstNewline;
        String firstLine = text.substring(0, firstLineEnd);
        tokenizeFirstLine(firstLine, 0, ranges);

        // Headers between firstLine and headerEnd
        int headerStart = firstNewline + 1;
        if (headerStart < headerEnd) {
            tokenizeHeaders(text, headerStart, headerEnd, ranges);
        }

        // Body
        if (bodyStart > 0 && bodyStart < text.length()) {
            tokenizeBody(text, bodyStart, text.length(), ranges);
        }

        Collections.sort(ranges, (a, b) -> {
            int c = Integer.compare(a.from, b.from);
            if (c != 0) return c;
            return Integer.compare(a.to, b.to);
        });
        return ranges;
    }

    private static void tokenizeFirstLine(String line, int offset, List<Range> out) {
        if (line.isEmpty()) return;

        // Detect "HTTP/x.x STATUS REASON" → response
        if (line.startsWith("HTTP/")) {
            int sp1 = line.indexOf(' ');
            if (sp1 < 0) {
                out.add(new Range(offset, offset + line.length(), Token.VERSION));
                return;
            }
            out.add(new Range(offset, offset + sp1, Token.VERSION));
            int sp2 = line.indexOf(' ', sp1 + 1);
            int statusEnd = sp2 > 0 ? sp2 : line.length();
            String statusStr = line.substring(sp1 + 1, statusEnd).trim();
            Token statusToken = statusToken(statusStr);
            out.add(new Range(offset + sp1 + 1, offset + statusEnd, statusToken));
            if (sp2 > 0 && sp2 + 1 < line.length()) {
                out.add(new Range(offset + sp2 + 1, offset + line.length(), Token.REASON));
            }
            return;
        }

        // Request line: METHOD SP PATH SP VERSION
        int sp1 = line.indexOf(' ');
        if (sp1 < 0) {
            out.add(new Range(offset, offset + line.length(), Token.METHOD));
            return;
        }
        out.add(new Range(offset, offset + sp1, Token.METHOD));
        int sp2 = line.indexOf(' ', sp1 + 1);
        if (sp2 < 0) {
            out.add(new Range(offset + sp1 + 1, offset + line.length(), Token.PATH));
            return;
        }
        out.add(new Range(offset + sp1 + 1, offset + sp2, Token.PATH));
        out.add(new Range(offset + sp2 + 1, offset + line.length(), Token.VERSION));
    }

    private static Token statusToken(String s) {
        if (s.length() < 3) return Token.STATUS_OTHER;
        char c = s.charAt(0);
        return switch (c) {
            case '2' -> Token.STATUS_2XX;
            case '3' -> Token.STATUS_3XX;
            case '4' -> Token.STATUS_4XX;
            case '5' -> Token.STATUS_5XX;
            default -> Token.STATUS_OTHER;
        };
    }

    private static void tokenizeHeaders(String text, int from, int to, List<Range> out) {
        int cursor = from;
        while (cursor < to) {
            int lineEnd = text.indexOf('\n', cursor);
            if (lineEnd < 0 || lineEnd > to) lineEnd = to;
            int trimEnd = lineEnd > cursor && lineEnd > 0 && text.charAt(lineEnd - 1) == '\r'
                    ? lineEnd - 1 : lineEnd;
            String line = text.substring(cursor, trimEnd);
            if (!line.isEmpty()) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    out.add(new Range(cursor, cursor + colon, Token.HEADER_NAME));
                    int valStart = colon + 1;
                    while (valStart < line.length() && Character.isWhitespace(line.charAt(valStart))) {
                        valStart++;
                    }
                    if (valStart < line.length()) {
                        out.add(new Range(cursor + valStart, cursor + line.length(), Token.HEADER_VALUE));
                    }
                }
            }
            cursor = lineEnd + 1;
        }
    }

    private static void tokenizeBody(String text, int from, int to, List<Range> out) {
        // Quick JSON detection: first non-whitespace char must be { or [
        int i = from;
        while (i < to && Character.isWhitespace(text.charAt(i))) i++;
        if (i >= to) return;
        char c = text.charAt(i);
        if (c != '{' && c != '[') return;
        tokenizeJson(text, from, to, out);
    }

    private static void tokenizeJson(String text, int from, int to, List<Range> out) {
        int i = from;
        boolean afterKey = false; // false = string is value; true = string is key
        // Heuristic: a string is a key if it's followed (after spaces) by ':' inside an object
        // We'll track whether the next colon belongs to a key candidate.
        while (i < to) {
            char ch = text.charAt(i);
            if (ch == '"') {
                int start = i;
                i++;
                while (i < to) {
                    char cc = text.charAt(i);
                    if (cc == '\\' && i + 1 < to) {
                        i += 2;
                        continue;
                    }
                    if (cc == '"') break;
                    i++;
                }
                int end = Math.min(i + 1, to);
                // Look ahead to see if next non-whitespace is ':'
                int j = end;
                while (j < to && Character.isWhitespace(text.charAt(j))) j++;
                boolean isKey = j < to && text.charAt(j) == ':';
                out.add(new Range(start, end, isKey ? Token.BODY_KEY : Token.BODY_STRING));
                i = end;
                continue;
            }
            if (ch == 't' && i + 3 < to && text.regionMatches(i, "true", 0, 4)) {
                out.add(new Range(i, i + 4, Token.BODY_BOOL));
                i += 4;
                continue;
            }
            if (ch == 'f' && i + 4 < to && text.regionMatches(i, "false", 0, 5)) {
                out.add(new Range(i, i + 5, Token.BODY_BOOL));
                i += 5;
                continue;
            }
            if (ch == 'n' && i + 3 < to && text.regionMatches(i, "null", 0, 4)) {
                out.add(new Range(i, i + 4, Token.BODY_BOOL));
                i += 4;
                continue;
            }
            if (ch == '-' || (ch >= '0' && ch <= '9')) {
                int start = i;
                if (ch == '-') i++;
                while (i < to && Character.isDigit(text.charAt(i))) i++;
                if (i < to && text.charAt(i) == '.') {
                    i++;
                    while (i < to && Character.isDigit(text.charAt(i))) i++;
                }
                if (i < to && (text.charAt(i) == 'e' || text.charAt(i) == 'E')) {
                    i++;
                    if (i < to && (text.charAt(i) == '+' || text.charAt(i) == '-')) i++;
                    while (i < to && Character.isDigit(text.charAt(i))) i++;
                }
                if (i > start + (ch == '-' ? 1 : 0)) {
                    out.add(new Range(start, i, Token.BODY_NUMBER));
                }
                continue;
            }
            i++;
        }
    }

    /**
     * Returns the token covering offset, or DEFAULT if none.
     * Assumes ranges are sorted by from ascending.
     */
    public static Token tokenAt(List<Range> ranges, int offset) {
        // Linear scan is fine for short fragments — caller can use binary search if needed
        for (Range r : ranges) {
            if (r.from <= offset && offset < r.to) return r.token;
            if (r.from > offset) break;
        }
        return Token.DEFAULT;
    }

    /**
     * Next syntax boundary at or after offset (used to chunk styled emit).
     * Returns Integer.MAX_VALUE if none.
     */
    public static int nextBoundary(List<Range> ranges, int offset) {
        // Find next boundary: either the start of a range after offset or
        // the end of a range that contains offset
        int next = Integer.MAX_VALUE;
        for (Range r : ranges) {
            if (r.from <= offset && offset < r.to) {
                next = Math.min(next, r.to);
            } else if (r.from > offset) {
                next = Math.min(next, r.from);
                break;
            }
        }
        return next;
    }
}
