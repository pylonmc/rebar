package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.RunningTask;
import io.github.pylonmc.rebar.async.TaskChain;
import io.github.pylonmc.rebar.async.TaskExecutor;
import io.github.pylonmc.rebar.test.base.AsyncTest;
import io.github.pylonmc.rebar.test.util.TestUtil;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

public class TaskExecutorTaskCancelByContextTest extends AsyncTest {

    @Override
    protected void test() {
        TaskExecutor executor = AsyncTestSupport.newExecutor();
        try {
            // Cancellation from an async task cancels a delayed continuation and its future
            AtomicBoolean continuationRan = new AtomicBoolean();
            CompletableFuture<Void> started = new CompletableFuture<>();
            RunningTask<?> task = executor.schedule(TaskChain.<String>builder()
                    .thenRunAsync(context -> {
                        started.complete(null);
                        context.cancelThisTask();
                    })
                    .thenDelay(5)
                    .thenRunSync(context -> continuationRan.set(true))
                    .build());

            AsyncTestSupport.await(started);
            assertThat(task.join()).isFalse();
            assertThat(task.getFuture().isCancelled()).isTrue();
            TestUtil.sleepTicks(10).join();
            assertThat(continuationRan).isFalse();
        } finally {
            AsyncTestSupport.cleanup(executor);
        }
    }
}
