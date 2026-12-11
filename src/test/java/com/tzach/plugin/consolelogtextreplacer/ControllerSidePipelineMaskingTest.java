package com.tzach.plugin.consolelogtextreplacer;

import hudson.FilePath;
import hudson.Functions;
import hudson.console.LineTransformationOutputStream;
import hudson.model.Label;
import hudson.model.TaskListener;
import jenkins.security.MasterToSlaveCallable;
import jenkins.util.JenkinsJVM;
import org.jenkinsci.plugins.workflow.actions.LogAction;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.flow.FlowExecutionOwner;
import org.jenkinsci.plugins.workflow.graph.FlowGraphWalker;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.jenkinsci.plugins.workflow.log.TaskListenerDecorator;
import org.jenkinsci.plugins.workflow.steps.Step;
import org.jenkinsci.plugins.workflow.steps.StepContext;
import org.jenkinsci.plugins.workflow.steps.StepDescriptor;
import org.jenkinsci.plugins.workflow.steps.StepExecution;
import org.jenkinsci.plugins.workflow.steps.SynchronousNonBlockingStepExecution;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.RestartableJenkinsRule;
import org.jvnet.hudson.test.TestExtension;
import org.kohsuke.stapler.DataBoundConstructor;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class ControllerSidePipelineMaskingTest {
    private static final String FIXTURE = "synthetic-controller-masking-probe";

    @Rule
    public RestartableJenkinsRule sessions = new RestartableJenkinsRule();

    @Test
    public void controllerOnlyDecoratorMissesOutputFromARemotedListener() {
        sessions.then(jenkins -> {
            jenkins.createOnlineSlave(Label.get("masking-probe-agent"));
            WorkflowJob job = jenkins.createProject(WorkflowJob.class, "masking-probe");
            String shell = Functions.isWindows() ? "bat '@echo shell=" : "sh 'set +x; echo shell=";
            job.setDefinition(new CpsFlowDefinition(
                    "echo 'controller=" + FIXTURE + "'\n"
                    + "node('masking-probe-agent') {\n"
                    + "    " + shell + FIXTURE + "'\n"
                    + "    writeProbeOnAgent()\n"
                    + "}\n", true));

            WorkflowRun build = jenkins.buildAndAssertSuccess(job);
            jenkins.assertLogContains("controller=****", build);
            jenkins.assertLogContains("shell=****", build);
            jenkins.assertLogContains("remote-listener=" + FIXTURE, build);

            String stepLogs = readStepLogs(build);
            assertTrue(stepLogs.contains("controller=****"));
            assertTrue(stepLogs.contains("shell=****"));
            assertTrue(stepLogs.contains("remote-listener=" + FIXTURE));
        });
    }

    @Test
    public void masksControllerOutputAfterRestart() {
        sessions.then(jenkins -> {
            WorkflowJob job = jenkins.createProject(WorkflowJob.class, "restart-probe");
            job.setDefinition(new CpsFlowDefinition(
                    "waitForProbeRestart()\n"
                    + "echo 'after-restart=" + FIXTURE + "'\n", true));
            WorkflowRun build = job.scheduleBuild2(0).waitForStart();
            jenkins.waitForMessage("waiting-for-controller-restart", build);
        });
        sessions.then(jenkins -> {
            WorkflowJob job = jenkins.jenkins.getItemByFullName("restart-probe", WorkflowJob.class);
            assertNotNull(job);
            WorkflowRun build = jenkins.waitForCompletion(job.getLastBuild());
            jenkins.assertBuildStatusSuccess(build);
            jenkins.assertLogContains("after-restart=****", build);
            assertFalse(readStepLogs(build).contains(FIXTURE));
        });
    }

    private static String readStepLogs(WorkflowRun build) throws IOException {
        ByteArrayOutputStream logs = new ByteArrayOutputStream();
        for (var node : new FlowGraphWalker(build.getExecution())) {
            LogAction log = node.getAction(LogAction.class);
            if (log != null) {
                log.getLogText().writeRawLogTo(0, logs);
            }
        }
        return logs.toString(StandardCharsets.UTF_8);
    }

    @TestExtension
    public static final class ProbeFactory implements TaskListenerDecorator.Factory {
        @Override
        public TaskListenerDecorator of(FlowExecutionOwner owner) {
            return new ControllerOnlyProbe();
        }
    }

    private static final class ControllerOnlyProbe extends TaskListenerDecorator {
        private static final long serialVersionUID = 1L;

        @Override
        public OutputStream decorate(OutputStream logger) {
            if (!JenkinsJVM.isJenkinsJVM()) {
                return logger;
            }
            return new LineTransformationOutputStream.Delegating(logger) {
                @Override
                protected void eol(byte[] bytes, int length) throws IOException {
                    String line = new String(bytes, 0, length, StandardCharsets.UTF_8);
                    out.write(line.replace(FIXTURE, "****").getBytes(StandardCharsets.UTF_8));
                }
            };
        }
    }

    public static final class WriteProbeOnAgent extends Step {
        @DataBoundConstructor
        public WriteProbeOnAgent() {}

        @Override
        public StepExecution start(StepContext context) {
            return new AgentExecution(context);
        }

        @TestExtension
        public static final class DescriptorImpl extends StepDescriptor {
            @Override
            public String getFunctionName() {
                return "writeProbeOnAgent";
            }

            @Override
            public Set<? extends Class<?>> getRequiredContext() {
                return Set.of(FilePath.class, TaskListener.class);
            }
        }
    }

    private static final class AgentExecution extends SynchronousNonBlockingStepExecution<Void> {
        private static final long serialVersionUID = 1L;

        AgentExecution(StepContext context) {
            super(context);
        }

        @Override
        protected Void run() throws Exception {
            getContext().get(FilePath.class).getChannel().call(new AgentMessage(getContext().get(TaskListener.class)));
            return null;
        }
    }

    private static final class AgentMessage extends MasterToSlaveCallable<Void, RuntimeException> {
        private static final long serialVersionUID = 1L;
        private final TaskListener listener;

        AgentMessage(TaskListener listener) {
            this.listener = listener;
        }

        @Override
        public Void call() {
            if (JenkinsJVM.isJenkinsJVM()) {
                throw new IllegalStateException("The test must use an actual agent JVM");
            }
            var logger = listener.getLogger();
            logger.println("remote-listener=" + FIXTURE);
            logger.flush();
            return null;
        }
    }

    public static final class WaitForProbeRestart extends Step {
        @DataBoundConstructor
        public WaitForProbeRestart() {}

        @Override
        public StepExecution start(StepContext context) {
            return new RestartExecution(context);
        }

        @TestExtension
        public static final class DescriptorImpl extends StepDescriptor {
            @Override
            public String getFunctionName() {
                return "waitForProbeRestart";
            }

            @Override
            public Set<? extends Class<?>> getRequiredContext() {
                return Set.of(TaskListener.class);
            }
        }
    }

    private static final class RestartExecution extends StepExecution {
        private static final long serialVersionUID = 1L;

        RestartExecution(StepContext context) {
            super(context);
        }

        @Override
        public boolean start() throws Exception {
            getContext().get(TaskListener.class).getLogger().println("waiting-for-controller-restart");
            return false;
        }

        @Override
        public void onResume() {
            getContext().onSuccess(null);
        }
    }
}
