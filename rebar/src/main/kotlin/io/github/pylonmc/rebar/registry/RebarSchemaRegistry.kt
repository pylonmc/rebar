package io.github.pylonmc.rebar.registry

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.event.api.MultiListener.HandlerEventType
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import java.util.logging.Level

class RebarSchemaRegistry<T : RebarSchema<*>> : RebarRegistry<T>() {
    val handlerTypes: MutableMap<Class<*>, MutableMap<HandlerEventType, Boolean>> = mutableMapOf()

    override fun register(vararg values: T) {
        super.register(*values)
        handlerTypes.entries.forEach { type ->
            type.value.entries.forEach { entry ->
                if (!entry.value) {
                    entry.setValue(values.any { checkHandlerType(it, type.key, entry.key) })
                }
            }
        }
    }

    fun hasHandlerType(clazz: Class<*>, eventType: HandlerEventType): Boolean {
        return handlerTypes.getOrPut(clazz) {
            mutableMapOf()
        }.getOrPut(eventType) {
            values.values.any { checkHandlerType(it, clazz, eventType) }
        }
    }

    private fun checkHandlerType(value: T, clazz: Class<*>, eventType: HandlerEventType): Boolean {
        if (value.isDisabled || !value.isType(clazz)) {
            return false
        }

        try {
            val method = MultiHandlers.findMethod(value.entryClass, eventType.handlerMethod, eventType.eventClass)
            val annotation = method.getAnnotation(MultiHandler::class.java) ?: MultiHandlers.DEFAULT
            return eventType.priority in annotation.priorities
        } catch (e: NoSuchMethodException) {
            Rebar.logger.log(Level.SEVERE, "Could not find method ${eventType.handlerMethod} in class ${value.entryClass.name} for event type ${eventType.eventClass.name}", e)
            return false
        }
    }
}