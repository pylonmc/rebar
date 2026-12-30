package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.RunningTask;
import io.github.pylonmc.rebar.async.TaskChain;
import io.github.pylonmc.rebar.async.TaskExecutor;
import io.github.pylonmc.rebar.test.base.AsyncTest;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicBoolean;
import kotlin.Unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class TaskExecutorErrorTest extends AsyncTest {

    @Override
    protected void test() {
        TaskExecutor executor = AsyncTestSupport.newExecutor();
        try {
            // Exceptions complete the future exceptionally and stop the rest of the chain
            RuntimeException expected = new RuntimeException("throws as part of test");
            AtomicBoolean afterFailure = new AtomicBoolean();
            RunningTask<Unit> failing = executor.schedule(TaskChain.<Unit>builder()
                    .thenRunSync(context -> {
                        throw expected;
                    })
                    .thenRunSync(context -> afterFailure.set(true))
                    .build());

            assertThatThrownBy(failing::join)
                    .isInstanceOf(CompletionException.class)
                    .hasCause(expected);
            assertThat(afterFailure).isFalse();

            // The executor remains usable after a failing task
            AtomicBoolean afterRecovery = new AtomicBoolean();
            CompletableFuture<Void> recovered = new CompletableFuture<>();
            RunningTask<Unit> recoveryTask = executor.runSync(context -> {
                afterRecovery.set(true);
                recovered.complete(null);
            });
            AsyncTestSupport.await(recovered);
            assertThat(recoveryTask.join()).isTrue();
            assertThat(afterRecovery).isTrue();

            // CancellationException cancels the future without running later steps
            AtomicBoolean afterCancellation = new AtomicBoolean();
            RunningTask<Unit> cancelled = executor.schedule(TaskChain.<Unit>builder()
                    .thenRunSync(context -> {
                        throw new CancellationException("cancelled by task");
                    })
                    .thenRunSync(context -> afterCancellation.set(true))
                    .build());

            assertThat(cancelled.join()).isFalse();
            assertThat(cancelled.getFuture().isCancelled()).isTrue();
            assertThat(afterCancellation).isFalse();

            // A task can cancel itself through its context
            AtomicBoolean afterSelfCancel = new AtomicBoolean();
            RunningTask<Integer> selfCancelled = executor.schedule(TaskChain.<Integer>builder()
                    .thenApplySync(context -> {
                        context.cancelThisTask();
                        return 1;
                    })
                    .thenRunSync(context -> afterSelfCancel.set(true))
                    .build());

            assertThat(selfCancelled.join()).isFalse();
            assertThat(selfCancelled.getFuture().isCancelled()).isTrue();
            assertThat(afterSelfCancel).isFalse();
        } finally {
            AsyncTestSupport.cleanup(executor);
        }
    }
}
