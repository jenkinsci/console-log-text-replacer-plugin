package com.tzach.plugin.consolelogtextreplacer;

import com.cloudbees.plugins.credentials.CredentialsScope;
import com.cloudbees.plugins.credentials.SystemCredentialsProvider;
import hudson.ExtensionList;
import hudson.util.Secret;
import org.jenkinsci.plugins.plaincredentials.impl.StringCredentialsImpl;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;

import java.io.InputStream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PipelineCredentialMaskingTest {
    @Rule
    public JenkinsRule jenkins = new JenkinsRule();

    @Test
    public void masksGloballyListedTextAfterCredentialBindingEnds() throws Exception {
        String fakeSecret = "synthetic-jenkins-credential-fixture";
        ExtensionList.lookupSingleton(PipelineMaskingConfiguration.class).setMaskedText(fakeSecret);
        SystemCredentialsProvider.getInstance().getCredentials().add(
                new StringCredentialsImpl(CredentialsScope.GLOBAL,
                        "console-test-token", "Synthetic test credential", Secret.fromString(fakeSecret)));

        WorkflowJob pipeline = jenkins.createProject(WorkflowJob.class);
        pipeline.setDefinition(new CpsFlowDefinition(
                "def logArguments(String operation, String value) {\n"
                + "    echo(operation + ' param1=' + value)\n"
                + "}\n"
                + "def copiedValue\n"
                + "withCredentials([string(credentialsId: 'console-test-token', variable: 'TOKEN')]) {\n"
                + "    copiedValue = env.TOKEN\n"
                + "    logArguments('inside-binding', copiedValue)\n"
                + "}\n"
                + "logArguments('after-binding', copiedValue)\n"
                + "echo('ordinary output')\n", true));

        WorkflowRun build = jenkins.buildAndAssertSuccess(pipeline);
        String log;
        try (InputStream input = build.getLogInputStream()) {
            log = new String(input.readAllBytes(), build.getCharset());
        }

        assertTrue("Credentials Binding should mask the value inside its scope",
                log.contains("inside-binding param1=****"));
        assertTrue("Ordinary output should be preserved", log.contains("ordinary output"));
        assertFalse("The stored log contains the synthetic credential after the binding ended",
                log.contains(fakeSecret));
        assertTrue("The copied value should be masked after the binding ends",
                log.contains("after-binding param1=****"));
    }
}
