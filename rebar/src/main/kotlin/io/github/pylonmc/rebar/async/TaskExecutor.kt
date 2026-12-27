@file:OptIn(ExperimentalAtomicApi::class)

package io.github.pylonmc.rebar.async

import org.bukkit.Bukkit
import org.bukkit.scheduler.BukkitTask
import java.util.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.function.Function
import kotlin.concurrent.atomics.*

class TaskExecutor {

    val scope: TaskScope

    private val parent: TaskExecutor?

    private val children = Collections.synchronizedList(mutableListOf<TaskExecutor>())

    private val ticker: BukkitTask?
    private val asyncExecutor = Executors.newCachedThreadPool()

    constructor(scope: PluginTaskScope) {
        this.parent = null
        this.scope = scope
        this.ticker = Bukkit.getScheduler().runTaskTimer(scope.plugin, ::tick, 0, 1)
    }

    @JvmOverloads
    constructor(parent: TaskExecutor, scope: TaskScope? = null) {
        this.parent = parent
        this.scope = scope ?: parent.scope
        this.ticker = null
        parent.children.add(this)
    }

    private val syncTaskWheel = TimingWheel<Runnable>(20 * 5)
    private var tick = AtomicLong(0)

    private var isCancelledAtomic = AtomicBoolean(false)
    val isCancelled: Boolean get() = isCancelledAtomic.load()

    private fun tick() {
        if (scope.shouldCancel) {
            cancel()
            return
        }
        for (runnable in syncTaskWheel.getAndRemoveEntriesFor(tick.fetchAndIncrement())) {
            runnable.run()
        }
    }

    private fun scheduleNextTask(state: TaskChainState) {
        if (isCancelled) return
        val task = state.chain.tasks[state.step.fetchAndIncrement()]
        val runnable = Runnable {
            try {
                val value = state.value.load()

                @Suppress("UNCHECKED_CAST")
                val result = (task.function as Function<Any?, Any?>).apply(value)

                if (state.isComplete) {
                    state.future.complete(result)
                } else {
                    state.value.store(result)
                    scheduleNextTask(state)
                }
            } catch (e: Throwable) {
                state.future.completeExceptionally(e)
            }
        }
        if (task.async) {
            check(task.delay == 0L) { "Delayed task cannot be async" }
            asyncExecutor.submit(runnable)
        } else {
            syncTaskWheel.schedule(runnable, tick.load() + task.delay)
        }
    }

    fun cancel() {
        if (!isCancelledAtomic.compareAndSet(expectedValue = false, newValue = true)) return
        ticker?.cancel()
        asyncExecutor.shutdownNow()
        syncTaskWheel.clear()
        for (child in children.toList()) {
            child.cancel()
        }
        parent?.children?.remove(this)
    }

    fun <R> schedule(chain: TaskChain<R>): CompletableFuture<R> {
        val future = CompletableFuture<R>()

        @Suppress("UNCHECKED_CAST") // safety guaranteed by the task chain builder
        if (chain.tasks.isEmpty()) {
            future.complete(Unit as R?)
        } else {
            val state = TaskChainState(chain, future as CompletableFuture<Any?>)
            scheduleNextTask(state)
        }

        return future
    }

    private class TaskChainState(val chain: TaskChain<*>, val future: CompletableFuture<Any?>) {
        val step = AtomicInt(0)
        val value = AtomicReference<Any?>(Unit)
        val isComplete: Boolean get() = step.load() >= chain.tasks.size
    }
}

private class TimingWheel<E>(size: Int) {

    private val wheel = Array<MutableList<Entry>>(size) { mutableListOf() }

    @Synchronized
    fun getAndRemoveEntriesFor(time: Long): List<E> {
        val bucket = wheel[wheelIndex(time)]
        val entries = mutableListOf<E>()
        for (i in bucket.size - 1 downTo 0) {
            val entry = bucket[i]
            if (entry.scheduledTime > time) continue
            entries.add(entry.entry)
            bucket.removeAt(i)
        }
        return entries
    }

    @Synchronized
    fun schedule(entry: E, time: Long) {
        wheel[wheelIndex(time)].add(Entry(entry, time))
    }

    @Synchronized
    fun clear() {
        for (bucket in wheel) {
            bucket.clear()
        }
    }

    private fun wheelIndex(time: Long) = (time % wheel.size).toInt()

    private inner class Entry(val entry: E, val scheduledTime: Long)
}