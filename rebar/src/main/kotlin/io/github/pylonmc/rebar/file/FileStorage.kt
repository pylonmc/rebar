package io.github.pylonmc.rebar.file

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.nms.NmsAccessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.time.delay
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataHolder
import java.nio.file.Path
import java.time.Duration
import kotlin.io.path.createDirectories
import kotlin.io.path.createFile
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes

class FileStorage private constructor(val path: Path, val pdc: PersistentDataContainer) : PersistentDataHolder {

    private val saveJob = Rebar.scope.launch(Dispatchers.IO) {
        while (true) {
            // save every 5 min
            save()
            delay(Duration.ofMinutes(5))
        }
    }

    fun save() {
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

    override fun getPersistentDataContainer() = pdc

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