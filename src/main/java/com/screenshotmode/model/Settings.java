package com.screenshotmode.model;

import java.util.ArrayList;
import java.util.List;

public final class Settings {

    public static final List<String> DEFAULT_HEADERS_TO_HIDE = List.of(
            "Accept", "Accept-Encoding", "Accept-Language", "Accept-Ranges",
            "Age", "Alt-Svc", "Cache-Control", "CF-Cache-Status", "CF-RAY",
            "Connection", "Content-Length", "Date", "ETag", "Expect-CT",
            "Expires", "Keep-Alive", "Last-Modified", "NEL",
            "Permissions-Policy", "Pragma", "Priority", "Report-To",
            "Sec-CH-UA", "Sec-CH-UA-Arch", "Sec-CH-UA-Bitness",
            "Sec-CH-UA-Full-Version", "Sec-CH-UA-Full-Version-List",
            "Sec-CH-UA-Mobile", "Sec-CH-UA-Model", "Sec-CH-UA-Platform",
            "Sec-CH-UA-Platform-Version", "Sec-Fetch-Dest", "Sec-Fetch-Mode",
            "Sec-Fetch-Site", "Sec-Fetch-User", "Server-Timing",
            "Strict-Transport-Security", "Transfer-Encoding",
            "Upgrade-Insecure-Requests", "Vary", "Via",
            "X-Amz-Cf-Id", "X-Amz-Cf-Pop", "X-Amz-Id-2", "X-Amz-Request-Id",
            "X-Cache", "X-Content-Type-Options", "X-Frame-Options",
            "X-Powered-By", "X-Request-Id", "X-Served-By", "X-Timer",
            "X-XSS-Protection"
    );

    private HiddenHeaders headersToHide;
    private Disposition disposition;
    private WidthSetting width;
    private List<RedactionRule> redactions;

    public Settings() {
        this.headersToHide = new HiddenHeaders(
                new ArrayList<>(DEFAULT_HEADERS_TO_HIDE),
                new ArrayList<>(),
                new ArrayList<>()
        );
        this.disposition = Disposition.HORIZONTAL;
        this.width = new WidthSetting.Full();
        this.redactions = new ArrayList<>();
    }

    public Settings(HiddenHeaders headersToHide, Disposition disposition,
                    WidthSetting width, List<RedactionRule> redactions) {
        this.headersToHide = headersToHide;
        this.disposition = disposition;
        this.width = width;
        this.redactions = redactions;
    }

    public Settings copy() {
        List<RedactionRule> rd = new ArrayList<>();
        for (RedactionRule r : redactions) rd.add(r.copy());
        return new Settings(headersToHide.copy(), disposition, width, rd);
    }

    public static Settings defaults() {
        return new Settings();
    }

    public HiddenHeaders headersToHide() { return headersToHide; }
    public Disposition disposition() { return disposition; }
    public WidthSetting width() { return width; }
    public List<RedactionRule> redactions() { return redactions; }

    public void setHeadersToHide(HiddenHeaders v) { this.headersToHide = v; }
    public void setDisposition(Disposition v) { this.disposition = v; }
    public void setWidth(WidthSetting v) { this.width = v; }
    public void setRedactions(List<RedactionRule> v) { this.redactions = new ArrayList<>(v); }
}
