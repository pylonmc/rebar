package io.github.pylonmc.rebar.advancements

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.jetbrains.annotations.ApiStatus
import java.util.*

/**
 * Restores Rebar advancement progress from the source of truth that [AdvancementsListener] keeps in each player's PDC.
 *
 * Vanilla ignores progress for advancements that aren't registered when a player's advancements are loaded, and only
 * writes back the progress it loaded. So if the server ever runs while a Rebar advancement isn't registered (Rebar
 * disabled, failed to start, or that advancement failed to load), the next save permanently deletes its progress
 * from the vanilla advancements file. This class has the methods to restore that progress from the PDC.
 *
 * For Rebar advancements, the PDC is the source of truth and vanilla progress is only a copy of it. The PDC is updated
 * whenever a criterion is granted or revoked and when an advancement is completed or un-completed, so it never needs vanilla's progress to be saved.
 */
@ApiStatus.Internal
object AdvancementProgressManager {

    /**
     * Makes vanilla's progress of [player] on [advancements] match the PDC: awards every criterion that is in the PDC
     * but missing from vanilla, then revokes every criterion that vanilla has but the PDC does not. An advancement
     * with nothing saved in the PDC counts as no progress, so all of its vanilla progress is revoked.
     * To avoid toasts, this is called either on join or between `PlayerAdvancements.reload` and `flushDirty`, where the next packet resets the client's advancements
     * and chat announcements are suppressed by [AdvancementsListener] via [isRestoring].
     */
    @JvmStatic
    fun restore(player: Player, advancements: Iterable<RebarAdvancement>) {
        // Only add/remove if not already restoring, so a nested call can't end suppression early
        val started = restoring.add(player.uniqueId)
        try {
            restoreAll(player, advancements)
        } finally {
            if (started) {
                restoring.remove(player.uniqueId)
            }
        }
    }

    /**
     * Whether [player]'s progress is currently being restored. Advancements are completed synchronously inside
     * `awardCriteria`, so this is true during any `PlayerAdvancementDoneEvent` caused by a restore.
     */
    @JvmStatic
    fun isRestoring(player: Player): Boolean = player.uniqueId in restoring

    private val restoring = mutableSetOf<UUID>()

    private fun restoreAll(player: Player, advancements: Iterable<RebarAdvancement>) {
        for (advancement in advancements) {
            val vanilla = Bukkit.getAdvancement(advancement.key) ?: continue
            val progress = player.getAdvancementProgress(vanilla)
            val awarded = progress.awardedCriteria
            val criterionNames = advancement.criteria.mapTo(HashSet()) { it.key }
            val saved = player.persistentDataContainer.get(advancement.dataKey)?.completedCriteria ?: emptySet()
            for (criterion in saved) {
                // Skip criteria that have since been removed from the advancement's config
                if (criterion in criterionNames && criterion !in awarded) {
                    progress.awardCriteria(criterion)
                }
            }
            // Only after awarding, so that an advancement that stays completed is never briefly un-completed, which
            // would grant its rewards again
            for (criterion in progress.awardedCriteria.filter { it !in saved }) {
                progress.revokeCriteria(criterion)
            }
        }
    }
}
