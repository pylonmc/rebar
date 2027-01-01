package io.github.pylonmc.rebar.registry

class RebarSchemaRegistry<T : RebarSchema<*>> : RebarRegistry<T>() {
    val handlerTypes: MutableMap<Class<*>, Boolean> = mutableMapOf()

    override fun register(vararg values: T) {
        super.register(*values)
        handlerTypes.entries.forEach {
            if (!it.value) it.setValue(
                values.any { schema -> !schema.isDisabled && schema.isType(it.key) }
            )
        }
    }

    fun hasHandlerType(clazz: Class<*>): Boolean {
        return handlerTypes.getOrPut(clazz) {
            values.values.any { !it.isDisabled && it.isType(clazz) }
        }
    }
}