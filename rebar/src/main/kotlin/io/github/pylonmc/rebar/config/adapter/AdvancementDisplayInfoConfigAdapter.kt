package io.github.pylonmc.rebar.config.adapter

import io.github.pylonmc.rebar.advancements.RebarAdvancement
import io.papermc.paper.advancement.AdvancementDisplay
import net.kyori.adventure.text.Component
import org.bukkit.NamespacedKey
import java.lang.reflect.Type

/**
 * Parses the `display-info` of the advancement [advancementKey]. The title and description are always the
 * translation keys `<namespace>.advancements.<key>.title` and `<namespace>.advancements.<key>.description`.
 *
 * ```yaml
 * display-info:
 *   icon:
 *     item: minecraft:diamond
 *     count: 1 # optional, 1 to 99
 *   frame: goal # optional: task (default), goal or challenge
 *   background: minecraft:gui/advancements/backgrounds/adventure # optional, only used on root advancements
 *   show-toast: true # optional, defaults to true
 *   announce-to-chat: true # optional, defaults to true
 *   hidden: false # optional, defaults to false
 * ```
 */
class AdvancementDisplayInfoConfigAdapter(private val advancementKey: NamespacedKey) :
    ConfigAdapter<RebarAdvancement.DisplayInfo> {

    override val type: Type = RebarAdvancement.DisplayInfo::class.java

    override fun convert(value: Any): RebarAdvancement.DisplayInfo {
        val section = ConfigAdapter.CONFIG_SECTION.convert(value)
        val iconSection = section.getSectionOrThrow("icon")
        val iconCount = iconSection.getIfPresent("count", ConfigAdapter.INTEGER) ?: 1
        require(iconCount in 1..99) { "Advancement icon count must be between 1 and 99, but was $iconCount" }
        val iconItem = iconSection.getOrThrow("item", ConfigAdapter.ITEM_TYPE_WRAPPER)
        // Air and blocks without an item form can't be shown as an icon
        require(runCatching { !iconItem.createItemStack(iconCount).isEmpty }.getOrDefault(false)) {
            "'${iconItem.key}' can't be used as an advancement icon"
        }
        return RebarAdvancement.DisplayInfo(
            RebarAdvancement.Icon(iconItem, iconCount),
            Component.translatable("${advancementKey.namespace}.advancements.${advancementKey.key}.title"),
            Component.translatable("${advancementKey.namespace}.advancements.${advancementKey.key}.description"),
            section.getIfPresent("frame", FRAME) ?: AdvancementDisplay.Frame.TASK,
            section.getIfPresent("background", ConfigAdapter.NAMESPACED_KEY),
            section.getIfPresent("show-toast", ConfigAdapter.BOOLEAN) ?: true,
            section.getIfPresent("announce-to-chat", ConfigAdapter.BOOLEAN) ?: true,
            section.getIfPresent("hidden", ConfigAdapter.BOOLEAN) ?: false
        )
    }

    private companion object {
        val FRAME = ConfigAdapter.ENUM.from<AdvancementDisplay.Frame>()
    }
}
