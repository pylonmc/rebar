package io.github.pylonmc.rebar.async

import io.github.pylonmc.rebar.util.asImmutableList
import java.util.function.Consumer
import java.util.function.Function

class TaskChain<@Suppress("unused") /* used by TaskExecutor.schedule for type safety */ R> private constructor(val tasks: List<Task<*, *>>) {

    class Builder<I> private constructor(private val task: Task<*, I>, private val previous: Builder<*>?) {

        fun thenDelay(ticks: Long): Builder<I> {
            require(ticks >= 0) { "Ticks must be positive" }
            if (ticks == 0L) {
                // due to the dummy function introducing a single tick of delay, if we have 0 delay we just treat this call as a nop
                // otherwise we reduce the delay by 1 to account for the single tick it takes to schedule the next function
                return this
            }
            return Builder(Task.create<I, I>(false, ticks - 1) { it.value }, this)
        }

        fun thenRunSync(block: Consumer<TaskContext<I>>) = thenRun(false, block)
        fun thenRunAsync(block: Consumer<TaskContext<I>>) = thenRun(true, block)
        fun thenRun(async: Boolean, block: Consumer<TaskContext<I>>) = thenApply(async) { it.also(block::accept).value }

        fun <O> thenApplySync(function: Function<TaskContext<I>, O>) = thenApply(false, function)
        fun <O> thenApplyAsync(function: Function<TaskContext<I>, O>) = thenApply(true, function)
        fun <O> thenApply(async: Boolean, function: Function<TaskContext<I>, O>) = Builder(Task.create(async, 0, function), this)

        private fun buildTaskList(): MutableList<Task<*, *>> {
            val tasks = mutableListOf<Task<*, *>>()
            var link: Builder<*>? = this
            while (link != null) {
                tasks.add(link.task)
                link = link.previous
            }
            tasks.removeLast() // first task is always a dummy
            tasks.reverse()
            return tasks
        }

        fun build() = TaskChain<I>(buildTaskList().asImmutableList())

        fun buildRepeating(): TaskChain<I> {
            val tasks = buildTaskList()
            val chain = TaskChain<I>(tasks.asImmutableList())
            // modify the last task so it reschedules on the appropriate thread
            val lastTask = tasks.last()
            tasks[tasks.lastIndex] =
                Task.create(lastTask.async, lastTask.delay) { context -> lastTask.function.apply(context).also { context.executor.schedule(chain) } }
            return chain
        }

        companion object {
            @JvmName("AAAAAAAAAAAAAAAAAAAAAAAaa")
            @JvmSynthetic
            internal fun create() = Builder(Task.create<Unit, Unit>(false, 0) { }, null)
        }
    }

    class Task<I, O> private constructor(val async: Boolean, val delay: Long, val function: Function<TaskContext<I>, O>) {
        companion object {
            @JvmName("stupidstudpistupid")
            @JvmSynthetic
            internal fun <I, O> create(async: Boolean, delay: Long, function: Function<TaskContext<I>, O>) = Task(async, delay, function)
        }
    }

    companion object {
        @JvmStatic
        fun builder(): Builder<Unit> = Builder.create()
    }
}