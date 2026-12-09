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
import org.kohsuke.stapler.QueryParameter;

import javax.annotation.Nonnull;
import java.io.IOException;

/**
 * @author tzach
 */
// first, extend the SimpleBuildWrapper
public class ConsoleLogFormatterSimpleBuildWrapper extends SimpleBuildWrapper {

    private final String configFile;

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

    // @Extension is a must
    // BuildWrapperDescriptor wraps the whole build process
    @Extension
    public static final class DescriptorImpl extends BuildWrapperDescriptor {

        public FormValidation doCheckConfigfile(@QueryParameter String value) {
            if (ConfigurationFile.isUnconfigured(value)) {
                return FormValidation.ok();
            }
            try {
                int count = ConfigurationFile.load(value).entries.size();
                if (count == 0) {
                    return FormValidation.warning("The configuration file contains no replacement entries.");
                }
                return FormValidation.ok("Valid configuration file. Found " + count + " entries");
            } catch (IOException e) {
                return FormValidation.error(e.getMessage());
            }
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
        return new ConsoleLogFilterImpl(this.configFile);
    }

}
