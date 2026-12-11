package com.tzach.plugin.consolelogtextreplacer;

import hudson.Extension;
import hudson.model.Descriptor.FormException;
import hudson.model.JobProperty;
import hudson.model.JobPropertyDescriptor;
import hudson.util.FormValidation;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.QueryParameter;

import javax.annotation.Nonnull;
import java.io.IOException;

public class PipelineInlineRules extends JobProperty<WorkflowJob> {
    private final String inlineRules;

    @DataBoundConstructor
    public PipelineInlineRules(String inlineRules) throws FormException {
        if (!ConfigurationFile.isUnconfigured(inlineRules)) {
            try {
                ConfigurationFile.parse(inlineRules);
            } catch (IOException e) {
                throw new FormException(e.getMessage(), "inlineRules");
            }
        }
        this.inlineRules = inlineRules;
    }

    public String getInlineRules() {
        return inlineRules;
    }

    @Extension
    public static final class DescriptorImpl extends JobPropertyDescriptor {
        @Nonnull
        @Override
        public String getDisplayName() {
            return "Console Log Text Replacer";
        }

        public FormValidation doCheckInlineRules(@QueryParameter String value) {
            return ConfigurationFile.validateInlineRules(value);
        }
    }
}
