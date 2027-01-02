package io.github.pylonmc.rebar.event.api.annotation

import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.item.interfaces.InteractRebarItemHandler
import io.github.pylonmc.rebar.registry.RebarSchemaRegistry
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority

/**
 * A variant of [EventHandler] that listens to all [EventPriorities][EventPriority]
 * Must be used with [MultiListener] registered using [MultiListener.register]
 *
 * All methods annotated with this should be formatted as `fun methodName(event: Event, priority: EventPriority)`
 *
 * [checkHandler] will enable the "Handler Checking System", which also requires you to register your [MultiListener]
 * with a [RebarSchemaRegistry] and the handler type. (Such as [InteractRebarItemHandler]). This will make it so
 * that your method is only called if there is a handler registered for the specific event and priority. When you
 * use this you must ensure the method name in your [MultiListener] matches the method name in the handler interface,
 * if it does not, all events will be ignored, though you should see error messages in the console.
 */
annotation class UniversalHandler(
    val checkHandler: Boolean = false
)
