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

public class TaskExecutorCancelTest extends AsyncTest {

    @Override
    protected void test() {
        TaskExecutor executor = AsyncTestSupport.newExecutor();
        try {
            // Cancelling a single task cancels its future and prevents it from running
            AtomicBoolean cancelledRan = new AtomicBoolean();
            RunningTask<Unit> cancelled = executor.runSync(20, context -> cancelledRan.set(true));
            cancelled.cancel();
            assertThat(cancelled.join()).isFalse();
            assertThat(cancelled.getFuture().isCancelled()).isTrue();

            // Other tasks are unaffected
            AtomicBoolean otherRan = new AtomicBoolean();
            CompletableFuture<Void> other = new CompletableFuture<>();
            RunningTask<Unit> otherTask = executor.runSync(context -> {
                otherRan.set(true);
                other.complete(null);
            });
            AsyncTestSupport.await(other);
            assertThat(otherTask.join()).isTrue();
            assertThat(otherRan).isTrue();

            TestUtil.sleepTicks(25).join();
            assertThat(cancelledRan).isFalse();

            // Cancelling the executor cancels all pending futures and stops repeating tasks
            AtomicBoolean pendingRan = new AtomicBoolean();
            AtomicInteger repeatCount = new AtomicInteger();
            RunningTask<Unit> pending = executor.runSync(20, context -> pendingRan.set(true));
            RunningTask<?> repeating = executor.repeatSync(2, context -> repeatCount.incrementAndGet());

            executor.cancel();
            assertThat(executor.isCancelled()).isTrue();
            assertThat(pending.getFuture().isCancelled()).isTrue();
            assertThat(pending.join()).isFalse();
            assertThat(repeating.getFuture().isCancelled()).isTrue();
            assertThat(repeating.join()).isFalse();

            // Cancelling is idempotent
            executor.cancel();

            TestUtil.sleepTicks(10).join();
            assertThat(pendingRan).isFalse();
            assertThat(repeatCount.get()).isZero();
        } finally {
            AsyncTestSupport.cleanup(executor);
        }
    }
}
