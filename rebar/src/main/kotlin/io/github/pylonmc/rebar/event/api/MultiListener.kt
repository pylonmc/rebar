package io.github.pylonmc.rebar.event.api

import com.destroystokyo.paper.util.SneakyThrow
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import io.github.pylonmc.rebar.registry.RebarSchema
import io.github.pylonmc.rebar.registry.RebarSchemaRegistry
import org.bukkit.Bukkit
import org.bukkit.event.Event
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.plugin.Plugin
import java.lang.invoke.MethodHandles

/**
 * A custom type of [Listener] that allows methods annotated with [MultiHandler] or [UniversalHandler] to be registered for multiple event priorities at once.
 * To use, simply implement this interface and use the custom [register] method to register the listener with the plugin manager.
 * Methods annotated with [MultiHandler] will be registered for the specified priorities, while methods annotated with [UniversalHandler] will be registered for all priorities.
 *
 * All methods should be formatted as `fun methodName(event: Event, priority: EventPriority)`
 */
interface MultiListener : Listener {

    fun register(plugin: Plugin) = register<RebarSchema<*>>(plugin, null, null)

    /**
     * If [registry] and [handlerType] are present, and there are methods annotated with [UniversalHandler] that have [UniversalHandler.checkHandler] set to true,
     * this will enable the "Handler Checking System", which will only call the method if there is a handler registered for the specific event and priority.
     * @see UniversalHandler
     */
    fun <T : RebarSchema<*>> register(plugin: Plugin, registry: RebarSchemaRegistry<T>?, handlerType: Class<*>?) {
        Bukkit.getPluginManager().registerEvents(this, plugin)

        val methods = this::class.java.declaredMethods
        for (method in methods) {
            var checkHandler = false
            var priorities: Array<EventPriority>
            var ignoreCancelled = false
            if (method.isAnnotationPresent(MultiHandler::class.java)) {
                val annotation = method.getAnnotation(MultiHandler::class.java)
                priorities = annotation.priorities
                ignoreCancelled = annotation.ignoreCancelled
            } else if (method.isAnnotationPresent(UniversalHandler::class.java)) {
                priorities = EventPriority.entries.toTypedArray()
                checkHandler = registry != null && handlerType != null && method.getAnnotation(UniversalHandler::class.java).checkHandler
            } else {
                continue
            }

            if (method.parameterTypes.size != 2 || !Event::class.java.isAssignableFrom(method.parameterTypes[0]) || method.parameterTypes[1] != EventPriority::class.java) {
                throw IllegalStateException("Method ${method.name} in class ${this::class.java.name} must have exactly two parameters, the first being a subclass of Event, and the second being EventPriority")
            } else if (!method.trySetAccessible()) {
                throw IllegalStateException("Could not access method ${method.name} in class ${this::class.java.name}")
            }

            try {
                val lookup = MethodHandles.lookup()
                val methodHandle = lookup.unreflect(method)
                if (method.returnType != Void.TYPE) {
                    plugin.logger.warning("Method ${method.name} in class ${this::class.java.name} is annotated with @MultiHandler/@UniversalHandler but has a non-void return type. The return value will be ignored.")
                }

                @Suppress("UNCHECKED_CAST")
                val eventClass = method.parameterTypes[0] as Class<out Event>
                priorities.forEach { priority ->
                    val eventType = HandlerEventType(method.name, eventClass, priority)
                    Bukkit.getPluginManager().registerEvent(
                        eventClass,
                        this,
                        priority,
                        { listener, event ->
                            if (eventClass.isInstance(event)) {
                                if (checkHandler && !registry!!.hasHandlerType(handlerType!!, eventType)) {
                                    return@registerEvent
                                }

                                try {
                                    methodHandle.invoke(listener, event, priority)
                                } catch (t : Throwable) {
                                    SneakyThrow.sneaky(t)
                                }
                            }
                        },
                        plugin,
                        ignoreCancelled
                    )
                }
            } catch (e: IllegalAccessException) {
                throw IllegalStateException("Could not access method ${method.name} in class ${this::class.java.name}", e)
            }
        }
    }

    data class HandlerEventType(
        val handlerMethod: String,
        val eventClass: Class<out Event>,
        val priority: EventPriority
    )
}