package com.screenshotmode.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializer;
import com.screenshotmode.model.StoredData;
import com.screenshotmode.model.WidthSetting;

public final class Json {

    private Json() {}

    public static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(WidthSetting.class,
                    (JsonSerializer<WidthSetting>) (src, typeOfSrc, context) -> {
                        JsonObject o = new JsonObject();
                        o.addProperty("mode", src.mode().id());
                        if (src instanceof WidthSetting.Pixel p) {
                            o.addProperty("value", p.value());
                        }
                        return o;
                    })
            .registerTypeAdapter(WidthSetting.class,
                    (JsonDeserializer<WidthSetting>) (json, typeOfT, context) -> {
                        JsonObject o = json.getAsJsonObject();
                        String mode = o.has("mode") ? o.get("mode").getAsString() : "full";
                        return switch (WidthSetting.Mode.fromId(mode)) {
                            case PIXEL -> {
                                int v = o.has("value") ? o.get("value").getAsInt() : 800;
                                yield new WidthSetting.Pixel(v);
                            }
                            case A4 -> new WidthSetting.A4();
                            case LETTER -> new WidthSetting.Letter();
                            case FULL -> new WidthSetting.Full();
                        };
                    })
            .setPrettyPrinting()
            .create();

    public static String toJson(StoredData data) {
        return GSON.toJson(data);
    }

    public static StoredData fromJson(String json) {
        if (json == null || json.isEmpty()) return null;
        try {
            JsonElement el = com.google.gson.JsonParser.parseString(json);
            return GSON.fromJson(el, StoredData.class);
        } catch (Exception ex) {
            return null;
        }
    }
}
