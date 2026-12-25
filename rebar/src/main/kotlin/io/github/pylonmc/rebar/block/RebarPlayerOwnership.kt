package io.github.pylonmc.rebar.block

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.util.position.BlockPosition
import net.kyori.adventure.text.Component
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Listener
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.*
import java.util.concurrent.ConcurrentHashMap

class RebarPlayerOwnership {
    private val ownershipMap: MutableMap<UUID, MutableMap<NamespacedKey, MutableList<BlockPosition>>> = ConcurrentHashMap()
    private val positionsMap: MutableMap<BlockPosition, Pair<UUID, NamespacedKey>> = ConcurrentHashMap()

    private constructor()

    private constructor(constantMap : Map<UUID, Map<NamespacedKey, MutableList<BlockPosition>>>) {
        for ((player, map) in constantMap) {
            for ((key, positions) in map) {
                for (position in positions) {
                    positionsMap[position] = Pair(player, key)
                    ownershipMap
                        .getOrPut(player, ::ConcurrentHashMap)
                        .getOrPut(key, ::mutableListOf)
                        .add(position)
                }
            }
        }
    }

    @JvmSynthetic
    internal fun add(player: UUID, key: NamespacedKey, blockPosition: BlockPosition) {
        val blockPositions = ownershipMap.getOrPut(player, ::ConcurrentHashMap)
        val positionList= blockPositions.getOrPut(key, ::mutableListOf)
        positionList.add(blockPosition)
        positionsMap[blockPosition] = Pair(player, key)
        refreshPDC()
    }

    @JvmSynthetic
    internal fun remove(blockPosition: BlockPosition) {
        val (player, key) = positionsMap[blockPosition] ?: return

        positionsMap.remove(blockPosition)
        ownershipMap[player]!![key]!!.remove(blockPosition)
        refreshPDC()
    }

    private fun refreshPDC() {
        Rebar.SERVER_STORAGE.pdc[PLAYER_OWNERSHIP_KEY, DataType] = this
    }

    fun getPlacedBlocks(player: UUID, key: NamespacedKey): List<BlockPosition> {
        val typeBlockMap = ownershipMap.getOrPut(player, ::ConcurrentHashMap)
        val blockPositions = typeBlockMap.getOrPut(key, ::mutableListOf)
        return Collections.unmodifiableList(blockPositions)
    }

    fun getOwnerOf(blockPosition: BlockPosition) = positionsMap[blockPosition]?.first

    fun canAdd(player: UUID, key: NamespacedKey): Boolean {
        val playerBlockLimit = limitOf(key)
        if (playerBlockLimit < 0) return true

        return playerBlockLimit >= getPlacedBlocks(player, key).size + 1
    }

    // here because I don't want to expose the maps or ctors, or anything really
    private object DataType : PersistentDataType<PersistentDataContainer, RebarPlayerOwnership> {
        private val serializer = RebarSerializers.MAP.mapTypeFrom(
            RebarSerializers.UUID,
            RebarSerializers.MAP.mapTypeFrom(
                RebarSerializers.NAMESPACED_KEY,
                RebarSerializers.LIST.listTypeFrom(RebarSerializers.BLOCK_POSITION)
            )
        )

        override fun getPrimitiveType(): Class<PersistentDataContainer> = PersistentDataContainer::class.java

        override fun getComplexType(): Class<RebarPlayerOwnership> = RebarPlayerOwnership::class.java

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): RebarPlayerOwnership {
            val map = serializer.fromPrimitive(primitive, context);
            return RebarPlayerOwnership(map)
        }

        override fun toPrimitive(
            complex: RebarPlayerOwnership,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            return serializer.toPrimitive(complex.ownershipMap, context)
        }
    }

    companion object : Listener {
        @JvmStatic
        val PLAYER_OWNERSHIP_KEY = NamespacedKey(Rebar, "player_ownership")

        @JvmStatic
        fun getOwnership(): RebarPlayerOwnership {
            var result = Rebar.SERVER_STORAGE.pdc[PLAYER_OWNERSHIP_KEY, DataType]
            if (result == null) {
                result = RebarPlayerOwnership()
                result.refreshPDC()
            }

            return result
        }

        @JvmStatic
        fun limitOf(key: NamespacedKey): Int {
            val section = ConfigSection.fromSettings(key)
            return section.get($$"rebar$player-block-limit", ConfigAdapter.INTEGER, -1)
        }

        @JvmSynthetic
        fun processedPlacing(key: NamespacedKey, context: BlockCreateContext): RebarBlockResult {
            if (context !is BlockCreateContext.PlayerPlace) return RebarBlockResult.IGNORE
            val player = context.player
            val ownership = getOwnership()

            val playerId = player.uniqueId
            if (ownership.canAdd(playerId, key)) {
                return RebarBlockResult.ALLOW
            }

            val playerBlockLimit = limitOf(key)
            player.sendMessage(
                Component.translatable(
                    "rebar.message.rebar_block_limit.player_limit",
                    RebarArgument.of("limit", playerBlockLimit)
                )
            )

            return RebarBlockResult.DENY
        }

        @JvmSynthetic
        fun processRemoval(blockPosition: BlockPosition) {
            val ownership = getOwnership()
            ownership.remove(blockPosition)
        }

        fun sendError(player: Player, key: NamespacedKey) {
            val playerBlockLimit = limitOf(key)
            player.sendMessage(
                Component.translatable(
                    "rebar.message.rebar_block_limit.player_limit",
                    RebarArgument.of("limit", playerBlockLimit)
                )
            )
        }
    }
}