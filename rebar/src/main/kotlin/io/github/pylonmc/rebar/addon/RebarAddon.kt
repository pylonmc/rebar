package io.github.pylonmc.rebar.addon

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.async.TaskExecutor
import io.github.pylonmc.rebar.async.scopes.PluginTaskScope
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.entity.EntityStorage
import io.github.pylonmc.rebar.i18n.RebarTranslator.Companion.translator
import io.github.pylonmc.rebar.i18n.customMiniMessage
import io.github.pylonmc.rebar.registry.RebarRegistry
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TranslatableComponent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.server.PluginDisableEvent
import org.bukkit.plugin.java.JavaPlugin
import org.jetbrains.annotations.ApiStatus
import java.util.*

/**
 * Welcome to the place where it all begins: the Rebar addon!
 */
interface RebarAddon : Keyed {

    /**
     * Must return `this`
     */
    val javaPlugin: JavaPlugin

    /**
     * The material to represent this addon in menus.
     */
    val material: Material

    /**
     * The language to fall back to if a language entry is not found for the user's language.
     *
     * It is recommended to make this configurable in your addon's config.yml
     */
    val defaultLanguage: Locale

    /**
     * The MiniMessage instance to use for parsing translations.
     *
     * Defaults to Rebar's custom MiniMessage instance
     * @see customMiniMessage
     */
    val miniMessage: MiniMessage
        get() = customMiniMessage

    /**
     * The name used to represent this addon in the guide and other places.
     */
    val displayName: TranslatableComponent
        get() = Component.translatable("${key.namespace}.addon")

    /**
     * The name used to represent this addon in the item tooltips.
     * By default, a blue italic `<your-addon-key>.addon` translation key.
     */
    val footerName: TranslatableComponent
        get() = displayName
            .decoration(TextDecoration.ITALIC, true)
            .color(NamedTextColor.BLUE)

    /**
     * Returns a [TaskExecutor] scoped to this plugin
     */
    @get:ApiStatus.NonExtendable
    val executor: TaskExecutor
        get() = executors.getOrPut(this) { TaskExecutor(PluginTaskScope(javaPlugin)) }

    /**
     * If you use something besides the default `<your-addon-key>.addon` translation key for the addon name,
     * set this to true to suppress warnings about the "missing" key.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("suppressAddonNameWarning")
    val suppressAddonNameWarning: Boolean
        get() = false

    override fun getKey(): NamespacedKey = NamespacedKey(javaPlugin, javaPlugin.name.lowercase())

    /**
     * Must be called as the first thing in your plugin's `onEnable`
     */
    @ApiStatus.NonExtendable
    fun registerWithRebar() {
        if (!Bukkit.getPluginManager().isPluginEnabled("Rebar")) {
            throw IllegalStateException("Rebar is not installed or not enabled (if Rebar is installed, has it errored?)")
        }

        RebarRegistry.ADDONS.register(this)
        if (!suppressAddonNameWarning) {
            for (locale in translator.languages) {
                if (!translator.canTranslateExact("${key.namespace}.addon", locale)) {
                    Rebar.logger.warning("${key.namespace} is missing the 'addon' translation key for ${locale.displayName}")
                }
            }
        }
    }

    @ApiStatus.Internal
    companion object : Listener {

        private val executors = WeakHashMap<RebarAddon, TaskExecutor>()

        @EventHandler
        private fun onPluginDisable(event: PluginDisableEvent) {
            val plugin = event.plugin
            if (plugin is RebarAddon) {
                executors.remove(plugin)?.cancel()
                BlockStorage.cleanup(plugin)
                RebarRegistry.BLOCKS.unregisterAllFromAddon(plugin)
                EntityStorage.cleanup(plugin)
                RebarRegistry.ENTITIES.unregisterAllFromAddon(plugin)
                RebarRegistry.GAMETESTS.unregisterAllFromAddon(plugin)
                RebarRegistry.ITEMS.unregisterAllFromAddon(plugin)
                RebarRegistry.RECIPE_TYPES.unregisterAllFromAddon(plugin)
                RebarRegistry.FLUIDS.unregisterAllFromAddon(plugin)
                RebarRegistry.RESEARCHES.unregisterAllFromAddon(plugin)
                RebarRegistry.ITEM_TAGS.unregisterAllFromAddon(plugin)
                RebarRegistry.BLOCK_TAGS.unregisterAllFromAddon(plugin)
                RebarRegistry.CONTEXTUAL_COMPONENT_RENDERERS.unregisterAllFromAddon(plugin)
                RebarRegistry.ADDONS.unregister(plugin)

                if (plugin is Rebar) {
                    plugin.preDisable()
                }
            }
        }
    }
}