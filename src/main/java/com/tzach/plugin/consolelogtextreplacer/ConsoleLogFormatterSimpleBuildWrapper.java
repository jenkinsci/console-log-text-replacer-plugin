package com.tzach.plugin.consolelogtextreplacer;


import hudson.EnvVars;
import hudson.Extension;
import hudson.FilePath;
import hudson.Launcher;
import hudson.console.ConsoleLogFilter;
import hudson.model.AbstractProject;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.tasks.BuildWrapperDescriptor;
import hudson.util.FormValidation;
import jenkins.tasks.SimpleBuildWrapper;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.QueryParameter;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.io.StringReader;

/**
 * @author tzach
 */
// first, extend the SimpleBuildWrapper
public class ConsoleLogFormatterSimpleBuildWrapper extends SimpleBuildWrapper {

    private final String configFile;
    private String inlineRules;

    // This is a must, if not jenkins will fail when running
    @Override
    public void setUp(Context context, Run<?, ?> run, FilePath filePath, Launcher launcher, TaskListener taskListener, EnvVars envVars) throws IOException, InterruptedException {

    }

    // @DataBoundConstructor is a must even if the constructor empty
    @DataBoundConstructor
    public ConsoleLogFormatterSimpleBuildWrapper(String configfile) {
        this.configFile = configfile;
    }


    // notice that the name of the getter must exactly like the parameter
    public String getConfigfile() {
        return configFile;
    }

    public String getInlineRules() {
        return inlineRules;
    }

    @DataBoundSetter
    public void setInlineRules(String inlineRules) {
        this.inlineRules = inlineRules;
    }

    // @Extension is a must
    // BuildWrapperDescriptor wraps the whole build process
    @Extension
    public static final class DescriptorImpl extends BuildWrapperDescriptor {

        public FormValidation doCheckConfigfile(@QueryParameter String value) {
            if (ConfigurationFile.isUnconfigured(value)) {
                return FormValidation.ok();
            }
            try {
                return validateEntries(ConfigurationFile.load(value));
            } catch (IOException e) {
                return FormValidation.error(e.getMessage());
            }
        }

        public FormValidation doCheckInlineRules(@QueryParameter String value) {
            if (ConfigurationFile.isUnconfigured(value)) {
                return FormValidation.ok();
            }
            try {
                return validateEntries(ConfigurationFile.parse(new StringReader(value), "inline JSON"));
            } catch (IOException e) {
                return FormValidation.error(e.getMessage());
            }
        }

        private FormValidation validateEntries(ConfigurationFile configuration) {
            int count = configuration.entries.size();
            if (count == 0) {
                return FormValidation.warning("The configuration contains no replacement entries.");
            }
            return FormValidation.ok("Valid configuration. Found " + count + " entries");
        }

        @Override
        public boolean isApplicable(AbstractProject<?, ?> abstractProject) {
            return true;
        }

        @Override
        public String getDisplayName() {
            return "Console Log Text Replacer";
        }
    }

    // overriding in order to create our ConsoleLogFilterImpl
    @Override
    public ConsoleLogFilter createLoggerDecorator(@Nonnull Run<?, ?> build) {
        return new ConsoleLogFilterImpl(configFile, inlineRules);
    }

}
