package io.github.pylonmc.rebar.advancements

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.item.ItemTypeWrapper
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.registry.RegistryHandler
import io.github.pylonmc.rebar.util.rebarKey
import io.papermc.paper.advancement.AdvancementDisplay
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.advancement.Advancement
import org.bukkit.entity.Player
import org.jetbrains.annotations.Contract
import java.util.logging.Level

/**
 * All non player specific data about an advancement is stored within this class.
 */
class RebarAdvancement(
    /**
     * The key of this advancement.
     */
    private val key: NamespacedKey,
    /**
     * The key of the parent of this advancement. May be null if this advancement is a root advancement, may point to a non-rebar advancement, and may not resolve at all.
     */
    val parent: NamespacedKey?,
    /**
     * The information on how to display this advancement, eg icon, title, description .etc
     */
    val displayInfo: DisplayInfo?,
    /**
     * The list of rewards that the player will receive upon completing this advancement, created by a [RebarAdvancementReward]
     */
    val rewards: List<AdvancementRewardInstance>,
    /** The list of criteria and the [AdvancementTriggerInstance] that complete them (only one trigger needs to fire for the criteria to complete)
     */
    val criteria: List<RebarCriteria>,
    /**
     * Which [criteria] must be completed, by name. The outer list is AND, each inner list is OR:
     * `[[a, b], [c]]` means "(a or b) and c". Every criterion must appear in at least one group.
     */
    val requirements: List<List<String>>,
) : Keyed, RegistryHandler {

    init {
        // Same rules vanilla enforces when loading datapack advancements.
        require(criteria.isNotEmpty()) {
            "Advancement $key must have at least one criterion (use a criterion with no triggers if it is only unlocked through code)"
        }
        val criterionNames = criteria.map { it.key }
        val duplicates = criterionNames.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        require(duplicates.isEmpty()) { "Advancement $key has duplicate criterion names: $duplicates" }
        require(requirements.isNotEmpty()) { "Advancement $key must have at least one requirements group" }
        require(requirements.none { it.isEmpty() }) { "Advancement $key has an empty requirements group" }
        val referenced = requirements.flatten().toSet()
        val unknown = referenced - criterionNames.toSet()
        require(unknown.isEmpty()) {
            "Advancement $key requirements reference unknown criteria $unknown (criteria: $criterionNames)"
        }
        val unreferenced = criterionNames.toSet() - referenced
        require(unreferenced.isEmpty()) {
            "Advancement $key has criteria $unreferenced that are not in any requirements group"
        }
    }

    /**
     * Where a player's [AdvancementPlayerData] for this advancement is stored in their PDC. Prefixed so that it can't
     * collide with other data stored under this advancement's namespace.
     */
    @get:JvmSynthetic
    internal val dataKey = rebarKey("advancements/${key.namespace}/${key.key}", RebarSerializers.ADVANCEMENT_PLAYER_DATA)

    override fun getKey(): NamespacedKey {
        return key
    }

    fun register() {
        RebarRegistry.ADVANCEMENTS.register(this)
    }

    override fun onRegister(registry: RebarRegistry<*>) {
        for (criterion in criteria) {
            for (instance in criterion.triggers) {
                val trigger = RebarRegistry.ADVANCEMENT_TRIGGERS[instance.triggerKey]
                    ?: error("Advancement $key uses trigger ${instance.triggerKey}, which is not registered")
                trigger.addInstance(instance)
            }
        }
        AdvancementsManager.onAdvancementRegistered(this)
    }

    override fun onUnregister(registry: RebarRegistry<*>) {
        for (criterion in criteria) {
            for (instance in criterion.triggers) {
                // The trigger may already be gone, e.g. if the addon which added it has been disabled
                RebarRegistry.ADVANCEMENT_TRIGGERS[instance.triggerKey]?.removeInstance(instance)
            }
        }
    }

    fun vanilla(): Advancement = Bukkit.getAdvancement(key) ?: error(
        "Advancement $key is not registered on the server."
    )

    /**
     * Awards [player] every criterion of this advancement, completing it.
     */
    fun grant(player: Player) {
        for (criterion in criteria) {
            grantCriteria(player, criterion.key)
        }
    }

    /**
     * Awards [player] the criterion [criteriaKey]. Rebar's saved progress is updated when the grant goes through
     * (another plugin may cancel it).
     *
     * @return true if the criterion was newly awarded
     * @throws IllegalArgumentException if this advancement has no criterion [criteriaKey]
     */
    fun grantCriteria(player: Player, criteriaKey: String): Boolean {
        requireCriteria(criteriaKey)
        return player.getAdvancementProgress(vanilla()).awardCriteria(criteriaKey)
    }

    /**
     * Revokes the criterion [criteriaKey] from [player]. Rebar's saved progress is updated when the revoke goes
     * through (another plugin may cancel it). If [player] had the criterion and the advancement
     * is left incomplete, its rewards are granted again the next time they complete it.
     *
     * @return true if the criterion was revoked
     * @throws IllegalArgumentException if this advancement has no criterion [criteriaKey]
     */
    fun revokeCriteria(player: Player, criteriaKey: String): Boolean {
        requireCriteria(criteriaKey)
        val progress = player.getAdvancementProgress(vanilla())
        // AdvancementsListener updates the saved progress from the revoke events
        if (criteriaKey in progress.awardedCriteria) return progress.revokeCriteria(criteriaKey)

        // Vanilla doesn't have the criterion, so no events will fire, but it could be restored from the saved progress
        val saved = player.persistentDataContainer.get(dataKey)
        if (saved == null || !saved.completedCriteria.remove(criteriaKey)) return false
        val stillComplete = requirements.all { group -> group.any { it in saved.completedCriteria } }
        player.persistentDataContainer.set(dataKey, saved.copy(completed = saved.completed && stillComplete))
        return true
    }

    /**
     * Revokes every criterion of this advancement from [player], as [revokeCriteria] does. Another plugin may cancel
     * some or all of the revokes.
     */
    fun revoke(player: Player) {
        for (criterion in criteria) {
            revokeCriteria(player, criterion.key)
        }
        // Criteria revokes can be canceled, so only remove the data if it's actually empty after trying to remove all of them
        if (player.getAdvancementProgress(vanilla()).awardedCriteria.isEmpty()) {
            player.persistentDataContainer.remove(dataKey.key())
        }
    }

    /**
     * Grants [player] this advancement's rewards, whether or not they have already received them. Rewards are
     * granted automatically the first time the advancement is completed. A reward that throws is logged and not
     * retried, and the remaining rewards are still granted.
     */
    fun grantRewards(player: Player) {
        for (reward in rewards) {
            try {
                reward.grant(player)
            } catch (e: Exception) {
                Rebar.logger.log(
                    Level.SEVERE,
                    "Error while granting reward ${reward.rewardKey} of advancement $key to ${player.name}",
                    e
                )
            }
        }
    }

    fun isUnlocked(player: Player): Boolean = player.getAdvancementProgress(vanilla()).isDone

    fun isCriteriaComplete(player: Player, criteriaKey: String): Boolean =
        player.getAdvancementProgress(vanilla()).awardedCriteria.contains(criteriaKey)

    fun isCriteriaComplete(player: Player, criteria: RebarCriteria): Boolean = isCriteriaComplete(player, criteria.key)

    private fun requireCriteria(criteriaKey: String) {
        require(criteria.any { it.key == criteriaKey }) {
            "Advancement $key has no criterion '$criteriaKey' (criteria: ${criteria.map { it.key }})"
        }
    }

    data class Icon(
        val itemType: ItemTypeWrapper,
        val count: Int
    )

    /**
     * Information about how to display a [RebarAdvancement]
     */
    data class DisplayInfo(
        /**
         * The item icon to show as the badge for this advancement
         */
        val icon: Icon,
        /**
         * The title of the advancement
         */
        val title: Component,
        /**
         * The description that appears when you hover over its title in the completion message or in the advancements page
         */
        val description: Component,
        /**
         * The frame around the icon, which represents what kind of advancement it is.
         */
        val iconFrame: AdvancementDisplay.Frame,
        /**
         * The texture tiled behind this advancement's tab, as a texture ID without the `textures/` prefix or `.png` suffix,
         * e.g. `minecraft:gui/advancements/backgrounds/adventure`. Only used on root advancements.
         */
        val background: NamespacedKey?,
        /**
         * Whether to show the toast in the corner of the player's screen when they unlock the advancement.
         */
        val showToast: Boolean,
        /**
         * Whether to announce the advancement's completion to everyone in the server chat.
         */
        val announceToChat: Boolean,
        /**
         * Whether the advancement is a hidden advancement, meaning that it doesn't show
         */
        val hidden: Boolean
    )

    companion object {
        @JvmStatic
        @Contract("null -> null")
        fun fromVanilla(advancement: Advancement?): RebarAdvancement? {
            if (advancement == null) return null
            return RebarRegistry.ADVANCEMENTS[advancement.key]
        }

        @JvmStatic
        @Contract("null -> null")
        fun fromKey(key: NamespacedKey?): RebarAdvancement? {
            if (key == null) return null
            return RebarRegistry.ADVANCEMENTS[key]
        }
    }
}
