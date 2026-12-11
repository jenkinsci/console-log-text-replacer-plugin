package com.tzach.plugin.consolelogtextreplacer;

import hudson.ExtensionList;
import hudson.model.Descriptor.FormException;
import org.htmlunit.html.HtmlForm;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class PipelineTextMaskingTest {
    @Rule
    public JenkinsRule jenkins = new JenkinsRule();

    @Test
    public void savesJobRulesAndMasksTextIntroducedByReplacement() throws Exception {
        ExtensionList.lookupSingleton(PipelineMaskingConfiguration.class).setMaskedText("private");
        String rules = "{\"entries\":[{\"text\":\"hello\",\"replaceto\":\"shalom\"},"
                + "{\"text\":\"priv\",\"replaceto\":\"rewritten\"},"
                + "{\"text\":\"placeholder\",\"replaceto\":\"private\"}]}";
        WorkflowJob pipeline = jenkins.createProject(WorkflowJob.class);
        pipeline.setDefinition(new CpsFlowDefinition("echo 'hello placeholder private ordinary'", true));

        HtmlForm form = jenkins.createWebClient().goTo(pipeline.getUrl() + "configure").getFormByName("config");
        form.getTextAreaByName("_.inlineRules").setText(rules);
        jenkins.submit(form);
        assertEquals(rules, pipeline.getProperty(PipelineInlineRules.class).getInlineRules());

        WorkflowRun build = jenkins.buildAndAssertSuccess(pipeline);
        jenkins.assertLogContains("shalom **** **** ordinary", build);

        WorkflowJob otherJob = jenkins.createProject(WorkflowJob.class);
        otherJob.setDefinition(new CpsFlowDefinition("echo 'hello placeholder private ordinary'", true));
        jenkins.assertLogContains("hello placeholder **** ordinary", jenkins.buildAndAssertSuccess(otherJob));
    }

    @Test
    public void rejectsMalformedJobRules() {
        assertThrows(FormException.class, () -> new PipelineInlineRules("{"));
    }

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
