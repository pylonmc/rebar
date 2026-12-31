package io.github.pylonmc.rebar.block

import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock.MultiblockComponent
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.block.data.BlockData
import org.joml.Vector3i

/**
 * Represents the structure of a [SimpleRebarMultiblock]
 *
 * Add components using `add`. You can give components a label, which allows them to be easily
 * queried using [SimpleRebarMultiblock.getMultiblockComponent].
 *
 * You can also use symmetry by calling [enableSymmetryX], [enableSymmetryY], and [enableSymmetryZ].
 * All subsequent [add] calls will then be mirrored accordingly. You can disable symmetry again
 * by called [disableSymmetryX], [disableSymmetryY], and [disableSymmetryZ]. Symmetry does not
 * affect [BlockData] (like stair directions).
 *
 * Note: The origin and symmetry only affect subsequent components added, they do not affect
 * components already added.
 */
class MultiblockStructure internal constructor(
    val components: MutableMap<Vector3i, MultiblockComponent>,
    val labels: MutableMap<String, Vector3i>,
    origin: Vector3i = Vector3i(),
    symmetryX: Boolean = false,
    symmetryY: Boolean = false,
    symmetryZ: Boolean = false,
) : Cloneable {

    constructor() : this(mutableMapOf(), mutableMapOf())

    var origin: Vector3i = origin
        private set
    var symmetryX: Boolean = symmetryX
        private set
    var symmetryY: Boolean = symmetryY
        private set
    var symmetryZ: Boolean = symmetryZ
        private set

    public override fun clone() = MultiblockStructure(components.toMutableMap(), labels.toMutableMap(), origin, symmetryX, symmetryY, symmetryZ)

    fun add(label: String?, x: Int, y: Int, z: Int, component: MultiblockComponent) = apply {
        check(x != 0 || y != 0 || z != 0) { "You cannot add a multiblock component at the origin" }
        val locations = calculateLocations(x, y, z)
        for (location in locations) {
            components[location] = component
        }
        if (label != null) {
            check(locations.size == 1) {
                "You cannot use labels while symmetry is enabled because it would create multiple blocks with the same label"
            }

            val location = locations[0]
            val existingLocation = labels[label]
            check(label !in labels || location == existingLocation) {
                "Label $label already exists"
            }

            labels[label] = location
        }
    }

    fun add(x: Int, y: Int, z: Int, component: MultiblockComponent)
            = add(null, x, y, z, component)

    fun add(label: String?, position: Vector3i, component: MultiblockComponent)
            = add(label, position.x, position.y, position.z, component)

    fun add(position: Vector3i, component: MultiblockComponent)
            = add(null, position, component)

    fun add(label: String?, x: Int, y: Int, z: Int, blockDatas: List<BlockData>, rebarBlocks: List<NamespacedKey>) = apply {
        add(label, x, y, z, MultiblockComponent.of(blockDatas, rebarBlocks))
    }

    fun add(x: Int, y: Int, z: Int, blockDatas: List<BlockData>, rebarItems: List<NamespacedKey>)
            = add(null, x, y, z, blockDatas, rebarItems)

    fun add(label: String?, position: Vector3i, blockDatas: List<BlockData>, rebarItems: List<NamespacedKey>)
            = add(label, position.x, position.y, position.z, blockDatas, rebarItems)

    fun add(position: Vector3i, blockDatas: List<BlockData>, rebarItems: List<NamespacedKey>)
            = add(null, position, blockDatas, rebarItems)

    fun add(label: String?, x: Int, y: Int, z: Int, vararg materials: Material) = apply {
        add(label, x, y, z, MultiblockComponent.of(*materials))
    }

    fun add(x: Int, y: Int, z: Int, vararg materials: Material)
            = add(null, x, y, z, *materials)

    fun add(label: String?, position: Vector3i, vararg materials: Material)
            = add(label, position.x, position.y, position.z, *materials)

    fun add(position: Vector3i, vararg materials: Material)
            = add(null, position, *materials)

    fun add(label: String?, x: Int, y: Int, z: Int, vararg blockDatas: BlockData) = apply {
        add(label, x, y, z, MultiblockComponent.of(*blockDatas))
    }

    fun add(x: Int, y: Int, z: Int, vararg blockDatas: BlockData)
            = add(null, x, y, z, *blockDatas)

    fun add(label: String?, position: Vector3i, vararg blockDatas: BlockData)
            = add(label, position.x, position.y, position.z, *blockDatas)

    fun add(position: Vector3i, vararg blockDatas: BlockData)
            = add(null, position, *blockDatas)

    /**
     * Accepts vanilla keys (`minecraft:grass`) or Rebar keys (`pylon:tin_block`)
     */
    fun add(label: String?, x: Int, y: Int, z: Int, vararg keys: NamespacedKey) = apply {
        add(label, x, y, z, MultiblockComponent.of(*keys))
    }

    /**
     * Accepts vanilla keys (`minecraft:grass`) or Rebar keys (`pylon:tin_block`)
     */
    fun add(x: Int, y: Int, z: Int, vararg keys: NamespacedKey)
            = add(null, x, y, z, *keys)

    /**
     * Accepts vanilla keys (`minecraft:grass`) or Rebar keys (`pylon:tin_block`)
     */
    fun add(label: String?, position: Vector3i, vararg keys: NamespacedKey)
            = add(label, position.x, position.y, position.z, *keys)

    /**
     * Accepts vanilla keys (`minecraft:grass`) or Rebar keys (`pylon:tin_block`)
     */
    fun add(position: Vector3i, vararg keys: NamespacedKey)
            = add(null, position, *keys)

    /**
     * Removes a multiblock component, including any labels.
     *
     * Respects origin and symmetry settings.
     */
    fun remove(x: Int, y: Int, z: Int) = apply {
        val locations = calculateLocations(x, y, z)
        for (location in locations) {
            components.remove(location)
            labels.remove(labelFromLocation(location))
        }
    }

    /**
     * Removes a multiblock component, including any labels.
     *
     * Respects origin and symmetry settings.
     */
    fun remove(position: Vector3i) = remove(position.x, position.y, position.z)

    /**
     * Sets where all subsequent [add] calls should be relative to.
     *
     * Also affects lines of symmetry.
     */
    fun setOrigin(x: Int, y: Int, z: Int) = apply {
        origin = Vector3i(x, y, z)
    }

    /**
     * Sets where all subsequent [add] calls should be relative to.
     *
     * Also affects lines of symmetry.
     */
    fun setOrigin(position: Vector3i) = setOrigin(position.x, position.y, position.z)

    fun enableSymmetryX() = apply { symmetryX = true }
    fun enableSymmetryY() = apply { symmetryY = true }
    fun enableSymmetryZ() = apply { symmetryZ = true }

    fun disableSymmetryX() = apply { symmetryX = false }
    fun disableSymmetryY() = apply { symmetryY = false }
    fun disableSymmetryZ() = apply { symmetryZ = false }

    private fun labelFromLocation(location: Vector3i): String? {
        val labels = labels.filterValues { it == location }.keys
        return if (labels.isEmpty()) {
            null
        } else {
            labels.iterator().next()
        }
    }

    private fun calculateLocations(x: Int, y: Int, z: Int): List<Vector3i> {
        val locations = mutableListOf(Vector3i(x, y, z))

        if (symmetryX) {
            for (location in locations.toList()) {
                locations.add(Vector3i(-location.x, location.y, location.z))
            }
        }

        if (symmetryY) {
            for (location in locations.toList()) {
                locations.add(Vector3i(location.x, -location.y, location.z))
            }
        }

        if (symmetryZ) {
            for (location in locations.toList()) {
                locations.add(Vector3i(location.x, location.y, -location.z))
            }
        }

        return locations.distinct().map { it.add(origin) }
    }
}