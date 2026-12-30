package io.github.pylonmc.rebar.async

import java.util.*

@ConsistentCopyVisibility
data class TaskContext<T> private constructor(val executor: TaskExecutor, val id: UUID, val value: T) {

    fun cancelThisTask() {
        executor.cancelTask(id)
    }

    companion object {
        @JvmSynthetic
        internal fun <T> create(executor: TaskExecutor, id: UUID, value: T) = TaskContext(executor, id, value)
    }
}