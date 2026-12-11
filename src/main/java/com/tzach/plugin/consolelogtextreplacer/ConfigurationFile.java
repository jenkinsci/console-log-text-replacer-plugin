package com.tzach.plugin.consolelogtextreplacer;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import hudson.util.FormValidation;

import java.io.IOException;
import java.io.StringReader;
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

    String replace(String line) {
        for (ConfigurationFileEntry entry : entries) {
            line = line.replace(entry.text, entry.replaceto);
        }
        return line;
    }

    static FormValidation validateInlineRules(String value) {
        if (isUnconfigured(value)) {
            return FormValidation.ok();
        }
        try {
            int count = parse(value).entries.size();
            if (count == 0) {
                return FormValidation.warning("The configuration contains no replacement entries.");
            }
            return FormValidation.ok("Valid configuration. Found " + count + " entries");
        } catch (IOException e) {
            return FormValidation.error(e.getMessage());
        }
    }

    static ConfigurationFile parse(String inlineRules) throws IOException {
        JsonObject document;
        try (JsonReader reader = new JsonReader(new StringReader(inlineRules))) {
            document = GSON.getAdapter(JsonObject.class).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IOException("Unexpected trailing JSON.");
            }
        } catch (IOException | IllegalStateException | JsonParseException e) {
            throw new IOException("Cannot parse the inline JSON.", e);
        }
        JsonElement rules = document == null ? null : document.get("entries");
        if (rules == null || !rules.isJsonArray()) {
            throw new IOException("The inline JSON must contain an entries array.");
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
