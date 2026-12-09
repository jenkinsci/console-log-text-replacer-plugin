package com.tzach.plugin.consolelogtextreplacer;

import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.FreeStyleProject;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TestBuilder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;

public class ConsoleLogBuildWrapperTest {
    @Rule
    public JenkinsRule jenkins = new JenkinsRule();

    @Test
    public void preservesJobConfigurationAndRewritesBuildOutput() throws Exception {
        Path config = jenkins.jenkins.getRootDir().toPath().resolve("replacements.json");
        Files.writeString(config, "{\"entries\":[{\"text\":\"before\",\"replaceto\":\"after\"}]}",
                StandardCharsets.UTF_8);

        FreeStyleProject project = jenkins.createFreeStyleProject();
        project.getBuildWrappersList().add(new ConsoleLogFormatterSimpleBuildWrapper(config.toString()));
        jenkins.configRoundtrip(project);
        assertEquals(config.toString(),
                project.getBuildWrappersList().get(ConsoleLogFormatterSimpleBuildWrapper.class).getConfigfile());

        project.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener) {
                listener.getLogger().println("value=before");
                return true;
            }
        });

        jenkins.assertLogContains("value=after", jenkins.buildAndAssertSuccess(project));
    }
}
