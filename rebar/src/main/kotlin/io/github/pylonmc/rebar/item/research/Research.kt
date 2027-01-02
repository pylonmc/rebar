package io.github.pylonmc.rebar.item.research

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.item.RebarItem
import io.github.pylonmc.rebar.item.RebarItemSchema
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder
import io.github.pylonmc.rebar.item.research.Research.Companion.canPickUp
import io.github.pylonmc.rebar.recipe.vanilla.BukkitRecipeType
import io.github.pylonmc.rebar.recipe.vanilla.VanillaRecipeType
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.ConfettiParticle
import io.github.pylonmc.rebar.util.persistentData
import io.github.pylonmc.rebar.util.rebarKey
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityPickupItemEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.inventory.ItemStack
import kotlin.math.min

/**
 * A Rebar research as seem in the 'researches' guide section.
 *
 * Researches typically have a research point [cost] specified. However, this
 * is optional, and you can implement your own methods to unlock a research.
 *
 * @property cost If null, the research cannot be unlocked using points
 * @property unlocks The keys of the items that are unlocked by this research
 */
class Research(
    private val key: NamespacedKey,
    private val itemTemplate: ItemStack,
    val name: Component,
    val cost: Long?,
    val unlocks: Set<NamespacedKey>
) : Keyed {

    val item: ItemStack
        get() = ItemStackBuilder.copyOf(itemTemplate)
            .disableRebarFooter()
            .disableStory()
            .clearLore()
            .stack

    /**
     * A constructor that sets the name to a default language file key.
     */
    constructor(key: NamespacedKey, item: ItemStack, cost: Long?, vararg unlocks: NamespacedKey) : this(
        key,
        item,
        Component.translatable("${key.namespace}.research.${key.key}"),
        cost,
        unlocks.toSet()
    )

    fun register() {
        for (itemId in unlocks) {
            if (itemId !in RebarRegistry.ITEMS) {
                Rebar.logger.warning("Research ${this.key} includes non-existent item id $itemId")
            }
        }
        RebarRegistry.RESEARCHES.register(this)
    }

    /**
     * Adds the research to the [player].
     *
     * @param sendMessage If set, sends a message to notify the player that they
     * have unlocked the research
     *
     * @param effects If set, plays the configured confetti and sounds for the player
     *
     * @return Whether the research was successfully added to the [player]
     *
     * @see Player.addResearches
     */
    @JvmOverloads
    fun addTo(player: Player, sendMessage: Boolean = true, effects: Boolean = true): Boolean {
        return player.addResearch(this, sendMessage, effects)
    }

    /**
     * Removes the research from the [player].
     *
     * @return Whether the research was successfully removed from the [player]
     *
     * @see Player.removeResearches
     */
    fun removeFrom(player: Player): Boolean {
        return player.removeResearch(this)
    }

    /**
     * @return Whether the [player] has unlocked this research.
     *
     * @see Player.hasResearches
     */
    fun isResearchedBy(player: OfflinePlayer): Boolean {
        return player.hasResearch(this)
    }

    override fun getKey() = key

    override fun equals(other: Any?): Boolean = other is Research && this.key == other.key

    override fun hashCode(): Int = key.hashCode()

    companion object : Listener {
        private val researchesKey = rebarKey("researches", RebarSerializers.LIST.listTypeFrom(RebarSerializers.NAMESPACED_KEY))
        private val researchPointsKey = rebarKey("research_points", RebarSerializers.LONG)
        private val researchConfettiKey = rebarKey("research_confetti", RebarSerializers.BOOLEAN)
        private val researchSoundsKey = rebarKey("research_sounds", RebarSerializers.BOOLEAN)

        @JvmStatic
        var Player.researchPoints: Long by persistentData(researchPointsKey, 0)

        @JvmStatic
        val OfflinePlayer.researchPoints: Long
            get() = persistentDataContainer.getOrDefault(researchPointsKey, 0)

        @JvmStatic
        var Player.researchConfetti: Boolean by persistentData(researchConfettiKey, true)

        @JvmStatic
        var Player.researchSounds: Boolean by persistentData(researchSoundsKey, true)

        @JvmStatic
        fun getResearches(player: OfflinePlayer): List<Research> {
            val researches = player.persistentDataContainer.get(researchesKey) ?: return listOf()
            return researches.mapNotNull { RebarRegistry.RESEARCHES[it] }
        }

        @JvmStatic
        fun setResearches(player: Player, researches: List<Research>) {
            player.persistentDataContainer.set(researchesKey, researches.map { it.key })
        }

        /**
         * Adds the research to the [player].
         *
         * @param sendMessage If set, sends a message to notify the player that they
         * have unlocked the research
         *
         * @param effects If set, plays the configured confetti and sounds for the player
         *
         * @return Whether the [research] was successfully added to the player
         *
         * @see Player.addResearches
         */
        @JvmStatic
        @JvmOverloads
        fun Player.addResearch(research: Research, sendMessage: Boolean = false, effects: Boolean = true): Boolean
                = addResearches(listOf(research), sendMessage, effects).isNotEmpty()

        /**
         * Tries to add all the [researches] to this player. Any researches already
         * unlocked by the player will be ignored.
         *
         * @param sendMessage If set, sends a message to notify the player that they
         * have unlocked each research
         *
         * @param effects If set, plays the configured confetti and sounds for the player
         * for each research unlocked
         *
         * @return The researches that were successfully added to the player
         */
        @JvmStatic
        @JvmOverloads
        fun Player.addResearches(researches: Collection<Research>, sendMessage: Boolean = false, effects: Boolean = true): Collection<Research> {
            val existingResearches = getResearches(this)
            val newResearches = researches.filterNot { it in existingResearches }
            if (newResearches.isEmpty()) return emptyList()

            setResearches(this, existingResearches + newResearches)

            val recipes = mutableSetOf<NamespacedKey>()
            for (type in RebarRegistry.RECIPE_TYPES) {
                if (type !is BukkitRecipeType<*>) continue
                for (recipe in type) {
                    val schema = recipe.resultRebarItemSchema ?: continue
                    for (research in newResearches) {
                        if (schema.key in research.unlocks) {
                            recipes.add(recipe.key)
                            break
                        }
                    }
                }
            }
            discoverRecipes(recipes)

            if (sendMessage) {
                for (research in newResearches) {
                    sendMessage(
                        Component.translatable(
                            "rebar.message.research.unlocked",
                            RebarArgument.of("research", research.name)
                        )
                    )
                }
            }

            if (effects) {
                if (researchConfetti) {
                    var totalConfetti = 0
                    for (research in newResearches) {
                        val multiplier = (research.cost?.toDouble() ?: 0.0) * RebarConfig.ResearchConfig.MULTIPLIER_CONFETTI_AMOUNT
                        val amount = (RebarConfig.ResearchConfig.BASE_CONFETTI_AMOUNT * multiplier).toInt()
                        val researchConfetti = min(amount, RebarConfig.ResearchConfig.MAX_CONFETTI_AMOUNT)
                        totalConfetti += researchConfetti
                    }
                    ConfettiParticle.spawnMany(location, totalConfetti).get()
                }

                if (researchSounds) {
                    for ((delay, sound) in RebarConfig.ResearchConfig.SOUNDS) {
                        Bukkit.getScheduler().runTaskLater(Rebar, Runnable {
                            playSound(sound.create(), Sound.Emitter.self())
                        }, delay)
                    }
                }
            }
            return newResearches
        }

        /**
         * Removes the [research] from the player.
         *
         * @return Whether the [research] was successfully removed from the player
         *
         * @see Player.removeResearches
         */
        @JvmStatic
        fun Player.removeResearch(research: Research): Boolean
                = removeResearches(listOf(research)).isNotEmpty()


        /**
         * Tries to remove all the specified [researches] from the player.
         *
         * @return The researches that were successfully removed from the player
         */
        @JvmStatic
        fun Player.removeResearches(researches: Collection<Research>): Collection<Research> {
            val existingResearches = getResearches(this)
            val removed = researches.filterTo(mutableSetOf()) { it in existingResearches }
            if (removed.isEmpty()) return emptyList()

            setResearches(this, existingResearches - removed)
            val recipes = mutableListOf<NamespacedKey>()
            for (type in RebarRegistry.RECIPE_TYPES) {
                if (type !is BukkitRecipeType<*>) continue
                for (recipe in type) {
                    val schema = recipe.resultRebarItemSchema ?: continue
                    for (research in removed) {
                        if (schema.key in research.unlocks) {
                            recipes.add(recipe.key)
                            break
                        }
                    }
                }
            }
            undiscoverRecipes(recipes)
            return removed
        }

        /**
         * @return Whether the player has unlocked the specified [research].
         *
         * @see Player.hasResearches
         */
        @JvmStatic
        fun OfflinePlayer.hasResearch(research: Research): Boolean
            = getResearches(this).contains(research)

        /**
         * @return Whether the player has unlocked  all the specified [researches].
         */
        @JvmStatic
        fun OfflinePlayer.hasResearches(researches: Collection<Research>): Boolean
            = getResearches(this).containsAll(researches)

        @JvmStatic
        @JvmOverloads
        @JvmName("checkItemDisabled")
        fun Player.checkItemEnabled(schema: RebarItemSchema, sendMessage: Boolean = false): Boolean {
            if (schema.isDisabled) {
                if (sendMessage) {
                    this.sendMessage(
                        Component.translatable(
                            "rebar.message.disabled.message",
                            RebarArgument.of("item", schema.getOriginalTemplate().effectiveName()),
                        )
                    )
                }
                return false
            }
            return true
        }

        @JvmStatic
        @JvmOverloads
        @JvmName("checkPlayerResearched")
        fun Player.checkResearched(schema: RebarItemSchema, sendMessage: Boolean = false): Boolean {
            if (!RebarConfig.ResearchConfig.ENABLED) return true

            val research = schema.research ?: return true

            val canUse = this.hasResearch(research)
            if (!canUse && sendMessage) {
                var researchName = research.name
                if (research.cost != null) {
                    researchName = researchName
                        .hoverEvent(
                            HoverEvent.showText(
                                Component.translatable(
                                    "rebar.message.research.click_to_research",
                                    RebarArgument.of("points", research.cost)
                                )
                            )
                        )
                        .clickEvent(ClickEvent.runCommand("/rebar research discover ${research.key}"))
                }
                this.sendMessage(
                    Component.translatable(
                        "rebar.message.research.unknown",
                        RebarArgument.of("item", schema.getOriginalTemplate().effectiveName()),
                        RebarArgument.of("research", researchName)
                    )
                )
            }

            return canUse
        }

        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerCraft")
        fun Player.canCraft(item: RebarItem, sendMessage: Boolean = false): Boolean
            = canCraft(item.schema, sendMessage)

        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerCraft")
        fun Player.canCraft(key: NamespacedKey, sendMessage: Boolean = false): Boolean
                = RebarRegistry.ITEMS[key]?.let { canCraft(it, sendMessage) } ?: false

        /**
         * Checks whether a player can craft an item (ie has the associated research, or
         * has permission to bypass research).
         *
         * @param sendMessage Whether, if the player cannot craft the item, a message should be sent to them
         * to notify them of this fact
         */
        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerCraft")
        fun Player.canCraft(schema: RebarItemSchema, sendMessage: Boolean = false): Boolean {
            return checkItemEnabled(schema, sendMessage) && checkResearched(schema, sendMessage)
        }

        /**
         * Checks whether a player can pick up an item (ie has the associated research, or
         * has permission to bypass research).
         *
         * @param sendMessage Whether, if the player cannot pick up the item, a message should be sent to them
         * to notify them of this fact
         */
        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerPickUp")
        fun Player.canPickUp(item: RebarItem, sendMessage: Boolean = false): Boolean = canPickUp(item.schema, sendMessage)

        /**
         * Checks whether a player can pick up an item based off its key (ie has the associated
         * research, or has permission to bypass research).
         *
         * @param sendMessage Whether, if the player cannot pick up the item, a message should be sent to them
         * to notify them of this fact
         */
        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerPickUp")
        fun Player.canPickUp(key: NamespacedKey, sendMessage: Boolean = false): Boolean
                = RebarRegistry.ITEMS[key]?.let { canPickUp(it, sendMessage) } ?: false

        /**
         * Checks whether a player can pick up an item (ie has the associated research, or
         * has permission to bypass research).
         *
         * @param sendMessage Whether, if the player cannot pick up the item, a message should be sent to them
         * to notify them of this fact
         */
        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerPickUp")
        fun Player.canPickUp(item: RebarItemSchema, sendMessage: Boolean = false): Boolean = checkResearched(item, sendMessage)

        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerUse")
        fun Player.canUse(item: RebarItem, sendMessage: Boolean = false): Boolean
            = canUse(item.schema, sendMessage)

        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerUse")
        fun Player.canUse(key: NamespacedKey, sendMessage: Boolean = false): Boolean
                = RebarRegistry.ITEMS[key]?.let { canUse(it, sendMessage) } ?: false

        /**
         * Checks whether a player can use an item (ie has the associated research, or
         * has permission to bypass research).
         *
         * @param sendMessage Whether, if the player cannot use the item, a message should be sent to them
         * to notify them of this fact
         */
        @JvmStatic
        @JvmOverloads
        @JvmName("canPlayerUse")
        fun Player.canUse(schema: RebarItemSchema, sendMessage: Boolean = false): Boolean {
            return checkItemEnabled(schema, sendMessage) && checkResearched(schema, sendMessage)
        }

        @EventHandler
        private fun onPlayerPickup(event: EntityPickupItemEvent) {
            val entity = event.entity
            if (entity is Player) {
                val schema = RebarItemSchema.fromStack(event.item.itemStack) ?: return

                if (!entity.canPickUp(schema, sendMessage = true)) {
                    // See net.minecraft.world.entity.item.ItemEntity#setDefaultPickUpDelay
                    event.item.pickupDelay = 10
                    event.isCancelled = true
                }
            }
        }

        @EventHandler
        private fun onPlayerOpenInventory(event: InventoryOpenEvent) {
            (event.player as Player).ejectUnknownItems()
        }

        @EventHandler
        private fun onPlayerCloseInventory(event: InventoryCloseEvent) {
            (event.player as Player).ejectUnknownItems()
        }

        @EventHandler
        private fun onJoin(e: PlayerJoinEvent) {
            if (!RebarConfig.ResearchConfig.ENABLED) return
            val player = e.player

            // discover only the recipes that have no research whenever an ingredient is added to the inventory
            for (recipeType in RebarRegistry.RECIPE_TYPES) {
                if (recipeType !is VanillaRecipeType<*>) continue
                for (recipe in recipeType) {
                    if (recipe.key in VanillaRecipeType.nonRebarRecipes) continue
                    val research = recipe.resultRebarItemSchema?.research
                    if (research != null) continue
                    player.discoverRecipe(recipe.key)
                }
            }
        }


        @JvmStatic
        fun loadFromConfig(section: ConfigSection, key : NamespacedKey) : Research? {

            try {
                val item = section.getOrThrow("item", ConfigAdapter.ITEM_STACK)
                val name = section.get("name", ConfigAdapter.STRING) ?: "${key.namespace}.research.${key.key}"
                val cost = section.get("cost", ConfigAdapter.LONG)
                val unlocks = section.get("unlocks", ConfigAdapter.SET.from(ConfigAdapter.NAMESPACED_KEY)) ?: emptySet()

                return Research(key, item, Component.translatable(name), cost, unlocks)
            } catch (e: Exception) {
                Rebar.logger.severe("Failed to load research '$key' from config")
                e.printStackTrace()
                return null
            }
        }
    }
}

@JvmSynthetic
private fun Player.ejectUnknownItems() {
    val toRemove = inventory.contents.filterNotNull().filter { item ->
        val schema = RebarItemSchema.fromStack(item)
        schema != null && !canPickUp(schema, sendMessage = true)
    }
    for (item in toRemove) {
        inventory.removeItemAnySlot(item)
        dropItem(item)
    }
}
