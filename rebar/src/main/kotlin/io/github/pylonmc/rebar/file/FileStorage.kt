package io.github.pylonmc.rebar.file

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.nms.NmsAccessor
import io.papermc.paper.persistence.PersistentDataKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.time.delay
import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.nio.file.Path
import java.time.Duration
import java.util.NoSuchElementException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantReadWriteLock
import java.util.function.Supplier
import kotlin.collections.set
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.io.path.createDirectories
import kotlin.io.path.createFile
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes

class FileStorage private constructor(val path: Path, private val pdc: PersistentDataContainer) {

    private val lock = ReentrantReadWriteLock()
    private val data = mutableMapOf<NamespacedKey, Pair<*, PersistentDataType<*, *>>>()
    private val dirtyData = mutableSetOf<NamespacedKey>()
    private val saveJob = Rebar.scope.launch(Dispatchers.IO) {
        while (true) {
            // save every 5 min
            saveAll()
            delay(Duration.ofMinutes(5))
        }
    }

    fun saveAll() {
        lock.write {
            for (key in dirtyData) {
                val unsavedData = data[key]
                if (unsavedData?.first == null) {
                    pdc.remove(key)
                } else {
                    @Suppress("UNCHECKED_CAST")
                    pdc.set(key, unsavedData.second as PersistentDataType<*, Any>, unsavedData.first as Any)
                }
            }
            dirtyData.clear()
        }

        val bytes = pdc.serializeToBytes()
        // unlikely that it got deleted, but better double check
        if (!path.exists()) {
            path.parent.createDirectories()
            path.createFile()
        }

        path.writeBytes(bytes)
    }

    fun cancelSaveJob() {
        saveJob.cancel()
    }

    operator fun <T : Any> get(key: NamespacedKey, type: PersistentDataType<*, T>): T? {
        val dataNullable = lock.read { data[key] }

        val dataValue: Pair<*, PersistentDataType<*, *>> = dataNullable ?: lock.write {
            val obt = pdc.get(key, type) to type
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


    companion object {
        fun load(path: Path) : FileStorage {
            val pdc = NmsAccessor.instance.newPersistentDataContainer()
            if (!path.exists()) {
                path.parent.createDirectories()
                path.createFile()
                return FileStorage(path, pdc)
            }

            val bytes = path.readBytes()
            pdc.readFromBytes(bytes)
            return FileStorage(path, pdc)
        }
    }
}