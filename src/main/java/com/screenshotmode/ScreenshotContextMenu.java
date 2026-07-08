package com.screenshotmode;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import com.screenshotmode.persistence.TemplateStore;
import com.screenshotmode.ui.ScreenshotFrame;

import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

public final class ScreenshotContextMenu implements ContextMenuItemsProvider {

    private final MontoyaApi api;
    private final TemplateStore store;

    public ScreenshotContextMenu(MontoyaApi api, TemplateStore store) {
        this.api = api;
        this.store = store;
    }

    @Override
    public List<Component> provideMenuItems(ContextMenuEvent event) {
        HttpRequestResponse rr = resolveRequestResponse(event);
        if (rr == null || rr.request() == null) {
            return List.of();
        }

        JMenuItem item = new JMenuItem("Screenshot Mode");
        item.addActionListener(e -> SwingUtilities.invokeLater(() -> {
            try {
                new ScreenshotFrame(api, store, rr).setVisible(true);
            } catch (Exception ex) {
                api.logging().logToError("Failed to open Screenshot Mode: " + ex);
            }
        }));
        return List.of(item);
    }

    private HttpRequestResponse resolveRequestResponse(ContextMenuEvent event) {
        if (event.messageEditorRequestResponse().isPresent()) {
            return event.messageEditorRequestResponse().get().requestResponse();
        }
        List<HttpRequestResponse> selected = new ArrayList<>(event.selectedRequestResponses());
        if (!selected.isEmpty()) {
            return selected.get(0);
        }
        return null;
    }

    // Helpers so the frame can rebuild URL strings consistently
    public static String fullUrl(HttpRequest request) {
        if (request == null) return "";
        try {
            String u = request.url();
            if (u != null && !u.isEmpty()) return u;
        } catch (Exception ignored) {}
        String scheme = request.httpService() != null && request.httpService().secure() ? "https" : "http";
        String host = request.httpService() != null ? request.httpService().host() : "";
        int port = request.httpService() != null ? request.httpService().port() : -1;
        StringBuilder sb = new StringBuilder(scheme).append("://").append(host);
        if (port > 0 && !((scheme.equals("https") && port == 443) || (scheme.equals("http") && port == 80))) {
            sb.append(':').append(port);
        }
        sb.append(request.path());
        return sb.toString();
    }

    public static String responseRaw(HttpResponse response) {
        if (response == null) return "";
        try {
            return response.toString();
        } catch (Exception ex) {
            return "";
        }
    }
}
