@file:OptIn(ExperimentalAtomicApi::class)

package io.github.pylonmc.rebar.async

import io.github.pylonmc.rebar.async.scopes.PluginTaskScope
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import java.util.*
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.locks.ReentrantLock
import java.util.concurrent.locks.ReentrantReadWriteLock
import java.util.function.Consumer
import java.util.function.Function
import java.util.logging.Level
import kotlin.concurrent.atomics.*
import kotlin.concurrent.read
import kotlin.concurrent.withLock
import kotlin.concurrent.write

class TaskExecutor {

    val scope: TaskScope

    private val parent: TaskExecutor?

    private val children = Collections.newSetFromMap<TaskExecutor>(WeakHashMap())
    private val childrenLock = ReentrantReadWriteLock()

    private val ticker: BukkitTask?
    private var asyncExecutor = Executors.newVirtualThreadPerTaskExecutor()

    fun setAsyncExecutor(executor: ExecutorService) {
        asyncExecutor.shutdownNow()
        this.asyncExecutor = executor
    }

    constructor(plugin: Plugin) {
        this.parent = null
        this.scope = PluginTaskScope(plugin)
        this.ticker = Bukkit.getScheduler().runTaskTimer(plugin, ::tick, 0, 1)
    }

    @JvmOverloads
    constructor(parent: TaskExecutor, scope: TaskScope? = null) {
        this.parent = parent
        this.scope = scope ?: parent.scope
        this.ticker = null
        parent.childrenLock.write { parent.children.add(this) }
    }

    private val states = mutableSetOf<TaskChainState>()
    private val statesLock = ReentrantReadWriteLock()

    private val syncTaskWheel = TimingWheel<Runnable>(20 * 4)
    private var tick = 0L
    private val tickLock = ReentrantLock()

    private var isCancelledAtomic = AtomicBoolean(false)
    val isCancelled: Boolean get() = isCancelledAtomic.load()

    private fun checkNotCancelled() {
        check(!isCancelled) { "Executor is cancelled" }
    }

    private fun tick() {
        if (scope.shouldCancel) {
            cancel()
            return
        }
        for (runnable in tickLock.withLock { syncTaskWheel.getAndRemoveEntriesFor(tick++) }) {
            runnable.run()
        }
        for (child in childrenLock.read { children.toList() }) {
            child.tick()
        }
    }

    private fun scheduleNextTask(state: TaskChainState) {
        if (isCancelled || statesLock.read { state !in states }) return
        val task = state.chain.tasks[state.step.fetchAndIncrement()]
        val runnable = Runnable {
            if (isCancelled || statesLock.read { state !in states }) return@Runnable
            try {
                val value = state.value.load()

                @Suppress("UNCHECKED_CAST")
                val result = (task.function as Function<TaskContext<Any?>, Any?>).apply(TaskContext.create(this, state.id, value))

                if (state.isComplete) {
                    if (state.isRepeating) {
                        state.value.store(Unit)
                        state.step.store(0)
                        scheduleNextTask(state)
                    } else {
                        state.future.complete(result)
                        statesLock.write { states.remove(state) }
                    }
                } else {
                    state.value.store(result)
                    scheduleNextTask(state)
                }
            } catch (_: CancellationException) {
                state.future.cancel(true)
                statesLock.write { states.remove(state) }
            } catch (e: Throwable) {
                state.future.completeExceptionally(e)
                statesLock.write { states.remove(state) }
                reportError(e)
            }
        }
        if (task.async) {
            check(task.delay == 0L) { "Delayed task cannot be async" }
            asyncExecutor.submit(runnable)
        } else {
            tickLock.withLock {
                syncTaskWheel.schedule(runnable, tick + task.delay)
            }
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
        statesLock.write {
            for (state in states) {
                state.future.cancel(true)
            }
            states.clear()
        }
        for (child in childrenLock.read { children.toList() }) {
            child.cancel()
        }
        parent?.childrenLock?.write { parent.children.remove(this) }
    }

    fun cancelTask(id: UUID) {
        statesLock.write {
            val it = states.iterator()
            while (it.hasNext()) {
                val state = it.next()
                if (state.id == id) {
                    state.future.cancel(true)
                    it.remove()
                }
            }
        }
    }

    fun <R> schedule(chain: TaskChain<R>): RunningTask<R> {
        checkNotCancelled()
        val future = CompletableFuture<R>()

        @Suppress("UNCHECKED_CAST") // safety guaranteed by the task chain builder
        val id = if (chain.tasks.isEmpty()) {
            future.complete(Unit as R)
            UUID(0, 0)
        } else {
            val state = TaskChainState(chain, future as CompletableFuture<Any?>, false)
            statesLock.write { states.add(state) }
            scheduleNextTask(state)
            state.id
        }

        return RunningTask.create(this, id, future)
    }

    fun scheduleRepeating(chain: TaskChain<*>): RunningTask<Nothing> {
        checkNotCancelled()
        val future: CompletableFuture<Nothing> = CompletableFuture()
        val id = if (chain.tasks.isEmpty()) {
            future.cancel(true)
            UUID(0, 0)
        } else {
            @Suppress("UNCHECKED_CAST")
            val state = TaskChainState(chain, future as CompletableFuture<Any?>, true)
            statesLock.write { states.add(state) }
            scheduleNextTask(state)
            state.id
        }
        return RunningTask.create(this, id, future)
    }

    fun runSync(delay: Long, task: Consumer<TaskContext<Unit>>) = schedule(TaskChain.builder().thenDelay(delay).thenRunSync(task).build())
    fun runSync(task: Consumer<TaskContext<Unit>>) = runSync(0, task)

    fun runAsync(delay: Long, task: Consumer<TaskContext<Unit>>) = schedule(TaskChain.builder().thenDelay(delay).thenRunAsync(task).build())
    fun runAsync(task: Consumer<TaskContext<Unit>>) = runAsync(0, task)

    fun repeatSync(interval: Long, task: Consumer<TaskContext<Unit>>) =
        scheduleRepeating(TaskChain.builder().thenRunSync(task).thenDelay(interval).build())

    fun repeatAsync(interval: Long, task: Consumer<TaskContext<Unit>>) =
        scheduleRepeating(TaskChain.builder().thenRunAsync(task).thenDelay(interval).build())

    private class TaskChainState(val chain: TaskChain<*>, val future: CompletableFuture<Any?>, val isRepeating: Boolean) {
        val id = UUID.randomUUID()
        val step = AtomicInt(0)
        val value = AtomicReference<Any?>(Unit)
        val isComplete: Boolean get() = step.load() >= chain.tasks.size
    }
}

private class TimingWheel<E>(size: Int) {

    private val wheel = Array<MutableList<Entry>>(size) { mutableListOf() }

    fun getAndRemoveEntriesFor(time: Long): List<E> {
        val entries = mutableListOf<E>()
        val bucket = wheel[wheelIndex(time)]
        if (bucket.isEmpty()) return entries
        for (i in bucket.size - 1 downTo 0) {
            val entry = bucket[i]
            if (entry.scheduledTime > time) continue
            entries.add(entry.entry)
            bucket.removeAt(i)
        }
        return entries
    }

    fun schedule(entry: E, time: Long) {
        wheel[wheelIndex(time)].add(Entry(entry, time))
    }

    fun clear() {
        for (bucket in wheel) {
            bucket.clear()
        }
    }

    private fun wheelIndex(time: Long) = (time % wheel.size).toInt()

    private inner class Entry(val entry: E, val scheduledTime: Long)
}