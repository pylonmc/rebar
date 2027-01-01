package io.github.pylonmc.rebar.item.research

import io.github.pylonmc.rebar.item.research.Research.Companion.researchPoints
import io.github.pylonmc.rebar.registry.RebarRegistry
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer

object ResearchPlaceholders : PlaceholderExpansion() {
    @JvmField
    val placeholders: List<String> = listOf("points", "unlocked_count", "locked_count", "total_count", "<research>.cost", "<research>.unlocked", "<research>.locked")

    override fun onRequest(player: OfflinePlayer?, params: String): String? {
        if (params == "total_count") {
            return RebarRegistry.RESEARCHES.size().toString()
        } else if (player == null) {
            val pieces = params.split(".")
            if (pieces.size == 2 && pieces[1] == "cost") {
                val researchKey = NamespacedKey.fromString(pieces[0]) ?: return "Invalid research key"
                val research = RebarRegistry.RESEARCHES[researchKey] ?: return "Research not found"
                return research.cost?.toString()
            }
            return null
        } else if (params == "points") {
            return player.researchPoints.toString()
        } else if (params == "unlocked_count") {
            return Research.getResearches(player).size.toString()
        } else if (params == "locked_count") {
            return (RebarRegistry.RESEARCHES.size() - Research.getResearches(player).size).toString()
        } else {
            val pieces = params.split(".")
            if (pieces.size == 2) {
                val researchKey = NamespacedKey.fromString(pieces[0]) ?: return "Invalid research key"
                val research = RebarRegistry.RESEARCHES[researchKey] ?: return "Research not found"
                return when (pieces[1]) {
                    "unlocked" -> research.isResearchedBy(player).toString()
                    "locked" -> (!research.isResearchedBy(player)).toString()
                    "cost" -> research.cost?.toString()
                    else -> null
                }
            }
            return null
        }
    }

    override fun getPlaceholders(): List<String?> = placeholders

    override fun getIdentifier(): String = "rebarresearch"

    override fun getAuthor(): String = "Rebar"

    override fun getVersion(): String = "1.0.0"
}