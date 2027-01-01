package io.github.pylonmc.rebar.config.adapter

import io.github.pylonmc.rebar.i18n.RebarArgument
import java.lang.reflect.Type

/**
 * A [ConfigAdapter] for [RebarArgument]s, comprised of a name and a value.
 *
 * The value can be a string, a number or a boolean, and is displayed as plain text.
 *
 * For example:
 * ```yaml
 * name: research-key
 * value: mymod:cool_research
 * ```
 */
object RebarArgumentConfigAdapter : ConfigAdapter<RebarArgument> {
    override val type: Type = RebarArgument::class.java

    override fun convert(value: Any): RebarArgument {
        val section = ConfigAdapter.CONFIG_SECTION.convert(value)
        val name = section.getOrThrow("name", ConfigAdapter.STRING)
        return when (val argumentValue = section.getOrThrow("value", ConfigAdapter.ANY)) {
            is Int -> RebarArgument.of(name, argumentValue)
            is Long -> RebarArgument.of(name, argumentValue)
            is Float -> RebarArgument.of(name, argumentValue)
            is Double -> RebarArgument.of(name, argumentValue)
            is Boolean -> RebarArgument.of(name, argumentValue)
            else -> RebarArgument.of(name, argumentValue.toString())
        }
    }
}
