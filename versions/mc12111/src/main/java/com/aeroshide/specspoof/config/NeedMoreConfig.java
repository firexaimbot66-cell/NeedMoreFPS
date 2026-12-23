package com.aeroshide.specspoof.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tiny JSON config (replaces the rose_bush dependency on every version). */
public class NeedMoreConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, Object>>() {}.getType();

    private final Path path;
    private final Map<String, Object> values = new LinkedHashMap<>();

    public NeedMoreConfig(Path path) {
        this.path = path;
        try {
            if (Files.exists(path)) {
                Map<String, Object> loaded = GSON.fromJson(
                        Files.readString(path, StandardCharsets.UTF_8), MAP_TYPE);
                if (loaded != null) values.putAll(loaded);
            }
        } catch (Exception ignored) {
        }
    }

    public Object getOption(String key) {
        return values.get(key);
    }

    public void setOption(String key, Object value) throws IOException {
        values.put(key, value);
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(values), StandardCharsets.UTF_8);
    }
}
