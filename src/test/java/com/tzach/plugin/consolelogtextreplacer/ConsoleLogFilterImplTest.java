package com.tzach.plugin.consolelogtextreplacer;

import hudson.model.AbstractBuild;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class ConsoleLogFilterImplTest {
    @Test
    public void appliesLiteralReplacementsInConfigurationOrder() throws Exception {
        String rules = "{\"entries\":["
                + "{\"text\":\"a.b\",\"replaceto\":\"first\"},"
                + "{\"text\":\"first\",\"replaceto\":\"$2\"}]}";

        assertEquals("$2 $2 axb\nuntouched\n",
                filter(rules, "a.b a.b axb\nuntouched\n"));
    }

    @Test
    public void removesMatchesAndPreservesTheFinalUnterminatedLine() throws Exception {
        String rules = "{\"entries\":[{\"text\":\"[remove]\",\"replaceto\":\"\"}]}";

        assertEquals("keep\ntail", filter(rules, "[remove]keep\ntail[remove]"));
    }

    @Test
    public void passesThroughOutputWithNoRules() throws Exception {
        String rules = "{\"entries\":[]}";

        assertEquals("first\r\nsecond\n", filter(rules, "first\r\nsecond\n"));
    }

    @Test
    public void passesThroughOutputWithoutInlineRules() throws Exception {
        assertEquals("untouched\n", filter(null, "untouched\n"));
        assertEquals("untouched\n", filter(" ", "untouched\n"));
    }

    @Test
    public void rejectsInvalidRulesAndMalformedJson() throws Exception {
        for (String json : new String[] {"{}", "{\"entries\":null}", "{\"entries\":[null]}",
                "{\"entries\":[{\"text\":\"keep\"}]}", "{entries:[]}", "{\"entries\":[]}{}"}) {
            assertThrows(IOException.class, () -> filter(json, "untouched\n"));
        }
    }

    private String filter(String rules, String input) throws IOException, InterruptedException {
        Charset charset = Charset.defaultCharset();
        ByteArrayOutputStream log = new ByteArrayOutputStream();
        ConsoleLogFilterImpl filter = new ConsoleLogFilterImpl(null, rules);
        try (OutputStream output = filter.decorateLogger((AbstractBuild<?, ?>) null, log)) {
            output.write(input.getBytes(charset));
        }
        return new String(log.toByteArray(), charset);
    }
}
