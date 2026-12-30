package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.TaskExecutor;
import io.github.pylonmc.rebar.async.TaskScope;
import io.github.pylonmc.rebar.async.scopes.PluginTaskScope;
import io.github.pylonmc.rebar.test.RebarTest;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.bukkit.event.server.PluginDisableEvent;

final class AsyncTestSupport {

    private AsyncTestSupport() {}

    static TaskExecutor newExecutor() {
        return new TaskExecutor(new PluginTaskScope(RebarTest.instance()));
    }

    static void cleanup(TaskExecutor executor) {
        TaskScope scope = executor.getScope();
        executor.cancel();
        if (scope instanceof PluginTaskScope pluginScope) {
            PluginDisableEvent.getHandlerList().unregister(pluginScope);
        }
    }

    static void await(CompletableFuture<?> future) {
        future.orTimeout(5, TimeUnit.SECONDS).join();
    }

    static final class MutableTaskScope implements TaskScope {
        volatile boolean shouldCancel;

        @Override
        public boolean getShouldCancel() {
            return shouldCancel;
        }
    }
}
