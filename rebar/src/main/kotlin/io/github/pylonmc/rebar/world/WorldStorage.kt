package io.github.pylonmc.rebar.world

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.config.RebarConfig
import io.papermc.paper.persistence.PersistentDataKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.World
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.world.WorldUnloadEvent
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantReadWriteLock
import java.util.function.Supplier
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.time.Duration.Companion.seconds

/**
 * Provides a wrapper around a [World]'s [PersistentDataContainer] that caches values in memory and periodically saves
 * them back to the world to reduce disk I/O. The data is automatically saved when the world is unloaded.
 */
class WorldStorage private constructor(val worldId: UUID) {

    val world: World
        get() = Bukkit.getWorld(worldId)!!

    private val lock = ReentrantReadWriteLock()
    private val data = mutableMapOf<NamespacedKey, Pair<*, PersistentDataType<*, *>>>()
    private val dirtyData = mutableSetOf<NamespacedKey>()

    private val saveJob = Rebar.scope.launch {
        while (true) {
            delay(RebarConfig.WORLD_DATA_AUTOSAVE_INTERVAL_SECONDS.seconds)
            saveAll()
        }
    }

    operator fun <T : Any> get(key: NamespacedKey, type: PersistentDataType<*, T>): T? {
        val dataNullable = lock.read { data[key] }

        val dataValue: Pair<*, PersistentDataType<*, *>> = dataNullable ?: lock.write {
            val obt = world.persistentDataContainer.get(key, type) to type
            data[key] = obt
            obt
        }

        return type.complexType.cast(dataValue.first)
    }

    fun <T : Any> getOrThrow(key: NamespacedKey, type: PersistentDataType<*, T>): T {
        return get(key, type)
            ?: throw NoSuchElementException("No value found in world storage for key $key of type ${type.complexType.name}")
    }

    fun <T : Any> getOrDefault(key: NamespacedKey, type: PersistentDataType<*, T>, default: T): T {
        return get(key, type) ?: default
    }

    fun <T : Any> getOrPut(key: NamespacedKey, type: PersistentDataType<*, T>, defaultValue: Supplier<T>): T {
        var value = get(key, type)
        if (value != null) {
            return value
        }
        value = defaultValue.get()
        set(key, type, value)
        return value
    }

    operator fun <T : Any> get(key: PersistentDataKey<T>): T? = get(key.key(), key.dataType())

    fun <T : Any> getOrThrow(key: PersistentDataKey<T>): T = getOrThrow(key.key(), key.dataType())

    fun <T : Any> getOrDefault(key: PersistentDataKey<T>, default: T): T = getOrDefault(key.key(), key.dataType(), default)

    fun <T : Any> getOrPut(key: PersistentDataKey<T>, defaultValue: Supplier<T>): T = getOrPut(key.key(), key.dataType(), defaultValue)

    operator fun <T : Any> set(key: NamespacedKey, type: PersistentDataType<*, T>, value: T) {
        lock.write {
            data[key] = value to type
            dirtyData.add(key)
        }
    }

    operator fun <T : Any> set(key: PersistentDataKey<T>, value: T) = set(key.key(), key.dataType(), value)

    fun remove(key: NamespacedKey) {
        lock.write {
            if (data.remove(key) != null) {
                dirtyData.add(key)
            }
        }
    }

    fun remove(key: PersistentDataKey<*>) = remove(key.key())

    /**
     * Preloads a value from the world's persistent data container into memory. This can be used to reduce lag spikes when
     * accessing data for the first time by loading it during a less performance-sensitive time, such as during world initialization.
     */
    fun preload(key: NamespacedKey, type: PersistentDataType<*, *>) {
        get(key, type)
    }

    fun saveAll() {
        lock.write {
            for (key in dirtyData) {
                val pdc = world.persistentDataContainer
                val unsavedData = data[key]
                if (unsavedData == null || unsavedData.first == null) {
                    pdc.remove(key)
                } else {
                    @Suppress("UNCHECKED_CAST")
                    pdc.set(key, unsavedData.second as PersistentDataType<*, Any>, unsavedData.first as Any)
                }
            }
            dirtyData.clear()
        }
    }

    companion object : Listener {
        private val storages = ConcurrentHashMap<UUID, WorldStorage>()

        fun getStorage(world: World): WorldStorage {
            return storages.getOrPut(world.uid) { WorldStorage(world.uid) }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onWorldUnload(event: WorldUnloadEvent) {
            val storage = storages.remove(event.world.uid) ?: return
            storage.saveJob.cancel()
            storage.saveAll()
        }

        @JvmSynthetic
        internal fun saveAll() {
            for (storage in storages.values) {
                storage.saveAll()
            }
        }
    }
}

@get:JvmSynthetic
val World.storage: WorldStorage
    get() = WorldStorage.getStorage(this)