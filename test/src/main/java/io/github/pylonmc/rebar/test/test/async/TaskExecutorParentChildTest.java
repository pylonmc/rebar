package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.RunningTask;
import io.github.pylonmc.rebar.async.TaskExecutor;
import io.github.pylonmc.rebar.test.base.AsyncTest;
import io.github.pylonmc.rebar.test.util.TestUtil;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import kotlin.Unit;

import static org.assertj.core.api.Assertions.assertThat;

public class TaskExecutorParentChildTest extends AsyncTest {

    @Override
    protected void test() {
        TaskExecutor parent = AsyncTestSupport.newExecutor();
        try {
            // Child executors are ticked by their parent
            AsyncTestSupport.MutableTaskScope childScope = new AsyncTestSupport.MutableTaskScope();
            TaskExecutor child = new TaskExecutor(parent, childScope);
            assertThat(child.getScope()).isSameAs(childScope);

            TaskExecutor inheritedChild = new TaskExecutor(parent);
            assertThat(inheritedChild.getScope()).isSameAs(parent.getScope());

            AtomicInteger childRuns = new AtomicInteger();
            CompletableFuture<Void> childReached = new CompletableFuture<>();
            RunningTask<?> childRepeating = child.repeatSync(1, context -> {
                if (childRuns.incrementAndGet() >= 2) {
                    childReached.complete(null);
                }
            });
            AsyncTestSupport.await(childReached);
            assertThat(childRuns.get()).isGreaterThanOrEqualTo(2);

            // The child scope cancels the child executor and its task
            childScope.shouldCancel = true;
            TestUtil.sleepTicks(3).join();
            assertThat(child.isCancelled()).isTrue();
            assertThat(childRepeating.getFuture().isCancelled()).isTrue();
            assertThat(childRepeating.join()).isFalse();

            // Cancelling a child does not cancel the parent
            TaskExecutor secondChild = new TaskExecutor(parent, new AsyncTestSupport.MutableTaskScope());
            AtomicBoolean childTaskRan = new AtomicBoolean();
            RunningTask<Unit> childTask = secondChild.runSync(20, context -> childTaskRan.set(true));
            AtomicBoolean parentTaskRan = new AtomicBoolean();
            CompletableFuture<Void> parentReached = new CompletableFuture<>();
            RunningTask<Unit> parentTask = parent.runSync(context -> {
                parentTaskRan.set(true);
                parentReached.complete(null);
            });
            AsyncTestSupport.await(parentReached);
            assertThat(parentTask.join()).isTrue();
            assertThat(parentTaskRan).isTrue();

            secondChild.cancel();
            assertThat(parent.isCancelled()).isFalse();
            assertThat(parentTaskRan).isTrue();
            assertThat(childTask.join()).isFalse();
            assertThat(childTaskRan).isFalse();

            // Cancelling the parent cancels all remaining children
            TaskExecutor thirdChild = new TaskExecutor(parent, new AsyncTestSupport.MutableTaskScope());
            AtomicBoolean thirdRan = new AtomicBoolean();
            RunningTask<Unit> thirdTask = thirdChild.runSync(20, context -> thirdRan.set(true));

            parent.cancel();
            assertThat(thirdChild.isCancelled()).isTrue();
            assertThat(thirdTask.getFuture().isCancelled()).isTrue();
            assertThat(thirdTask.join()).isFalse();

            TestUtil.sleepTicks(25).join();
            assertThat(thirdRan).isFalse();
        } finally {
            AsyncTestSupport.cleanup(parent);
        }
    }
}
