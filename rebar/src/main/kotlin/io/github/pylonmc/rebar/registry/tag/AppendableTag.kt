package io.github.pylonmc.rebar.registry.tag

import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.Tag

interface AppendableTag<T : Keyed> : Tag<T> {

    fun add(value: T)

    fun add(key: NamespacedKey)

    fun isTagged(key: NamespacedKey): Boolean
}