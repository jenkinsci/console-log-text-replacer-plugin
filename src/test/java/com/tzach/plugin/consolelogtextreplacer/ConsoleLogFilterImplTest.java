package com.tzach.plugin.consolelogtextreplacer;

import hudson.model.AbstractBuild;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class ConsoleLogFilterImplTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void appliesLiteralReplacementsInConfigurationOrder() throws Exception {
        String configPath = writeConfiguration("{\"entries\":["
                + "{\"text\":\"a.b\",\"replaceto\":\"first\"},"
                + "{\"text\":\"first\",\"replaceto\":\"$2\"}]}");

        assertEquals("$2 $2 axb\nuntouched\n",
                filter(configPath, "a.b a.b axb\nuntouched\n"));
    }

    @Test
    public void removesMatchesAndPreservesTheFinalUnterminatedLine() throws Exception {
        String configPath = writeConfiguration(
                "{\"entries\":[{\"text\":\"[remove]\",\"replaceto\":\"\"}]}");

        assertEquals("keep\ntail", filter(configPath, "[remove]keep\ntail[remove]"));
    }

    @Test
    public void passesThroughOutputWithNoRules() throws Exception {
        String configPath = writeConfiguration("{\"entries\":[]}");

        assertEquals("first\r\nsecond\n", filter(configPath, "first\r\nsecond\n"));
    }

    @Test
    public void passesThroughOutputWithoutAConfiguredPath() throws Exception {
        assertEquals("untouched\n", filter(null, "untouched\n"));
        assertEquals("untouched\n", filter(" ", "untouched\n"));
    }

    @Test
    public void rejectsInvalidRulesAndMalformedJson() throws Exception {
        for (String json : new String[] {"", "{}", "{\"entries\":null}", "{\"entries\":[null]}",
                "{\"entries\":[{\"text\":\"keep\"}]}", "{entries:[]}", "{\"entries\":[]}{}"}) {
            String configPath = writeConfiguration(json);
            assertThrows(IOException.class, () -> filter(configPath, "untouched\n"));
        }
    }

    private String writeConfiguration(String json) throws IOException {
        File configuration = temporaryFolder.newFile();
        Files.write(configuration.toPath(), json.getBytes(StandardCharsets.US_ASCII));
        return configuration.getAbsolutePath();
    }

    private String filter(String configPath, String input) throws IOException, InterruptedException {
        Charset charset = Charset.defaultCharset();
        ByteArrayOutputStream log = new ByteArrayOutputStream();
        ConsoleLogFilterImpl filter = new ConsoleLogFilterImpl(configPath);
        try (OutputStream output = filter.decorateLogger((AbstractBuild<?, ?>) null, log)) {
            output.write(input.getBytes(charset));
        }
        return new String(log.toByteArray(), charset);
    }
}
