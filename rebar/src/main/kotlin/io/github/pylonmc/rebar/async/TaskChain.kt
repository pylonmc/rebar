package io.github.pylonmc.rebar.async

import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Supplier

class TaskChain<@Suppress("unused") /* used by TaskExecutor.schedule for type safety */ R> private constructor(val tasks: List<Task<*, *>>) {

    class Builder<I> private constructor(private val task: Task<*, I>, private val previous: Builder<*>?) {

        private fun <O> link(async: Boolean = false, function: Function<I, O>) = Builder(Task.create(async, 0, function), this)

        fun delay(ticks: Long): Builder<I> {
            require(ticks >= 0) { "Ticks must be positive" }
            if (ticks == 0L) {
                // due to the dummy function introducing a single tick of delay, if we have 0 delay we just treat this call as a nop
                // otherwise we reduce the delay by 1 to account for the single tick it takes to schedule the next function
                return this
            }
            return Builder(Task.create<I, I>(false, ticks - 1, Function.identity()), this)
        }

        fun thenRun(async: Boolean, runnable: Runnable) = link(async) { runnable.run() }
        fun thenRunSync(runnable: Runnable) = thenRun(false, runnable)
        fun thenRunAsync(runnable: Runnable) = thenRun(true, runnable)

        fun thenAccept(async: Boolean, consumer: Consumer<I>) = link(async) { consumer.accept(it) }
        fun thenAcceptSync(consumer: Consumer<I>) = thenAccept(false, consumer)
        fun thenAcceptAsync(consumer: Consumer<I>) = thenAccept(true, consumer)

        fun <O> thenSupply(async: Boolean, supplier: Supplier<O>) = link(async) { supplier.get() }
        fun <O> thenSupplySync(supplier: Supplier<O>) = thenSupply(false, supplier)
        fun <O> thenSupplyAsync(supplier: Supplier<O>) = thenSupply(true, supplier)

        fun <O> thenApply(async: Boolean, function: Function<I, O>) = link(async, function)
        fun <O> thenApplySync(function: Function<I, O>) = thenApply(false, function)
        fun <O> thenApplyAsync(function: Function<I, O>) = thenApply(true, function)

        fun build(): TaskChain<I> {
            val tasks = mutableListOf<Task<*, *>>()
            var link: Builder<*>? = this
            while (link != null) {
                tasks.add(link.task)
                link = link.previous
            }
            tasks.removeLast() // first task is always a dummy
            return TaskChain(tasks.asReversed())
        }

        companion object {
            @JvmName("AAAAAAAAAAAAAAAAAAAAAAAaa")
            @JvmSynthetic
            internal fun create() = Builder(Task.create<Unit, Unit>(false, 0) { }, null)
        }
    }

    class Task<I, O> private constructor(val async: Boolean, val delay: Long, val function: Function<I, O>) {
        companion object {
            @JvmName("stupidstudpistupid")
            @JvmSynthetic
            internal fun <I, O> create(async: Boolean, delay: Long, function: Function<I, O>) = Task(async, delay, function)
        }
    }

    companion object {
        @JvmStatic
        fun builder(): Builder<Unit> = Builder.create()
    }
}