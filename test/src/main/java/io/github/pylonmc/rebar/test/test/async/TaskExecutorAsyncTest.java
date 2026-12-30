package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.RunningTask;
import io.github.pylonmc.rebar.async.TaskChain;
import io.github.pylonmc.rebar.async.TaskExecutor;
import io.github.pylonmc.rebar.test.base.AsyncTest;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import kotlin.Unit;
import org.bukkit.Bukkit;

import static org.assertj.core.api.Assertions.assertThat;

public class TaskExecutorAsyncTest extends AsyncTest {

    @Override
    protected void test() {
        TaskExecutor executor = AsyncTestSupport.newExecutor();
        try {
            // Async tasks do not run on the main thread, and results flow back to sync tasks
            AtomicBoolean asyncRan = new AtomicBoolean();
            AtomicBoolean syncRan = new AtomicBoolean();
            RunningTask<Integer> mixed = executor.schedule(TaskChain.<Integer>builder()
                    .thenApplyAsync(context -> {
                        assertThat(Bukkit.isPrimaryThread()).isFalse();
                        asyncRan.set(true);
                        return 41;
                    })
                    .thenApplySync(context -> {
                        assertThat(Bukkit.isPrimaryThread()).isTrue();
                        syncRan.set(true);
                        return context.getValue() + 1;
                    })
                    .build());

            assertThat(mixed.join()).isTrue();
            assertThat(mixed.getFuture().join()).isEqualTo(42);
            assertThat(asyncRan).isTrue();
            assertThat(syncRan).isTrue();

            // Convenience runAsync runs off the main thread
            AtomicBoolean convenienceRan = new AtomicBoolean();
            CompletableFuture<Void> convenience = new CompletableFuture<>();
            RunningTask<Unit> asyncTask = executor.runAsync(context -> {
                assertThat(Bukkit.isPrimaryThread()).isFalse();
                convenienceRan.set(true);
                convenience.complete(null);
            });
            AsyncTestSupport.await(convenience);
            assertThat(asyncTask.join()).isTrue();
            assertThat(convenienceRan).isTrue();

            // Delayed async tasks wait before running off the main thread
            AtomicBoolean delayedRan = new AtomicBoolean();
            RunningTask<Unit> delayed = executor.runAsync(3, context -> {
                assertThat(Bukkit.isPrimaryThread()).isFalse();
                delayedRan.set(true);
            });
            assertThat(delayed.join()).isTrue();
            assertThat(delayedRan).isTrue();

            // The async executor can be replaced
            ExecutorService custom = Executors.newSingleThreadExecutor(runnable -> new Thread(runnable, "rebar-async-test"));
            try {
                executor.setAsyncExecutor(custom);
                AtomicReference<String> threadName = new AtomicReference<>();
                CompletableFuture<Void> customRan = new CompletableFuture<>();
                RunningTask<Unit> customTask = executor.runAsync(context -> {
                    threadName.set(Thread.currentThread().getName());
                    customRan.complete(null);
                });
                AsyncTestSupport.await(customRan);
                assertThat(customTask.join()).isTrue();
                assertThat(threadName.get()).isEqualTo("rebar-async-test");
            } finally {
                custom.shutdownNow();
            }
        } finally {
            AsyncTestSupport.cleanup(executor);
        }
    }
}
