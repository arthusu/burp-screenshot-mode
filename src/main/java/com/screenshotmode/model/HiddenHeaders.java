package com.screenshotmode.model;

import java.util.ArrayList;
import java.util.List;

public final class HiddenHeaders {

    private List<String> both;
    private List<String> request;
    private List<String> response;

    public HiddenHeaders() {
        this.both = new ArrayList<>();
        this.request = new ArrayList<>();
        this.response = new ArrayList<>();
    }

    public HiddenHeaders(List<String> both, List<String> request, List<String> response) {
        this.both = new ArrayList<>(both);
        this.request = new ArrayList<>(request);
        this.response = new ArrayList<>(response);
    }

    public HiddenHeaders copy() {
        return new HiddenHeaders(both, request, response);
    }

    public List<String> both() { return both; }
    public List<String> request() { return request; }
    public List<String> response() { return response; }

    public void setBoth(List<String> both) { this.both = new ArrayList<>(both); }
    public void setRequest(List<String> request) { this.request = new ArrayList<>(request); }
    public void setResponse(List<String> response) { this.response = new ArrayList<>(response); }

    public List<String> forTarget(HeaderHideTarget target) {
        return switch (target) {
            case BOTH -> both;
            case REQUEST -> request;
            case RESPONSE -> response;
        };
    }

    public void setForTarget(HeaderHideTarget target, List<String> values) {
        switch (target) {
            case BOTH -> setBoth(values);
            case REQUEST -> setRequest(values);
            case RESPONSE -> setResponse(values);
        }
    }
}
