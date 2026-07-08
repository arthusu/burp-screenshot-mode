package com.screenshotmode.persistence;

import com.screenshotmode.model.Settings;
import com.screenshotmode.model.StoredData;
import com.screenshotmode.model.Template;
import com.screenshotmode.util.Json;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class TemplateStore {

    private static final Path STORE_DIR = Path.of(System.getProperty("user.home"), ".burp-screenshot-mode");
    private static final Path STORE_FILE = STORE_DIR.resolve("templates.json");

    private final List<Runnable> listeners = new ArrayList<>();
    private StoredData data;

    public TemplateStore() {
        this.data = load();
        ensureDefaultTemplate();
    }

    private StoredData load() {
        try {
            if (Files.exists(STORE_FILE)) {
                String raw = Files.readString(STORE_FILE);
                StoredData stored = Json.fromJson(raw);
                if (stored != null && stored.templates() != null && !stored.templates().isEmpty()) {
                    return stored;
                }
            }
        } catch (IOException ignored) {}
        return seed();
    }

    private StoredData seed() {
        Template defaultTpl = new Template();
        defaultTpl.setName("Default");
        defaultTpl.setSettings(Settings.defaults());
        StoredData fresh = new StoredData();
        fresh.setVersion(2);
        fresh.setTemplates(new ArrayList<>(List.of(defaultTpl)));
        fresh.setDefaultTemplateId(defaultTpl.id());
        save(fresh);
        return fresh;
    }

    private void ensureDefaultTemplate() {
        if (data.templates().isEmpty()) {
            Template defaultTpl = new Template();
            defaultTpl.setName("Default");
            defaultTpl.setSettings(Settings.defaults());
            data.templates().add(defaultTpl);
            data.setDefaultTemplateId(defaultTpl.id());
            save(data);
        } else if (getTemplateById(data.defaultTemplateId()) == null) {
            data.setDefaultTemplateId(data.templates().get(0).id());
            save(data);
        }
    }

    private void save(StoredData snapshot) {
        try {
            Files.createDirectories(STORE_DIR);
            Files.writeString(STORE_FILE, Json.toJson(snapshot));
        } catch (IOException ignored) {}
        for (Runnable r : listeners) {
            try { r.run(); } catch (Exception ignored) {}
        }
    }

    public void persist() {
        save(data);
    }

    public synchronized List<Template> templates() {
        return new ArrayList<>(data.templates());
    }

    public synchronized String defaultTemplateId() {
        return data.defaultTemplateId();
    }

    public synchronized Template getDefaultTemplate() {
        Template t = getTemplateById(data.defaultTemplateId());
        if (t != null) return t;
        if (!data.templates().isEmpty()) return data.templates().get(0);
        Template fallback = new Template();
        fallback.setName("Default");
        fallback.setSettings(Settings.defaults());
        return fallback;
    }

    public synchronized Template getTemplateById(String id) {
        if (id == null) return null;
        for (Template t : data.templates()) {
            if (id.equals(t.id())) return t;
        }
        return null;
    }

    public synchronized Template createTemplate(String name, Settings settings) {
        Template t = new Template();
        t.setName(name);
        t.setSettings(settings == null ? Settings.defaults() : settings.copy());
        data.templates().add(t);
        save(data);
        return t;
    }

    public synchronized boolean updateTemplate(String id, Settings settings) {
        Template t = getTemplateById(id);
        if (t == null) return false;
        t.setSettings(settings.copy());
        save(data);
        return true;
    }

    public synchronized boolean renameTemplate(String id, String name) {
        Template t = getTemplateById(id);
        if (t == null) return false;
        t.setName(name);
        save(data);
        return true;
    }

    public synchronized boolean deleteTemplate(String id) {
        if (id.equals(data.defaultTemplateId())) return false;
        boolean removed = data.templates().removeIf(t -> t.id().equals(id));
        if (removed) save(data);
        return removed;
    }

    public synchronized boolean setDefaultTemplate(String id) {
        if (getTemplateById(id) == null) return false;
        data.setDefaultTemplateId(id);
        save(data);
        return true;
    }

    public void addListener(Runnable r) {
        listeners.add(r);
    }
}
