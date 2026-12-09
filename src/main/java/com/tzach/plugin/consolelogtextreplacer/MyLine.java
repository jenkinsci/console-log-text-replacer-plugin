package com.tzach.plugin.consolelogtextreplacer;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import hudson.console.LineTransformationOutputStream;

import java.io.IOException;
import java.io.OutputStream;

/**
 * @author tzach
 */
@SuppressFBWarnings("DM_DEFAULT_ENCODING")
public class MyLine extends LineTransformationOutputStream {

    private final OutputStream logger;
    private final ConfigurationFile configurationFile;

    public MyLine(OutputStream logger, ConfigurationFile configurationFile) {
        this.logger = logger;
        this.configurationFile = configurationFile;
    }

    @Override
    protected void eol(byte[] bytes, int len) throws IOException {
        String line = new String(bytes, 0, len);
        for (ConfigurationFileEntry entry : configurationFile.entries) {
            line = line.replace(entry.text, entry.replaceto);
        }
        logger.write(line.getBytes());
    }
}
