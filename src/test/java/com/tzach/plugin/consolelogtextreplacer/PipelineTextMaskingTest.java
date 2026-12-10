package com.tzach.plugin.consolelogtextreplacer;

import hudson.ExtensionList;
import org.htmlunit.html.HtmlForm;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;

import static org.junit.Assert.assertEquals;

public class PipelineTextMaskingTest {
    @Rule
    public JenkinsRule jenkins = new JenkinsRule();

    @Test
    public void savesGlobalListAndMasksLiteralTextInAnUnchangedPipeline() throws Exception {
        String terms = "a.b\n\nprivate phrase\nprivate";
        HtmlForm form = jenkins.createWebClient().goTo("configureSecurity").getFormByName("config");
        form.getTextAreaByName("_.maskedText").setText(terms);
        jenkins.submit(form);

        PipelineMaskingConfiguration configuration = ExtensionList.lookupSingleton(PipelineMaskingConfiguration.class);
        configuration.load();
        assertEquals(terms, configuration.getMaskedText());

        WorkflowJob pipeline = jenkins.createProject(WorkflowJob.class);
        pipeline.setDefinition(new CpsFlowDefinition("echo 'a.b axb private phrase private ordinary'", true));
        WorkflowRun build = jenkins.buildAndAssertSuccess(pipeline);
        jenkins.assertLogContains("**** axb **** **** ordinary", build);
        jenkins.assertLogNotContains("a.b axb private phrase private ordinary", build);

        configuration.setMaskedText("");
        jenkins.assertLogContains("a.b axb private phrase private ordinary", jenkins.buildAndAssertSuccess(pipeline));
    }
}
