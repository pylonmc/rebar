package io.github.pylonmc.rebar.advancements

import org.bukkit.NamespacedKey

/**
 * A player's backed-up progress for one Rebar advancement. See [AdvancementProgressManager].
 *
 * @property completedCriteria the names of the criteria the player currently has
 * @property completed whether rewards have been granted for the current completion, so that restoring progress doesn't
 * grant them again. Cleared when the advancement is revoked
 */
data class AdvancementPlayerPersistentData(
    val key: NamespacedKey,
    val completedCriteria: Set<String>,
    val completed: Boolean
)
