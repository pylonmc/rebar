package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.RunningTask;
import io.github.pylonmc.rebar.async.TaskChain;
import io.github.pylonmc.rebar.async.TaskExecutor;
import io.github.pylonmc.rebar.test.base.AsyncTest;
import io.github.pylonmc.rebar.test.util.TestUtil;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import kotlin.Unit;
import org.bukkit.Bukkit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class TaskExecutorRepeatTest extends AsyncTest {

    @Override
    protected void test() {
        TaskExecutor executor = AsyncTestSupport.newExecutor();
        try {
            // Empty repeating chains are cancelled immediately
            RunningTask<?> empty = executor.scheduleRepeating(TaskChain.builder().build());
            assertThat(empty.getFuture().isCancelled()).isTrue();
            assertThat(empty.join()).isFalse();

            // Repeating sync tasks run repeatedly on the main thread
            AtomicInteger syncRuns = new AtomicInteger();
            CompletableFuture<Void> syncReached = new CompletableFuture<>();
            RunningTask<?> repeatingSync = executor.repeatSync(1, context -> {
                assertThat(Bukkit.isPrimaryThread()).isTrue();
                if (syncRuns.incrementAndGet() >= 3) {
                    syncReached.complete(null);
                }
            });
            AsyncTestSupport.await(syncReached);
            assertThat(syncRuns.get()).isGreaterThanOrEqualTo(3);

            repeatingSync.cancel();
            assertThat(repeatingSync.join()).isFalse();
            int syncCountAfterCancel = syncRuns.get();
            TestUtil.sleepTicks(5).join();
            assertThat(syncRuns.get()).isEqualTo(syncCountAfterCancel);

            // Repeating async tasks run repeatedly off the main thread
            AtomicInteger asyncRuns = new AtomicInteger();
            CompletableFuture<Void> asyncReached = new CompletableFuture<>();
            RunningTask<?> repeatingAsync = executor.repeatAsync(1, context -> {
                assertThat(Bukkit.isPrimaryThread()).isFalse();
                if (asyncRuns.incrementAndGet() >= 3) {
                    asyncReached.complete(null);
                }
            });
            AsyncTestSupport.await(asyncReached);
            assertThat(asyncRuns.get()).isGreaterThanOrEqualTo(3);

            repeatingAsync.cancel();
            assertThat(repeatingAsync.join()).isFalse();
            int asyncCountAfterCancel = asyncRuns.get();
            TestUtil.sleepTicks(5).join();
            assertThat(asyncRuns.get()).isEqualTo(asyncCountAfterCancel);

            // Repeating chains reset their value and step between iterations
            AtomicInteger iterationRuns = new AtomicInteger();
            CompletableFuture<Void> iterationReached = new CompletableFuture<>();
            RunningTask<?> repeatingChain = executor.scheduleRepeating(TaskChain.<Integer>builder()
                    .thenApplySync(context -> {
                        assertThat(context.getValue()).isEqualTo(Unit.INSTANCE);
                        return 5;
                    })
                    .thenRunSync(context -> {
                        assertThat(context.getValue()).isEqualTo(5);
                        if (iterationRuns.incrementAndGet() >= 3) {
                            iterationReached.complete(null);
                        }
                    })
                    .thenDelay(1)
                    .build());
            AsyncTestSupport.await(iterationReached);
            assertThat(iterationRuns.get()).isGreaterThanOrEqualTo(3);
            repeatingChain.cancel();
            assertThat(repeatingChain.join()).isFalse();

            // A failing repeating task stops repeating and completes exceptionally
            AtomicInteger failureRuns = new AtomicInteger();
            CompletableFuture<Void> failed = new CompletableFuture<>();
            RunningTask<?> failing = executor.repeatSync(1, context -> {
                if (failureRuns.incrementAndGet() == 2) {
                    AssertionError error = new AssertionError("thrown as part of test");
                    failed.completeExceptionally(error);
                    throw error;
                }
            });
            assertThatThrownBy(() -> AsyncTestSupport.await(failed))
                    .isInstanceOf(CompletionException.class)
                    .hasCauseInstanceOf(AssertionError.class);
            assertThatThrownBy(failing::join)
                    .isInstanceOf(CompletionException.class)
                    .hasCauseInstanceOf(AssertionError.class);

            int failureCountAfterFailure = failureRuns.get();
            TestUtil.sleepTicks(5).join();
            assertThat(failureRuns.get()).isEqualTo(failureCountAfterFailure);
        } finally {
            AsyncTestSupport.cleanup(executor);
        }
    }
}
