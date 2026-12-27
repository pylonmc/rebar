@file:OptIn(ExperimentalAtomicApi::class)

package io.github.pylonmc.rebar.async

import org.bukkit.Bukkit
import org.bukkit.scheduler.BukkitTask
import java.util.*
import java.util.concurrent.*
import java.util.function.Function
import java.util.logging.Level
import kotlin.concurrent.atomics.*

class TaskExecutor {

    val scope: TaskScope

    private val parent: TaskExecutor?

    private val children = Collections.synchronizedSet(Collections.newSetFromMap<TaskExecutor>(WeakHashMap()))

    private val ticker: BukkitTask?
    private var asyncExecutor = Executors.newCachedThreadPool()

    fun setAsyncExecutor(executor: ExecutorService) {
        asyncExecutor.shutdownNow()
        this.asyncExecutor = executor
    }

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

    private val states = Collections.newSetFromMap<TaskChainState>(ConcurrentHashMap())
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
        if (isCancelled || state !in states) return
        val task = state.chain.tasks[state.step.fetchAndIncrement()]
        val runnable = Runnable {
            try {
                val value = state.value.load()

                @Suppress("UNCHECKED_CAST")
                val result = (task.function as Function<Any?, Any?>).apply(value)

                if (state.isComplete) {
                    if (state.future == null) {
                        // repeating task
                        state.value.store(Unit)
                        state.step.store(0)
                        scheduleNextTask(state)
                    } else {
                        state.future.complete(result)
                        states.remove(state)
                    }
                } else {
                    state.value.store(result)
                    scheduleNextTask(state)
                }
            } catch (_: CancellationException) {
                state.future?.cancel(true)
                states.remove(state)
            } catch (e: Throwable) {
                states.remove(state)
                reportError(e)
            }
        }
        if (task.async) {
            check(task.delay == 0L) { "Delayed task cannot be async" }
            asyncExecutor.submit(runnable)
        } else {
            syncTaskWheel.schedule(runnable, tick.load() + task.delay)
        }
    }

    private fun reportError(error: Throwable) {
        if (parent != null) {
            parent.reportError(error)
        } else {
            (scope as PluginTaskScope).plugin.logger.log(Level.SEVERE, "Error when executing a task chain", error)
        }
    }

    fun cancel() {
        if (!isCancelledAtomic.compareAndSet(expectedValue = false, newValue = true)) return
        ticker?.cancel()
        asyncExecutor.shutdownNow()
        syncTaskWheel.clear()
        states.clear()
        for (child in children.toList()) {
            child.cancel()
        }
        parent?.children?.remove(this)
    }

    fun cancelTask(id: UUID) {
        states.removeIf { it.id == id }
    }

    fun <R> schedule(chain: TaskChain<R>): RunningTask<R> {
        val future = CompletableFuture<R>()

        @Suppress("UNCHECKED_CAST") // safety guaranteed by the task chain builder
        val id = if (chain.tasks.isEmpty()) {
            future.complete(Unit as R)
            UUID(0, 0)
        } else {
            val state = TaskChainState(chain, future as CompletableFuture<Any?>)
            states.add(state)
            scheduleNextTask(state)
            state.id
        }

        return RunningTask.create(this, id, future)
    }

    fun scheduleRepeating(chain: TaskChain<*>): RunningTask<Unit> {
        val id = if (chain.tasks.isEmpty()) {
            UUID(0, 0)
        } else {
            val state = TaskChainState(chain, null)
            scheduleNextTask(state)
            state.id
        }
        return RunningTask.create(this, id, CompletableFuture.completedFuture(Unit))
    }

    fun runSync(delay: Long, task: Runnable) = schedule(TaskChain.builder().delay(delay).thenRunSync(task).build())
    fun runSync(task: Runnable) = runSync(0, task)

    fun runAsync(delay: Long, task: Runnable) = schedule(TaskChain.builder().delay(delay).thenRunAsync(task).build())
    fun runAsync(task: Runnable) = runAsync(0, task)

    fun repeatSync(interval: Long, task: Runnable) = scheduleRepeating(TaskChain.builder().thenRunSync(task).delay(interval).build())
    fun repeatAsync(interval: Long, task: Runnable) = scheduleRepeating(TaskChain.builder().thenRunAsync(task).delay(interval).build())

    class RunningTask<T> private constructor(val executor: TaskExecutor, val id: UUID, val future: CompletableFuture<T>) {
        fun cancel() {
            executor.cancelTask(id)
        }

        companion object {
            @JvmSynthetic
            internal fun <T> create(executor: TaskExecutor, id: UUID, future: CompletableFuture<T>) = RunningTask<T>(executor, id, future)
        }
    }

    private class TaskChainState(val chain: TaskChain<*>, val future: CompletableFuture<Any?>?) {
        val id = UUID.randomUUID()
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