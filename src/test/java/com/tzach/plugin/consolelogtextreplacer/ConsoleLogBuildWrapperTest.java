package com.tzach.plugin.consolelogtextreplacer;

import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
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
    public void reportsMissingConfigurationBeforeRunningBuildSteps() throws Exception {
        Path config = jenkins.jenkins.getRootDir().toPath().resolve("missing.json");
        FreeStyleProject project = jenkins.createFreeStyleProject();
        project.getBuildWrappersList().add(new ConsoleLogFormatterSimpleBuildWrapper(config.toString()));
        project.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener) {
                listener.getLogger().println("unexpected build output");
                return true;
            }
        });

        var build = jenkins.assertBuildStatus(Result.FAILURE, project.scheduleBuild2(0));
        jenkins.assertLogContains("Console Log Text Replacer: Cannot open the configuration file.", build);
        jenkins.assertLogNotContains("unexpected build output", build);
    }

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
