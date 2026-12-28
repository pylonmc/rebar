package io.github.pylonmc.rebar.datatypes

import io.github.pylonmc.rebar.datatypes.bytes.*
import io.github.pylonmc.rebar.datatypes.bytes.providers.*
import io.github.pylonmc.rebar.datatypes.vanilla.*
import io.github.pylonmc.rebar.datatypes.vanilla.providers.*
import io.github.pylonmc.rebar.logistics.LogisticGroupType
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.getBytes
import io.github.pylonmc.rebar.util.putBoolean
import io.github.pylonmc.rebar.util.putBytes
import io.github.pylonmc.rebar.waila.Waila
import org.bukkit.Registry
import org.bukkit.block.BlockFace
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.nio.ByteBuffer
import kotlin.jvm.java

/**
 * A collection of various [PersistentDataType]s for use by Rebar and Rebar addons
 */
@Suppress("unused")
object RebarSerializers {

    // Primitive Types

    @JvmField
    val BYTE = PersistentDataType.BYTE!!

    @JvmField
    val SHORT = PersistentDataType.SHORT!!

    @JvmField
    val INTEGER = PersistentDataType.INTEGER!!

    @JvmField
    val LONG = PersistentDataType.LONG!!

    @JvmField
    val FLOAT = PersistentDataType.FLOAT!!

    @JvmField
    val DOUBLE = PersistentDataType.DOUBLE!!

    @JvmField
    val BOOLEAN = PersistentDataType.BOOLEAN!!

    @JvmField
    val STRING = PersistentDataType.STRING!!

    @JvmField
    val CHAR = object : BytesPersistentDataType<Char>() {
        override fun getComplexType(): Class<Char> = Char::class.java
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Char = buffer.getChar()
        override fun toBuffer(complex: Char, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Char.SIZE_BYTES).putChar(complex)
    }

    @JvmField
    val BYTE_ARRAY = PersistentDataType.BYTE_ARRAY!!

    @JvmField
    val INTEGER_ARRAY = PersistentDataType.INTEGER_ARRAY!!

    @JvmField
    val LONG_ARRAY = PersistentDataType.LONG_ARRAY!!

    @JvmField
    val TAG_CONTAINER = PersistentDataType.TAG_CONTAINER!!

    @JvmField
    val DELEGATE = DelegatePersistentDataType

    @JvmField
    val LIST = PersistentDataType.LIST!!

    /**
     * It is recommended not to use this type as it requires wrapping the set in a [org.bukkit.persistence.PersistentDataContainer] when serializing,
     * typically you can just use a [LIST] type and convert it to a set instead.
     */
    @JvmField
    val SET = SetPersistentDataType

    @JvmField
    val MAP = MapPersistentDataType

    @JvmField
    val ENUM = EnumPersistentDataType

    @JvmField
    val PAIR = PairPersistentDataType

    // ByteArray Backed Primitive Types

    @JvmField
    val B_BYTE = object : BytesPersistentDataType<Byte>() {
        override fun getComplexType(): Class<Byte> = Byte::class.javaObjectType
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Byte = buffer.get()
        override fun toBuffer(complex: Byte, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Byte.SIZE_BYTES).put(complex)
    }

    @JvmField
    val B_SHORT = object : BytesPersistentDataType<Short>() {
        override fun getComplexType(): Class<Short> = Short::class.javaObjectType
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Short = buffer.getShort()
        override fun toBuffer(complex: Short, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Short.SIZE_BYTES).putShort(complex)
    }

    @JvmField
    val B_INTEGER = object : BytesPersistentDataType<Int>() {
        override fun getComplexType(): Class<Int> = Int::class.javaObjectType
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Int = buffer.getInt()
        override fun toBuffer(complex: Int, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Int.SIZE_BYTES).putInt(complex)
    }

    @JvmField
    val B_LONG = object : BytesPersistentDataType<Long>() {
        override fun getComplexType(): Class<Long> = Long::class.javaObjectType
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Long = buffer.getLong()
        override fun toBuffer(complex: Long, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Long.SIZE_BYTES).putLong(complex)
    }

    @JvmField
    val B_FLOAT = object : BytesPersistentDataType<Float>() {
        override fun getComplexType(): Class<Float> = Float::class.javaObjectType
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Float = buffer.getFloat()
        override fun toBuffer(complex: Float, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Float.SIZE_BYTES).putFloat(complex)
    }

    @JvmField
    val B_DOUBLE = object : BytesPersistentDataType<Double>() {
        override fun getComplexType(): Class<Double> = Double::class.javaObjectType
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Double = buffer.getDouble()
        override fun toBuffer(complex: Double, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Double.SIZE_BYTES).putDouble(complex)
    }

    @JvmField
    val B_BOOLEAN = object : BytesPersistentDataType<Boolean>() {
        override fun getComplexType(): Class<Boolean> = Boolean::class.javaObjectType
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Boolean = buffer.getBoolean()
        override fun toBuffer(complex: Boolean, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.allocate(Byte.SIZE_BYTES).putBoolean(complex)
    }

    @JvmField
    val B_STRING = object : BytesPersistentDataType<String>() {
        override fun getComplexType(): Class<String> = String::class.java
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): String = String(buffer.getBytes(), Charsets.UTF_8)
        override fun toBuffer(complex: String, context: PersistentDataAdapterContext): ByteBuffer {
            val bytes = complex.toByteArray(Charsets.UTF_8)
            return ByteBuffer.allocate(Int.SIZE_BYTES + bytes.size).putBytes(bytes)
        }
    }

    @JvmField
    val B_CHAR = CHAR

    @JvmField
    val B_BYTE_ARRAY = object : BytesPersistentDataType<ByteArray>() {
        override fun getComplexType(): Class<ByteArray> = ByteArray::class.java
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): ByteArray = buffer.getBytes()
        override fun toBuffer(complex: ByteArray, context: PersistentDataAdapterContext): ByteBuffer {
            return ByteBuffer.allocate(Int.SIZE_BYTES + complex.size).putBytes(complex)
        }
    }

    @JvmField
    val B_INTEGER_ARRAY = object : BytesPersistentDataType<IntArray>() {
        override fun getComplexType(): Class<IntArray> = IntArray::class.java
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): IntArray = IntArray(buffer.getInt()) { buffer.getInt() }
        override fun toBuffer(complex: IntArray, context: PersistentDataAdapterContext): ByteBuffer {
            val buffer = ByteBuffer.allocate(Int.SIZE_BYTES + Int.SIZE_BYTES * complex.size)
            buffer.putInt(complex.size)
            complex.forEach { buffer.putInt(it) }
            return buffer
        }
    }

    @JvmField
    val B_LONG_ARRAY = object : BytesPersistentDataType<LongArray>() {
        override fun getComplexType(): Class<LongArray> = LongArray::class.java
        override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): LongArray = LongArray(buffer.getInt()) { buffer.getLong() }
        override fun toBuffer(complex: LongArray, context: PersistentDataAdapterContext): ByteBuffer {
            val buffer = ByteBuffer.allocate(Int.SIZE_BYTES + Long.SIZE_BYTES * complex.size)
            buffer.putInt(complex.size)
            complex.forEach { buffer.putLong(it) }
            return buffer
        }
    }

    @JvmField
    val B_TAG_CONTAINER = BytesTagContainerPersistentDataType

    @JvmField
    val B_DELEGATE = BytesDelegatePersistentDataType

    @JvmField
    val B_LIST = BytesListPersistentDataType

    @JvmField
    val B_SET = BytesSetPersistentDataType

    @JvmField
    val B_MAP = BytesMapPersistentDataType

    @JvmField
    val B_ENUM = BytesEnumPersistentDataType

    @JvmField
    val B_PAIR = BytesPairPersistentDataType

    // Complex Types

    @JvmField
    val NAMESPACED_KEY = NamespacedKeyPersistentDataType

    @JvmField
    val UUID = UUIDPersistentDataType

    @JvmField
    val VECTOR = VectorPersistentDataType

    @JvmField
    val VECTOR3I = Vector3iPersistentDataType

    @JvmField
    val VECTOR3F = Vector3fPersistentDataType

    @JvmField
    val VECTOR3D = Vector3dPersistentDataType

    @JvmField
    val WORLD = WorldPersistentDataType

    @JvmField
    val BLOCK_POSITION = BlockPositionPersistentDataType

    @JvmField
    val BLOCK_FACE = EnumPersistentDataType.enumTypeFrom<BlockFace>()

    @JvmField
    val CHUNK_POSITION = ChunkPositionPersistentDataType

    @JvmField
    val LOCATION = LocationPersistentDataType

    @JvmField
    val ITEM_STACK = ItemStackPersistentDataType

    /**
     * Unlike the regular [ItemStackPersistentDataType], which serializes directly to a byte array,
     * this serializes item stacks to a human-readable format backed by vanilla item serialization.
     */
    @JvmField
    val ITEM_STACK_READABLE = ReadableItemStackPersistentDataType

    @JvmField
    val INVENTORY = InventoryPersistentDataType

    @JvmField
    val VIRTUAL_INVENTORY = VirtualInventoryPersistentDataType

    @JvmField
    val KEYED = KeyedPersistentDataType

    @JvmField
    val MATERIAL = KEYED.keyedTypeFrom(Registry.MATERIAL::getOrThrow)

    @JvmField
    val BLOCK_DATA = BlockDataPersistentDataType

    @JvmField
    val REBAR_FLUID = KEYED.keyedTypeFrom(RebarRegistry.FLUIDS::getOrThrow)

    @JvmField
    val FLUID_WITH_AMOUNT = FluidWithAmountPersistentDataType

    @JvmField
    val FLUID_CONNECTION_POINT = FluidConnectionPointPersistentDataType

    @JvmField
    val LOGISTIC_POINT_TYPE = EnumPersistentDataType.enumTypeFrom<LogisticGroupType>()

    @JvmField
    val DURATION = DurationPersistentDataType

    @JvmField
    val PROGRESS_ITEM = ProgressItemPersistentDataType

    @JvmField
    val COMPONENT = ComponentPersistentDataType

    @JvmField
    val PROCESSOR = ProcessorPersistentDataType

    @JvmField
    val CARGO_BLOCK_DATA = CargoBlockPersistentDataType

    @JvmField
    val WAILA_TYPE = EnumPersistentDataType.enumTypeFrom<Waila.Type>()

    @JvmField
    val PLAYER_WAILA_CONFIG = PlayerWailaConfigPersistentDataType

    @JvmField
    val PLAYER_CULLING_CONFIG = PlayerCullingConfigPersistentDataType

    @JvmField
    val FLUID_BUFFER_DATA = FluidBufferDataPersistentDataType

    @JvmField
    val FLUID_TANK_DATA = FluidTankDataPersistentDataType

    @JvmField
    val PROCESSOR_DATA = ProcessorDataPersistentDataType

    @JvmField
    val RECIPE_PROCESSOR_DATA = RecipeProcessorDataPersistentDataType

    @JvmField
    val TICKING_BLOCK_DATA = TickingBlockPersistentDataType

    @JvmField
    val TICKING_ENTITY_DATA = TickingEntityPersistentDataType

    // ByteArray Backed Complex Types

    @JvmField
    val B_NAMESPACED_KEY = BytesNamespacedKeyPersistentDataType

    @JvmField
    val B_UUID = BytesUUIDPersistentDataType

    @JvmField
    val B_VECTOR = BytesVectorPersistentDataType

    @JvmField
    val B_VECTOR3I = BytesVector3iPersistentDataType

    @JvmField
    val B_VECTOR3F = BytesVector3fPersistentDataType

    @JvmField
    val B_VECTOR3D = BytesVector3dPersistentDataType

    @JvmField
    val B_WORLD = BytesWorldPersistentDataType

    @JvmField
    val B_BLOCK_POSITION = BytesBlockPositionPersistentDataType

    @JvmField
    val B_BLOCK_FACE = BytesEnumPersistentDataType.enumTypeFrom<BlockFace>()

    @JvmField
    val B_CHUNK_POSITION = BytesChunkPositionPersistentDataType

    @JvmField
    val B_LOCATION = BytesLocationPersistentDataType

    @JvmField
    val B_ITEM_STACK = BytesItemStackPersistentDataType

    @JvmField
    val B_INVENTORY = BytesInventoryPersistentDataType

    @JvmField
    val B_VIRTUAL_INVENTORY = BytesVirtualInventoryPersistentDataType

    @JvmField
    val B_KEYED = BytesKeyedPersistentDataType

    @JvmField
    val B_MATERIAL = B_KEYED.keyedTypeFrom(Registry.MATERIAL::getOrThrow)

    @JvmField
    val B_BLOCK_DATA = BytesBlockDataPersistentDataType

    @JvmField
    val B_REBAR_FLUID = B_KEYED.keyedTypeFrom(RebarRegistry.FLUIDS::getOrThrow)

    @JvmField
    val B_FLUID_WITH_AMOUNT = BytesFluidWithAmountPersistentDataType

    @JvmField
    val B_FLUID_CONNECTION_POINT = BytesFluidConnectionPointPersistentDataType

    @JvmField
    val B_LOGISTIC_POINT_TYPE = BytesEnumPersistentDataType.enumTypeFrom<LogisticGroupType>()

    @JvmField
    val B_DURATION = BytesDurationPersistentDataType

    @JvmField
    val B_PROGRESS_ITEM = BytesProgressItemPersistentDataType

    @JvmField
    val B_COMPONENT = BytesComponentPersistentDataType

    @JvmField
    val B_PROCESSOR = BytesProcessorPersistentDataType

    @JvmField
    val B_CARGO_BLOCK_DATA = BytesCargoBlockPersistentDataType

    @JvmField
    val B_WAILA_TYPE = BytesEnumPersistentDataType.enumTypeFrom<Waila.Type>()

    @JvmField
    val B_PLAYER_WAILA_CONFIG = BytesPlayerWailaConfigPersistentDataType

    @JvmField
    val B_PLAYER_CULLING_CONFIG = BytesPlayerCullingConfigPersistentDataType

    @JvmField
    val B_FLUID_BUFFER_DATA = BytesFluidBufferDataPersistentDataType

    @JvmField
    val B_FLUID_TANK_DATA = BytesFluidTankDataPersistentDataType

    @JvmField
    val B_PROCESSOR_DATA = BytesProcessorDataPersistentDataType

    @JvmField
    val B_RECIPE_PROCESSOR_DATA = BytesRecipeProcessorDataPersistentDataType

    @JvmField
    val B_TICKING_BLOCK_DATA = BytesTickingBlockPersistentDataType

    @JvmField
    val B_TICKING_ENTITY_DATA = BytesTickingEntityPersistentDataType

}
