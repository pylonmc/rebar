package io.github.pylonmc.rebar.async

import java.util.*
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture

class RunningTask<T> private constructor(val executor: TaskExecutor, val id: UUID, val future: CompletableFuture<T>) {
    fun cancel() {
        executor.cancelTask(id)
    }

    fun join(): Boolean {
        try {
            future.join()
            return true
        } catch (e: CancellationException) {
            return false
        }
    }

    companion object {
        @JvmSynthetic
        internal fun <T> create(executor: TaskExecutor, id: UUID, future: CompletableFuture<T>) = RunningTask<T>(executor, id, future)
    }
}