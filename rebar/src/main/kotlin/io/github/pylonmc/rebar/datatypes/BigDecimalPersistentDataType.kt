package io.github.pylonmc.rebar.datatypes

import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.math.BigDecimal

object BigDecimalPersistentDataType : PersistentDataType<String, BigDecimal> {

    override fun getPrimitiveType() = String::class.java
    override fun getComplexType() = BigDecimal::class.java

    override fun toPrimitive(complex: BigDecimal, context: PersistentDataAdapterContext): String {
        return complex.toString()
    }

    override fun fromPrimitive(primitive: String, context: PersistentDataAdapterContext): BigDecimal {
        return BigDecimal(primitive)
    }
}