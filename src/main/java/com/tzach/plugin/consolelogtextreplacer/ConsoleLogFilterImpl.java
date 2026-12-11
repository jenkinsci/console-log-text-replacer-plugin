package com.tzach.plugin.consolelogtextreplacer;

import hudson.console.ConsoleLogFilter;
import hudson.model.AbstractBuild;

import java.io.IOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.charset.Charset;

public class ConsoleLogFilterImpl extends ConsoleLogFilter {
    static final String ERROR_PREFIX = "Console Log Text Replacer: ";

    private final String configPath;
    private final String inlineRules;

    public ConsoleLogFilterImpl(String configPath) {
        this(configPath, null);
    }

    ConsoleLogFilterImpl(String configPath, String inlineRules) {
        this.configPath = configPath;
        this.inlineRules = inlineRules;
    }

    @Override
    public OutputStream decorateLogger(AbstractBuild build, OutputStream outputStream) throws IOException {
        boolean useInlineRules = !ConfigurationFile.isUnconfigured(inlineRules);
        if (!useInlineRules && ConfigurationFile.isUnconfigured(configPath)) {
            return outputStream;
        }

        ConfigurationFile config;
        try {
            config = useInlineRules
                    ? ConfigurationFile.parse(new StringReader(inlineRules), "inline JSON")
                    : ConfigurationFile.load(configPath);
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
