package com.tzach.plugin.consolelogtextreplacer;

import hudson.Extension;
import hudson.ExtensionList;
import hudson.console.LineTransformationOutputStream;
import hudson.model.Queue;
import hudson.model.Run;
import org.jenkinsci.plugins.workflow.flow.FlowExecutionOwner;
import org.jenkinsci.plugins.workflow.log.TaskListenerDecorator;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Extension
public class PipelineTextMasking implements TaskListenerDecorator.Factory {
    @Override
    public TaskListenerDecorator of(FlowExecutionOwner owner) {
        try {
            Queue.Executable executable = owner.getExecutable();
            if (executable instanceof Run) {
                Run<?, ?> run = (Run<?, ?>) executable;
                return new MaskingDecorator(run.getCharset().name());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not identify the Pipeline for credential masking", e);
        }
        return null;
    }

    private static final class MaskingDecorator extends TaskListenerDecorator {
        private static final long serialVersionUID = 1L;
        private final String charsetName;

        private MaskingDecorator(String charsetName) {
            this.charsetName = charsetName;
        }

        @Override
        public OutputStream decorate(OutputStream logger) {
            Pattern pattern = ExtensionList.lookupSingleton(PipelineMaskingConfiguration.class).maskingPattern();
            if (pattern == null) {
                return logger;
            }
            Charset charset = Charset.forName(charsetName);
            return new LineTransformationOutputStream.Delegating(logger) {
                @Override
                protected void eol(byte[] bytes, int length) throws IOException {
                    Matcher matcher = pattern.matcher(new String(bytes, 0, length, charset));
                    if (matcher.find()) {
                        out.write(matcher.replaceAll("****").getBytes(charset));
                    } else {
                        out.write(bytes, 0, length);
                    }
                }
            };
        }
    }
}
