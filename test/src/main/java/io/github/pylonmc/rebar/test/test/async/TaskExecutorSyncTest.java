package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.RunningTask;
import io.github.pylonmc.rebar.async.TaskChain;
import io.github.pylonmc.rebar.async.TaskContext;
import io.github.pylonmc.rebar.async.TaskExecutor;
import io.github.pylonmc.rebar.test.base.AsyncTest;
import io.github.pylonmc.rebar.test.util.TestUtil;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import kotlin.Unit;
import org.bukkit.Bukkit;

import static org.assertj.core.api.Assertions.assertThat;

public class TaskExecutorSyncTest extends AsyncTest {

    @Override
    protected void test() {
        TaskExecutor executor = AsyncTestSupport.newExecutor();
        try {
            // Empty chains complete immediately without running anything
            RunningTask<Unit> empty = executor.schedule(TaskChain.<Unit>builder().build());
            assertThat(empty.getId()).isEqualTo(new UUID(0, 0));
            assertThat(empty.getFuture().isDone()).isTrue();
            assertThat(empty.join()).isTrue();

            // Synchronous tasks run on the main thread and can transform values
            AtomicBoolean firstRan = new AtomicBoolean();
            AtomicBoolean secondRan = new AtomicBoolean();
            AtomicReference<TaskContext<Integer>> contextRef = new AtomicReference<>();
            RunningTask<Integer> chain = executor.schedule(TaskChain.<Integer>builder()
                    .thenApplySync(context -> {
                        assertThat(Bukkit.isPrimaryThread()).isTrue();
                        assertThat(context.getExecutor()).isSameAs(executor);
                        assertThat(context.getId()).isNotNull();
                        assertThat(context.getValue()).isEqualTo(Unit.INSTANCE);
                        firstRan.set(true);
                        return 7;
                    })
                    .thenApplySync(context -> {
                        assertThat(Bukkit.isPrimaryThread()).isTrue();
                        assertThat(context.getValue()).isEqualTo(7);
                        contextRef.set(context);
                        secondRan.set(true);
                        return context.getValue() + 35;
                    })
                    .build());

            assertThat(chain.join()).isTrue();
            assertThat(chain.getFuture().join()).isEqualTo(42);
            assertThat(firstRan).isTrue();
            assertThat(secondRan).isTrue();
            assertThat(contextRef.get().getId()).isEqualTo(chain.getId());

            // Convenience runSync runs on the main thread
            AtomicBoolean ran = new AtomicBoolean();
            CompletableFuture<Void> convenience = new CompletableFuture<>();
            RunningTask<Unit> syncTask = executor.runSync(context -> {
                assertThat(Bukkit.isPrimaryThread()).isTrue();
                ran.set(true);
                convenience.complete(null);
            });
            AsyncTestSupport.await(convenience);
            assertThat(syncTask.join()).isTrue();
            assertThat(ran).isTrue();

            // Delayed runSync actually waits before running
            int scheduledTick = Bukkit.getCurrentTick();
            AtomicInteger ranTick = new AtomicInteger(-1);
            RunningTask<Unit> delayed = executor.runSync(5, context -> {
                assertThat(Bukkit.isPrimaryThread()).isTrue();
                ranTick.set(Bukkit.getCurrentTick());
            });
            assertThat(delayed.join()).isTrue();
            assertThat(ranTick.get() - scheduledTick).isBetween(4, 8);

            // thenRunSync sees the value from the previous step
            AtomicReference<Integer> seenValue = new AtomicReference<>();
            RunningTask<Integer> run = executor.schedule(TaskChain.<Integer>builder()
                    .thenApplySync(context -> 11)
                    .thenRunSync(context -> seenValue.set(context.getValue()))
                    .build());
            assertThat(run.join()).isTrue();
            assertThat(seenValue.get()).isEqualTo(11);

            // Waiting for ticks works while the test thread is blocked
            TestUtil.sleepTicks(2).join();
        } finally {
            AsyncTestSupport.cleanup(executor);
        }
    }
}
