package com.tzach.plugin.consolelogtextreplacer;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.List;

public class ConfigurationFile {
    private static final Gson GSON = new Gson();

    final List<ConfigurationFileEntry> entries;

    private ConfigurationFile(ConfigurationFileEntry[] entries) {
        this.entries = Arrays.asList(entries);
    }

    static boolean isUnconfigured(String path) {
        return path == null || path.isBlank();
    }

    static ConfigurationFile load(String path) throws IOException {
        FileReader file;
        try {
            file = new FileReader(path, Charset.defaultCharset());
        } catch (IOException e) {
            throw new IOException("Cannot open the configuration file.", e);
        }

        return parse(file, "configuration file");
    }

    static ConfigurationFile parse(Reader source, String description) throws IOException {
        JsonObject document;
        try (JsonReader reader = new JsonReader(source)) {
            document = GSON.getAdapter(JsonObject.class).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IOException("Unexpected trailing JSON.");
            }
        } catch (IOException | IllegalStateException | JsonParseException e) {
            throw new IOException("Cannot parse the " + description + ".", e);
        }
        JsonElement rules = document == null ? null : document.get("entries");
        if (rules == null || !rules.isJsonArray()) {
            throw new IOException("The " + description + " must contain an entries array.");
        }
        ConfigurationFileEntry[] entries;
        try {
            entries = GSON.fromJson(rules, ConfigurationFileEntry[].class);
        } catch (JsonParseException e) {
            throw new IOException("Cannot parse the replacement entries.", e);
        }
        for (ConfigurationFileEntry entry : entries) {
            if (entry == null || entry.text == null || entry.replaceto == null) {
                throw new IOException("Each configuration entry must specify text and replaceto.");
            }
        }
        return new ConfigurationFile(entries);
    }
}
