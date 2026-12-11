package com.tzach.plugin.consolelogtextreplacer;

import hudson.Extension;
import hudson.model.Queue;
import org.jenkinsci.plugins.workflow.flow.FlowExecutionOwner;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.jenkinsci.plugins.workflow.log.TaskListenerDecorator;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;

@Extension
public class PipelineInlineRuleFilter implements TaskListenerDecorator.Factory {
    @Override
    public boolean isAppliedBeforeMainDecorator() {
        // Wrap the underlying logger first, so scoped credential masking processes the bytes first.
        return true;
    }

    @Override
    public TaskListenerDecorator of(FlowExecutionOwner owner) {
        try {
            Queue.Executable executable = owner.getExecutable();
            if (executable instanceof WorkflowRun) {
                WorkflowRun build = (WorkflowRun) executable;
                PipelineInlineRules property = build.getParent().getProperty(PipelineInlineRules.class);
                if (property != null && !ConfigurationFile.isUnconfigured(property.getInlineRules())) {
                    return new RuleDecorator(property.getInlineRules(), build.getCharset().name());
                }
            }
            return null;
        } catch (IOException e) {
            throw new IllegalStateException("Could not identify the Pipeline for inline log replacement", e);
        }
    }

    private static final class RuleDecorator extends TaskListenerDecorator {
        private static final long serialVersionUID = 1L;
        private final String inlineRules;
        private final String charsetName;

        private RuleDecorator(String inlineRules, String charsetName) {
            this.inlineRules = inlineRules;
            this.charsetName = charsetName;
        }

        @Override
        public OutputStream decorate(OutputStream logger) throws IOException {
            Charset charset = Charset.forName(charsetName);
            ConfigurationFile rules;
            try {
                rules = ConfigurationFile.parse(inlineRules);
            } catch (IOException e) {
                // Jenkins proceeds without a decorator if it throws. Suppress this stream instead.
                logger.write((ConsoleLogFilterImpl.ERROR_PREFIX + e.getMessage()
                        + " Pipeline output suppressed.\n").getBytes(charset));
                logger.flush();
                return OutputStream.nullOutputStream();
            }
            if (rules.entries.isEmpty()) {
                return logger;
            }
            // The global filter has already masked the input. Apply it again to replacement output.
            return PipelineTextMasking.decorateOutput(logger, charset, rules);
        }
    }
}
