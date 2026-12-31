package io.github.pylonmc.rebar.block.ownership

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.config.RebarBlockLimits
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.position.BlockPosition
import net.kyori.adventure.text.Component
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Listener
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.collections.iterator

class RespectPlayerLimits {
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

     fun add(player: UUID, key: NamespacedKey, blockPosition: BlockPosition) {
        val blockPositions = ownershipMap.getOrPut(player, ::ConcurrentHashMap)
        val positionList= blockPositions.getOrPut(key, ::mutableListOf)
        positionList.add(blockPosition)
        positionsMap[blockPosition] = Pair(player, key)
        refreshPDC()
    }

    fun remove(blockPosition: BlockPosition) {
        val (player, key) = positionsMap[blockPosition] ?: return

        positionsMap.remove(blockPosition)

        val typeToPositions = ownershipMap[player] ?: return
        val positions = typeToPositions[key] ?: return
        positions.remove(blockPosition)

        if (positions.isEmpty()) {
            typeToPositions.remove(key)
        }

        if (typeToPositions.isEmpty()) {
            ownershipMap.remove(player)
        }

        refreshPDC()
    }

    private fun refreshPDC() {
        Rebar.SERVER_STORAGE[PLAYER_OWNERSHIP_KEY, serializer] = ownershipMap
    }

    fun getPlacedBlocks(player: UUID, key: NamespacedKey): List<BlockPosition> {
        val blockPositions = ownershipMap[player]?.get(key) ?: return emptyList()
        return Collections.unmodifiableList(blockPositions)
    }

    fun getOwnerOf(blockPosition: BlockPosition) = positionsMap[blockPosition]?.first

    fun canPlayerPlace(player: Player, key: NamespacedKey): Boolean {
        if (player.hasPermission("rebar.ownership-ignore-limits.player")) return true

        val playerBlockLimit = limitOf(key)
        if (playerBlockLimit < 0) return true

        return playerBlockLimit >= getPlacedBlocks(player.uniqueId, key).size + 1
    }

    companion object : Listener {
        @JvmStatic
        val PLAYER_OWNERSHIP_KEY = NamespacedKey(Rebar, "player_ownership")

        private val serializer = RebarSerializers.MAP.mapTypeFrom(
            RebarSerializers.UUID,
            RebarSerializers.MAP.mapTypeFrom(
                RebarSerializers.NAMESPACED_KEY,
                RebarSerializers.LIST.listTypeFrom(RebarSerializers.BLOCK_POSITION)
            )
        )

        val instance by lazy {
            val pdcMap = Rebar.SERVER_STORAGE[PLAYER_OWNERSHIP_KEY, serializer]
            if (pdcMap == null) {
                val result = RespectPlayerLimits()
                result.refreshPDC()
                result
            } else {
                RespectPlayerLimits(pdcMap)
            }
        }

        @JvmStatic
        fun limitOf(key: NamespacedKey): Int {
            return RebarBlockLimits.PLAYER_LIMITS.getOrDefault(key, -1)
        }

        @JvmSynthetic
        fun processedPlacing(key: NamespacedKey, player: Player): Boolean {
            return instance.canPlayerPlace(player, key)
        }

        @JvmSynthetic
        fun processRemoval(blockPosition: BlockPosition) {
            instance.remove(blockPosition)
        }

        fun sendError(player: Player?, key: NamespacedKey) {
            val playerBlockLimit = limitOf(key)
            player?.sendMessage(
                Component.translatable(
                    "rebar.message.rebar_block_limit.player_limit",
                    RebarArgument.of("limit", playerBlockLimit),
                    RebarArgument.of("block-name",
                        RebarRegistry.BLOCKS[key]?.nameTranslationKey
                            ?: Component.translatable("rebar.message.rebar_block_limit.unknown_block")
                    )
                )
            )
        }
    }
}