package com.tzach.plugin.consolelogtextreplacer;

import hudson.console.ConsoleLogFilter;
import hudson.model.AbstractBuild;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;

public class ConsoleLogFilterImpl extends ConsoleLogFilter {
    static final String ERROR_PREFIX = "Console Log Text Replacer: ";

    private final String configPath;

    public ConsoleLogFilterImpl(String configPath) {
        this.configPath = configPath;
    }

    @Override
    public OutputStream decorateLogger(AbstractBuild build, OutputStream outputStream) throws IOException {
        if (ConfigurationFile.isUnconfigured(configPath)) {
            return outputStream;
        }

        ConfigurationFile config;
        try {
            config = ConfigurationFile.load(configPath);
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
