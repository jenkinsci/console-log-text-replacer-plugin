package com.tzach.plugin.consolelogtextreplacer;

import hudson.console.ConsoleLogFilter;
import hudson.model.AbstractBuild;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;

public class ConsoleLogFilterImpl extends ConsoleLogFilter {
    static final String ERROR_PREFIX = "Console Log Text Replacer: ";

    private final String legacyConfigPath;
    private final String inlineRules;

    public ConsoleLogFilterImpl(String legacyConfigPath) {
        this(legacyConfigPath, null);
    }

    ConsoleLogFilterImpl(String legacyConfigPath, String inlineRules) {
        this.legacyConfigPath = legacyConfigPath;
        this.inlineRules = inlineRules;
    }

    @Override
    public OutputStream decorateLogger(AbstractBuild build, OutputStream outputStream) throws IOException {
        boolean useInlineRules = !ConfigurationFile.isUnconfigured(inlineRules);
        if (!useInlineRules && ConfigurationFile.isUnconfigured(legacyConfigPath)) {
            return outputStream;
        }

        ConfigurationFile config;
        try {
            if (!useInlineRules) {
                throw new IOException("File-based rules are no longer supported. Paste the rules into Inline JSON Rules.");
            }
            config = ConfigurationFile.parse(inlineRules);
        } catch (IOException e) {
            // Jenkins has not created a build listener yet, so write the diagnostic here.
            String message = ERROR_PREFIX + e.getMessage();
            Charset charset = build == null ? Charset.defaultCharset() : build.getCharset();
            outputStream.write((message + "\n").getBytes(charset));
            outputStream.flush();
            throw new IOException(message);
        }
        return config.entries.isEmpty() ? outputStream : new MyLine(outputStream, config);
    }
}
