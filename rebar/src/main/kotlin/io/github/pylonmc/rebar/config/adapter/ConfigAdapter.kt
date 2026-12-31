package io.github.pylonmc.rebar.config.adapter

import io.github.pylonmc.rebar.block.BlockTypeWrapper
import io.github.pylonmc.rebar.fluid.properties.FluidTemperature
import io.github.pylonmc.rebar.i18n.customMiniMessage
import io.github.pylonmc.rebar.item.ItemTypeWrapper
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.RandomizedSound
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import io.github.pylonmc.rebar.util.fromMiniMessage
import net.kyori.adventure.sound.Sound
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.util.Vector
import org.joml.*
import java.lang.reflect.Type
import java.util.*

/**
 * Provides instructions on how to deserialize a specific type of value.
 *
 * For info on builtin config adapters, see the [builtin ConfigAdapter docs](https://pylonmc.github.io/documentation/reference/configs/builtin-config-adapters/)
 *
 * For info on creating your own config adapters, see the  [custom ConfigAdapter docs](https://pylonmc.github.io/documentation/reference/configs/custom-config-adapters/)
 */
interface ConfigAdapter<T> {

    val type: Type

    /**
     * Converts the given value obtained from config to the target type [T].
     */
    fun convert(value: Any): T

    @Suppress("unused")
    companion object {
        // @formatter:off
        @JvmField val BYTE = numberAdapter(Byte.MIN_VALUE, Byte.MAX_VALUE, Number::toByte)
        @JvmField val SHORT = numberAdapter(Short.MIN_VALUE, Short.MAX_VALUE, Number::toShort)
        @JvmField val INTEGER = numberAdapter(Int.MIN_VALUE, Int.MAX_VALUE, Number::toInt)
        @JvmField val LONG = numberAdapter(Long.MIN_VALUE, Long.MAX_VALUE, Number::toLong)
        @JvmField val FLOAT = numberAdapter(Float.MIN_VALUE, Float.MAX_VALUE, Number::toFloat)
        @JvmField val DOUBLE = numberAdapter(Double.MIN_VALUE, Double.MAX_VALUE, Number::toDouble)
        @JvmField val INT_RANGE = IntRangeAdapter
        @JvmField val BOOLEAN = ConfigAdapter { it as Boolean }
        @JvmField val CHAR = ConfigAdapter { (it as String).single() }
        @JvmField val STRING = ConfigAdapter { it.toString() }
        @JvmField val ANY = ConfigAdapter { it }

        @JvmField val LIST = ListConfigAdapter
        @JvmField val SET = SetConfigAdapter
        @JvmField val MAP = MapConfigAdapter
        @JvmField val WEIGHTED_SET = WeightedSetConfigAdapter

        @JvmField val ENUM = EnumConfigAdapter
        @JvmField val KEYED = KeyedConfigAdapter

        @JvmField val CONFIG_SECTION = ConfigSectionConfigAdapter
        @JvmField val UUID = UUIDConfigAdapter
        @JvmField val NAMESPACED_KEY = ConfigAdapter {
            val string = STRING.convert(it)
            NamespacedKey.fromString(string) ?: throw IllegalArgumentException("Not a valid namespaced key: $string")
        }
        @JvmField val MATERIAL = KEYED.fromRegistry(Registry.MATERIAL)
        @JvmField val BLOCK_DATA = ConfigAdapter { Bukkit.createBlockData(STRING.convert(it)) }
        @JvmField val LOCALE = ConfigAdapter { Locale.of(STRING.convert(it)) }
        @JvmField val COMPONENT = ConfigAdapter { fromMiniMessage(STRING.convert(it)) }

        @JvmField val VECTOR_2I = ConfigAdapter {
            val list = LIST.from(INTEGER).convert(it)
            check(list.size == 2) { "List must be of size 2" }
            Vector2i(list[0], list[1])
        }
        @JvmField val VECTOR_2F = ConfigAdapter {
            val list = LIST.from(FLOAT).convert(it)
            check(list.size == 2) { "List must be of size 2" }
            Vector2f(list[0], list[1])
        }
        @JvmField val VECTOR_2D = ConfigAdapter {
            val list = LIST.from(DOUBLE).convert(it)
            check(list.size == 2) { "List must be of size 2" }
            Vector2d(list[0], list[1])
        }
        @JvmField val VECTOR_3I = ConfigAdapter {
            val list = LIST.from(INTEGER).convert(it)
            check(list.size == 3) { "List must be of size 3" }
            Vector3i(list[0], list[1], list[2])
        }
        @JvmField val VECTOR_3F = ConfigAdapter {
            val list = LIST.from(FLOAT).convert(it)
            check(list.size == 3) { "List must be of size 3" }
            Vector3f(list[0], list[1], list[2])
        }
        @JvmField val VECTOR_3D = ConfigAdapter {
            val list = LIST.from(DOUBLE).convert(it)
            check(list.size == 3) { "List must be of size 3" }
            Vector3d(list[0], list[1], list[2])
        }
        @JvmField val BUKKIT_VECTOR = ConfigAdapter {
            val list = LIST.from(ConfigAdapter.DOUBLE).convert(it)
            check(list.size == 3) { "List must be of size 3" }
            Vector(list[0], list[1], list[2])
        }

        /**
         * A [ConfigAdapter] for in game [Sound]s,
         * comprised of a key, source, volume and pitch.
         *
         * For example:
         * ```yaml
         * hammer-sound:
         *   sound: minecraft:block.anvil.use
         *   source: player
         *   volume: 0.5
         *   pitch: 1.0
         * ```
         */
        @JvmField val SOUND = SoundConfigAdapter

        /**
         * A [ConfigAdapter] for [RandomizedSound]s,
         * which accept either a single sound or a list of sounds, a source,
         * and ranges for volume and pitch.
         *
         * Picking a random sound and a random volume and pitch from the ranges
         * when played.
         *
         * The volume and pitch can either be specified as a single value,
         * a list of two values (min and max), or specific min and max keys.
         *
         * For example:
         * ```yaml
         * hammer-sound:
         *   sounds:
         *   - minecraft:block.anvil.use
         *   - minecraft:block.anvil.land
         *   source: player
         *   volume:
         *     min: 0.3
         *     max: 0.7
         *   pitch:
         *     - 0.8
         *     - 1.2
         *```
         */
        @JvmField val RANDOMIZED_SOUND = RandomizedSoundConfigAdapter

        @JvmField val WAILA_DISPLAY = WailaDisplayConfigAdapter
        @JvmField val CULLING_PRESET = CullingPresetConfigAdapter
        @JvmField val CONTRIBUTOR = ContributorConfigAdapter

        @JvmField val ITEM_STACK = ItemStackConfigAdapter
        @JvmField val ITEM_TYPE_WRAPPER = KEYED.fromGetter { ItemTypeWrapper(it) }
        @JvmField val ITEM_TAG = ItemTagConfigAdapter
        @JvmField val ITEM_CHOICE = ItemChoiceConfigAdapter
        @JvmField val BLOCK_CHOICE = BlockChoiceConfigAdapter
        @JvmField val REBAR_FLUID = KEYED.fromRegistry(RebarRegistry.FLUIDS)
        @JvmField val FLUID_TEMPERATURE = ENUM.from<FluidTemperature>()
        @JvmField val FLUID_CHOICE = FluidChoiceConfigAdapter
        @JvmField val FLUID_OR_ITEM = FluidOrItemConfigAdapter
        @JvmField val FLUID_WITH_AMOUNT = FluidWithAmountConfigAdapter

        @JvmField val BLOCK_TYPE_WRAPPER = KEYED.fromGetter { BlockTypeWrapper(it) }
        @JvmField val BLOCK_TAG = BlockTagConfigAdapter

        @JvmField val MINI_MESSAGE = ConfigAdapter { customMiniMessage.deserialize(STRING.convert(it)) }

        @JvmField val BIOME = KEYED.fromRegistry(RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME))
        // @formatter:on

        private inline fun <reified T : Number> numberAdapter(
            min: T,
            max: T,
            crossinline toType: Number.() -> T
        ): ConfigAdapter<T> = ConfigAdapter { value ->
            if (value is String) return@ConfigAdapter value.toDouble().toType()

            check (value is Number) { "Expected ${Number::class.java}, got ${value::class.java}" }
            if (value is Float || value is Double) {
                check(min is Float || min is Double) { "Expected ${T::class.java.canonicalName}, got ${value::class.java.canonicalName}" }
            }

            if (min !is Double) {
                check(value.toDouble() in (min.toDouble())..(max.toDouble())) { "Expected value between $min and $max, got $value" }
            }
            return@ConfigAdapter value.toDouble().toType()
        }
    }
}

@JvmSynthetic
inline fun <reified T> ConfigAdapter(crossinline convert: (Any) -> T): ConfigAdapter<T> =
    object : ConfigAdapter<T> {
        override val type: Type = T::class.java
        override fun convert(value: Any): T = convert(value)
    }