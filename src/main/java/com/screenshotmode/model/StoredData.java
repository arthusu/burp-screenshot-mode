package com.screenshotmode.model;

import java.util.ArrayList;
import java.util.List;

public final class StoredData {
    private int version = 2;
    private List<Template> templates = new ArrayList<>();
    private String defaultTemplateId = "";

    public StoredData() {}

    public StoredData(int version, List<Template> templates, String defaultTemplateId) {
        this.version = version;
        this.templates = templates;
        this.defaultTemplateId = defaultTemplateId;
    }

    public int version() { return version; }
    public List<Template> templates() { return templates; }
    public String defaultTemplateId() { return defaultTemplateId; }

    public void setVersion(int version) { this.version = version; }
    public void setTemplates(List<Template> templates) { this.templates = templates; }
    public void setDefaultTemplateId(String id) { this.defaultTemplateId = id; }
}
