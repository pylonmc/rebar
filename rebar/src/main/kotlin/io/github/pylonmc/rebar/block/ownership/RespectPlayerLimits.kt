package io.github.pylonmc.rebar.block.ownership

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.block.RebarBlock
import io.github.pylonmc.rebar.config.RebarBlockLimits
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.github.pylonmc.rebar.util.position.ChunkPosition
import net.kyori.adventure.text.Component
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.Listener
import org.checkerframework.checker.units.qual.degrees
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.collections.iterator

class RespectPlayerLimits {
    private val playerBlockCounts: MutableMap<UUID, MutableMap<NamespacedKey, Int>> = ConcurrentHashMap()
    private val chunkBlockCounts: MutableMap<ChunkPosition, MutableMap<UUID, MutableMap<NamespacedKey, Int>>> = ConcurrentHashMap()

    private constructor()

    private constructor(playerBlockCounts: Map<UUID, Map<NamespacedKey, Int>>) {
        for ((uuid, nsMap) in playerBlockCounts) {
            this.playerBlockCounts[uuid] = mutableMapOf()
            for ((nsKey, amount) in nsMap) {
                this.playerBlockCounts[uuid]!![nsKey] = amount
            }
        }
    }

     fun add(player: UUID, key: NamespacedKey, blockPosition: BlockPosition) {
        val setNew = playerBlockCounts.getOrPut(player, ::mutableMapOf).getOrDefault(key, 0) + 1
        playerBlockCounts[player]!![key] = setNew
        val chPos = blockPosition.chunk
        val newChunkAmount = chunkBlockCounts
            .getOrPut(chPos, ::mutableMapOf)
            .getOrPut(player, ::mutableMapOf)
            .getOrDefault(key, 0)

        chunkBlockCounts[chPos]!![player]!![key] = newChunkAmount + 1

        refreshPDC()
    }

    fun remove(rebarBlock: RebarBlock) {
        val owner = rebarBlock.owner ?: return
        val key = rebarBlock.key

        val map = playerBlockCounts[owner] ?: return
        val original = map[key] ?: return

        val decremented = original - 1;
        if (decremented > 0) {
            map[key] = decremented
        } else {
            map.remove(key)
        }

        if (map.isEmpty()) {
            playerBlockCounts.remove(owner)
        }

        refreshPDC()
    }

    private fun refreshPDC() {
        Rebar.SERVER_STORAGE[PLAYER_OWNERSHIP_KEY, serializer] = playerBlockCounts
    }

    fun getPlacedBlocks(player: UUID, key: NamespacedKey): Int {
        return playerBlockCounts[player]?.get(key) ?: 0
    }

    fun canPlayerPlace(player: Player, key: NamespacedKey): Boolean {
        if (player.hasPermission("rebar.ownership-ignore-limits.player")) return true

        val playerBlockLimit = limitOf(key)
        if (playerBlockLimit < 0) return true

        return playerBlockLimit >= getPlacedBlocks(player.uniqueId, key) + 1
    }

    companion object : Listener {
        @JvmStatic
        val PLAYER_OWNERSHIP_KEY = NamespacedKey(Rebar, "player_ownership")

        private val serializer = RebarSerializers.MAP.mapTypeFrom(
            RebarSerializers.UUID,
            RebarSerializers.MAP.mapTypeFrom(
                RebarSerializers.NAMESPACED_KEY,
                RebarSerializers.INTEGER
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
        fun processRemoval(rebarBlock: RebarBlock) {
            instance.remove(rebarBlock)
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