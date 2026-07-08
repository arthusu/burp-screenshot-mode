package com.screenshotmode.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.ui.editor.EditorOptions;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;
import com.screenshotmode.model.Disposition;
import com.screenshotmode.model.RedactionRule;
import com.screenshotmode.model.RuleTarget;
import com.screenshotmode.model.Settings;
import com.screenshotmode.model.WidthSetting;
import com.screenshotmode.util.DecorationEngine;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/**
 * Main display area. Uses Burp's native {@link HttpRequestEditor} /
 * {@link HttpResponseEditor} so the user gets pretty/raw/hex tabs, native
 * search, and theme-aware rendering. Rules from the sidebar are folded into
 * the bytes before they reach the editor:
 *   - Hidden headers   → withRemovedHeader(...)
 *   - REPLACE redact   → matched span swapped for the rule's replacement text
 *   - BLUR redact      → matched span swapped for '*' of the same length
 *   - OPAQUE redact    → matched span swapped for '█' of the same length
 *   - Highlights       → OR-joined regex passed to setSearchExpression() so
 *                        Burp's native search highlighter colours every match
 *                        (single colour — Burp doesn't expose per-rule colours).
 */
public final class ContentPanel extends JPanel {

    private final JPanel inner;
    private final JPanel widthWrapper;
    private final UrlHeader urlHeader;
    private final JSplitPane split;
    private final HttpRequestEditor requestEditor;
    private final HttpResponseEditor responseEditor;
    private final JLabel footer;

    private Settings settings;
    private HttpRequest originalRequest;
    private HttpResponse originalResponse;

    public ContentPanel(MontoyaApi api, String url, String sni, Settings initialSettings) {
        super(new BorderLayout());
        setBackground(UiColors.SURFACE_900);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        this.settings = initialSettings;
        this.urlHeader = new UrlHeader(url == null ? "" : url, sni);

        this.requestEditor = api.userInterface().createHttpRequestEditor(
                EditorOptions.READ_ONLY, EditorOptions.WRAP_LINES);
        this.responseEditor = api.userInterface().createHttpResponseEditor(
                EditorOptions.READ_ONLY, EditorOptions.WRAP_LINES);

        Component reqUi = requestEditor.uiComponent();
        Component resUi = responseEditor.uiComponent();

        split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, reqUi, resUi);
        split.setBorder(null);
        split.setBackground(UiColors.SURFACE_900);
        split.setDividerSize(6);
        split.setResizeWeight(0.5);

        footer = new JLabel(" ");
        footer.setOpaque(true);
        footer.setBackground(UiColors.SURFACE_800);
        footer.setForeground(UiColors.SURFACE_400);
        footer.setFont(footer.getFont().deriveFont(Font.PLAIN, 11f));
        footer.setBorder(BorderFactory.createEmptyBorder(2, 12, 2, 12));

        inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setBackground(UiColors.SURFACE_900);
        inner.setBorder(BorderFactory.createLineBorder(UiColors.SURFACE_600));
        urlHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        ((JComponent) reqUi).setAlignmentX(Component.LEFT_ALIGNMENT);
        ((JComponent) resUi).setAlignmentX(Component.LEFT_ALIGNMENT);
        split.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        inner.add(urlHeader);
        inner.add(split);
        inner.add(footer);

        // Wrap `inner` in a horizontal box with glues on both sides so
        // BoxLayout honors inner.setMaximumSize() — that's how Content Width
        // (FULL / Pixel / A4 / Letter) actually constrains the rendered area.
        widthWrapper = new JPanel();
        widthWrapper.setLayout(new BoxLayout(widthWrapper, BoxLayout.X_AXIS));
        widthWrapper.setBackground(UiColors.SURFACE_900);
        widthWrapper.add(Box.createHorizontalGlue());
        widthWrapper.add(inner);
        widthWrapper.add(Box.createHorizontalGlue());

        add(widthWrapper, BorderLayout.CENTER);
        applyDisposition();
        applyWidth();
    }

    public void setSettings(Settings settings) {
        this.settings = settings;
        applyDisposition();
        applyWidth();
        refresh();
    }

    public void setMessages(HttpRequest request, HttpResponse response) {
        this.originalRequest = request;
        this.originalResponse = response;
        refresh();
    }

    public void setFooter(int bytes, long ms) {
        footer.setText(String.format("%,d bytes  |  %d ms", bytes, ms));
    }

    public void clearFooter() {
        footer.setText(" ");
    }

    public JPanel captureRoot() {
        return inner;
    }

    // -- transformations -------------------------------------------------------

    private void refresh() {
        if (settings == null) return;

        if (originalRequest != null) {
            HttpRequest mod = applyHidesToRequest(originalRequest);
            String raw = mod.toString();
            String transformed = applyTransformations(raw, RuleTarget.REQUEST);
            HttpService svc = mod.httpService();
            HttpRequest finalReq = svc != null
                    ? HttpRequest.httpRequest(svc, transformed)
                    : HttpRequest.httpRequest(transformed);
            requestEditor.setRequest(finalReq);
        }

        if (originalResponse != null) {
            HttpResponse mod = applyHidesToResponse(originalResponse);
            String raw = mod.toString();
            String transformed = applyTransformations(raw, RuleTarget.RESPONSE);
            responseEditor.setResponse(HttpResponse.httpResponse(transformed));
        }
    }

    private HttpRequest applyHidesToRequest(HttpRequest req) {
        List<String> names = new ArrayList<>(settings.headersToHide().both());
        names.addAll(settings.headersToHide().request());
        return removeHeadersFiltered(req, names);
    }

    private HttpResponse applyHidesToResponse(HttpResponse res) {
        List<String> names = new ArrayList<>(settings.headersToHide().both());
        names.addAll(settings.headersToHide().response());
        return removeHeadersFiltered(res, names);
    }

    /**
     * Honors HeaderFilter rule semantics: a leading "!" pins a header (always
     * keep), otherwise the header is removed. Case-insensitive comparison.
     */
    private static HttpRequest removeHeadersFiltered(HttpRequest req, List<String> names) {
        HttpRequest out = req;
        for (String name : effectiveRemovals(req.headers(), names)) {
            out = out.withRemovedHeader(name);
        }
        return out;
    }

    private static HttpResponse removeHeadersFiltered(HttpResponse res, List<String> names) {
        HttpResponse out = res;
        for (String name : effectiveRemovals(res.headers(), names)) {
            out = out.withRemovedHeader(name);
        }
        return out;
    }

    private static List<String> effectiveRemovals(List<? extends burp.api.montoya.http.message.HttpHeader> hdrs,
                                                  List<String> rules) {
        // Build pin set
        List<String> pinned = new ArrayList<>();
        List<String> remove = new ArrayList<>();
        for (String raw : rules) {
            String r = raw == null ? "" : raw.trim();
            if (r.isEmpty()) continue;
            if (r.startsWith("!")) {
                pinned.add(r.substring(1).trim().toLowerCase());
            } else {
                remove.add(r.toLowerCase());
            }
        }
        List<String> toRemove = new ArrayList<>();
        for (var h : hdrs) {
            String name = h.name();
            String lc = name.toLowerCase();
            if (pinned.contains(lc)) continue;
            if (remove.contains(lc)) toRemove.add(name);
        }
        return toRemove;
    }

    private String applyTransformations(String text, RuleTarget target) {
        List<RedactionRule> redactions = new ArrayList<>();
        for (RedactionRule r : settings.redactions()) {
            if (r.target() == target) redactions.add(r);
        }
        if (redactions.isEmpty()) return text;

        List<DecorationEngine.Range> ranges = DecorationEngine.compute(text, redactions);
        if (ranges.isEmpty()) return text;

        StringBuilder sb = new StringBuilder(text);
        for (int i = ranges.size() - 1; i >= 0; i--) {
            DecorationEngine.Range r = ranges.get(i);
            int from = Math.max(0, Math.min(r.from, sb.length()));
            int to = Math.max(from, Math.min(r.to, sb.length()));
            int len = to - from;
            switch (r.kind) {
                case REDACT_REPLACE -> {
                    String rep = (r.replacementText == null || r.replacementText.isEmpty())
                            ? "[REDACTED]" : r.replacementText;
                    sb.replace(from, to, rep);
                }
                case REDACT_BLUR -> sb.replace(from, to, "*".repeat(len));
                case REDACT_OPAQUE -> sb.replace(from, to, "█".repeat(len));
            }
        }
        return sb.toString();
    }

    // -- layout ----------------------------------------------------------------

    private void applyDisposition() {
        if (settings == null) return;
        boolean horizontal = settings.disposition() == Disposition.HORIZONTAL;
        split.setOrientation(horizontal ? JSplitPane.HORIZONTAL_SPLIT : JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.5);
        split.setDividerLocation(0.5);
    }

    private void applyWidth() {
        if (settings == null) return;
        WidthSetting w = settings.width();
        int px = w.pixels();
        if (px <= 0) {
            // FULL: stretch to available space.
            inner.setPreferredSize(null);
            inner.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        } else {
            // PIXEL / A4 / Letter: cap at design width. CaptureUtil renders
            // at 2x scale, so the on-screen design pixels match the configured
            // value (no doubling needed for the live view).
            inner.setMaximumSize(new Dimension(px, Integer.MAX_VALUE));
            inner.setPreferredSize(new Dimension(px, 600));
        }
        widthWrapper.revalidate();
        widthWrapper.repaint();
    }
}
