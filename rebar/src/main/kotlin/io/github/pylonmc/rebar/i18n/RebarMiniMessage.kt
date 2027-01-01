@file:JvmName("RebarMiniMessage")

package io.github.pylonmc.rebar.i18n

import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.gui.unit.MetricPrefix
import io.github.pylonmc.rebar.util.removeStyle
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import net.kyori.adventure.text.TextReplacementConfig
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.minimessage.Context
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.tag.Modifying
import net.kyori.adventure.text.minimessage.tag.Tag
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Material
import org.bukkit.NamespacedKey

/**
 * Rebar's custom MiniMessage instance with custom tags. This instance is used when translating
 * any Rebar translation keys.
 *
 * NOTE: If adding/removing/modifying a tag, please update https://pylonmc.github.io/documentation/reference/language-system/tags/
 *
 * ### Custom Tags
 * - `<arrow>`|`<arrow:\[color\]>` - Inserts a right arrow (→) with the specified color (default: 0x666666)
 * - `<guidearrow> - Shorthand for `<arrow:0x653d6d>`
 * - `<diamond>`|`<diamond:\[color\]>` - Inserts a diamond (◆) with the specified color (default: 0x666666)
 * - `<star>`|`<star:\[color\]>` - Inserts a star (★) with the specified color (default: [NamedTextColor.BLUE])
 * - `<insn></insn>` - Applies a yellow styling (0xf9d104), used for instructions
 * - `<guidehint></guidehint>` - Applies a light purple styling (0xeac5f4), used for guide hints
 * - `<guideinsn></guideinsn>` - Applies a purple styling (0xc907f4), used for guide instructions
 * - `<story></story>` - Applies a light purple italic styling (0xcc9bf2), used for story text
 * - `<attr></attr>` - Applies a cyan styling (0xa9d9e8), used for attributes
 * - `<unit:\[prefix\]:\[unit\]></unit>` - Formats a **constant** number as a unit, with an optional metric prefix; the unit is a namespaced key and may span 2 arguments (e.g., `<unit:rebar:blocks>`, `<unit:kilo:rebar:blocks>`)
 * - `<nbsp></nbsp>` - Replaces spaces with non-breaking spaces ( ), useful for preventing line breaks in lore
 * - `<item:\[item_name\]>` - Renders the translated name of a vanilla/Rebar item (e.g., `<item:stone>` → "Stone", `<item:pylon:loupe>` → "Loupe")
 * - `<fluid:\[fluid_name\]` - Renders the translated name of a vanilla/Rebar fluid (e.g., `<item:water>` → "Water", `<item:pylon:steam>` → "Steam")
 * - `<entity:\[entity_type\]>` - Renders the translated name of an entity type (e.g., `<entity:creeper>` → "Creeper")
 * - `<effect:\[effect_type\]>` - Renders the translated name of a potion effect (e.g., `<effect:speed>` → "Speed")
 * - `<enchant:\[enchant_name\]>` - Renders the translated name of an enchantment (e.g., `<enchant:sharpness>` → "Sharpness")
 * - `<biome:\[biome_name\]>` - Renders the translated name of a biome (e.g., `<biome:plains>` → "Plains")
 *   
 * For item, entity, effect, enchant, and biome tags:
 * - If no namespace is provided (e.g., `stone`), it defaults to `minecraft:stone`
 * - Full namespaced keys are supported (e.g., `myplugin:custom_item`)
 * - For custom items without a minecraft translation, falls back to rebar-style key (e.g., `rebar:custom`)
 */
val customMiniMessage = MiniMessage.builder()
    .tags(TagResolver.standard())
    .editTags {
        it.tag("arrow", ::arrow)
        it.tag("guidearrow", ::guidearrow)
        it.tag("diamond", ::diamond)
        it.tag("star", ::star)
        it.tag("insn") { _, _ -> Tag.styling(TextColor.color(0xf9d104)) }
        it.tag("guidehint") { _, _ -> Tag.styling(TextColor.color(0xeac5f4), TextDecoration.ITALIC) }
        it.tag("guideinsn") { _, _ -> Tag.styling(TextColor.color(0xc907f4)) }
        it.tag("story") { _, _ ->
            Tag.styling { builder ->
                builder.color(TextColor.color(0xde76e0)).decorate(TextDecoration.ITALIC)
            }
        }
        it.tag("attr") { _, _ -> Tag.styling(TextColor.color(0xa9d9e8)) }
        it.tag("unit", ::unit)
        it.tag("nbsp", ::nbsp)
        it.tag("item", ::item)
        it.tag("fluid", ::fluid)
        it.tag("entity", ::entity)
        it.tag("effect", ::effect)
        it.tag("enchant", ::enchantment)
        it.tag("biome", ::biome)
    }
    .strict(false)
    .build()

private fun arrow(args: ArgumentQueue, @Suppress("unused") ctx: Context): Tag {
    val color = args.peek()?.value()?.let(::parseColor) ?: TextColor.color(0x666666)
    return Tag.selfClosingInserting(Component.text("\u2192").color(color))
}

private fun guidearrow(args: ArgumentQueue, @Suppress("unused") ctx: Context): Tag {
    val color = TextColor.color(0x653d6d)
    return Tag.selfClosingInserting(Component.text("\u2192").color(color))
}

private fun diamond(args: ArgumentQueue, @Suppress("unused") ctx: Context): Tag {
    val color = args.peek()?.value()?.let(::parseColor) ?: TextColor.color(0x666666)
    return Tag.selfClosingInserting(Component.text("\u25C6").color(color))
}

private fun star(args: ArgumentQueue, @Suppress("unused") ctx: Context): Tag {
    val color = args.peek()?.value()?.let(::parseColor) ?: NamedTextColor.BLUE
    return Tag.selfClosingInserting(Component.text("\u2605").color(color))
}

private fun unit(args: ArgumentQueue, @Suppress("unused") ctx: Context): Tag {
    val args = args.iterator().asSequence().toList()
    var prefix: MetricPrefix? = null
    // MiniMessage splits arguments on ':', so a namespaced key spans 2 arguments;
    // 2 arguments are ambiguous between <namespace:key> and <prefix> <key>
    val unitName = when (args.size) {
        1 -> args[0].value()
        2 -> {
            val key = NamespacedKey.fromString("${args[0].value()}:${args[1].value()}")
            if (key != null && key in RebarRegistry.UNITS) {
                key.toString()
            } else {
                prefix = MetricPrefix.entries.firstOrNull { it.name == args[0].value().uppercase() }
                    ?: throw ctx.newException("Invalid metric prefix: ${args[0].value()}")
                args[1].value()
            }
        }
        3 -> {
            prefix = MetricPrefix.entries.firstOrNull { it.name == args[0].value().uppercase() }
                ?: throw ctx.newException("Invalid metric prefix: ${args[0].value()}")
            "${args[1].value()}:${args[2].value()}"
        }
        else -> throw ctx.newException("Expected 1, 2, or 3 arguments, got ${args.size}")
    }
    val unitKey = NamespacedKey.fromString(unitName)
        ?: throw ctx.newException("Invalid unit key: $unitName")
    val unit = RebarRegistry.UNITS[unitKey]
        ?: throw ctx.newException("No such unit: $unitName")
    return Replacing {
        val content = PlainTextComponentSerializer.plainText().serialize(it).trim()
        val number = content.toBigDecimalOrNull() ?: throw ctx.newException("Expected a number, got '$content'")
        unit.format(number)
            .prefix(prefix ?: MetricPrefix.NONE)
            .asComponent()
    }
}

@Suppress("unused")
private fun nbsp(args: ArgumentQueue, ctx: Context): Tag {
    return Replacing { it.replaceText(nbspReplacement) }
}

private val nbspReplacement = TextReplacementConfig.builder()
    .matchLiteral(" ")
    .replacement(Typography.nbsp.toString())
    .build()

private fun item(args: ArgumentQueue, ctx: Context): Tag {
    val nsKey = parseNamespacedKey(args, ctx)
    val name = if (nsKey.namespace == NamespacedKey.MINECRAFT) {
        val material = Material.matchMaterial(nsKey.key)
            ?: throw ctx.newException("Unknown material: $nsKey")
        Component.translatable(material.translationKey())
    } else {
        RebarRegistry.ITEMS[nsKey]?.getOriginalTemplate()?.effectiveName()?.removeStyle()
            ?: throw ctx.newException("Unknown item: $nsKey")
    }
    return Tag.selfClosingInserting(name)
}

private fun fluid(args: ArgumentQueue, ctx: Context): Tag {
    val nsKey = parseNamespacedKey(args, ctx)
    val name = if (nsKey.namespace == NamespacedKey.MINECRAFT) {
        val fluid = RegistryAccess.registryAccess().getRegistry(RegistryKey.FLUID).get(nsKey)
            ?: throw ctx.newException("Unknown fluid: $nsKey")
        Component.translatable("block.minecraft.${fluid.key.key}")
    } else {
        RebarRegistry.FLUIDS[nsKey]?.name ?: throw ctx.newException("Unknown fluid: $nsKey")
    }
    return Tag.selfClosingInserting(name)
}

private fun entity(args: ArgumentQueue, ctx: Context): Tag {
    val nsKey = parseNamespacedKey(args, ctx)
    val entityType = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENTITY_TYPE).get(nsKey)
        ?: throw ctx.newException("Unknown entity type: $nsKey")

    return Tag.selfClosingInserting(Component.translatable(entityType.translationKey()))
}

private fun effect(args: ArgumentQueue, ctx: Context): Tag {
    val nsKey = parseNamespacedKey(args, ctx)
    val effect = RegistryAccess.registryAccess().getRegistry(RegistryKey.MOB_EFFECT).get(nsKey)
        ?: throw ctx.newException("Unknown potion effect type: $nsKey")

    return Tag.selfClosingInserting(Component.translatable(effect.translationKey()))
}

private fun enchantment(args: ArgumentQueue, ctx: Context): Tag {
    val nsKey = parseNamespacedKey(args, ctx)
    val enchantment = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(nsKey)
        ?: throw ctx.newException("Unknown enchantment: $nsKey")

    return Tag.selfClosingInserting(enchantment.description())
}

private fun biome(args: ArgumentQueue, ctx: Context): Tag {
    val nsKey = parseNamespacedKey(args, ctx)
    val biome = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(nsKey)
        ?: throw ctx.newException("Unknown biome: $nsKey")

    return Tag.selfClosingInserting(Component.translatable(biome.translationKey()))
}

private fun parseColor(color: String): TextColor {
    val theOnlyTrueWayToSpellGray = color.replace("grey", "gray")
    return TextColor.fromHexString(theOnlyTrueWayToSpellGray)
        ?: NamedTextColor.NAMES.value(theOnlyTrueWayToSpellGray)
        ?: throw IllegalArgumentException("No such color: $color")
}

private fun parseNamespacedKey(args: ArgumentQueue, ctx: Context): NamespacedKey {
    val argsList = args.iterator().asSequence().toList()
    val arg = when (argsList.size) {
        2 -> "${argsList[0].value()}:${argsList[1].value()}"
        1 -> argsList[0].value()
        else -> throw ctx.newException("Expected 1 or 2 arguments, got ${argsList.size}")
    }
    return NamespacedKey.fromString(arg) ?: throw ctx.newException("Invalid NamespacedKey: $arg")
}

@Suppress("FunctionName")
private inline fun Replacing(crossinline block: (Component) -> ComponentLike): Tag {
    return Modifying { current, depth ->
        if (depth == 0) block(current).asComponent()
        else Component.empty()
    }
}

private operator fun ArgumentQueue.iterator(): Iterator<Tag.Argument> {
    return object : Iterator<Tag.Argument> {
        override fun hasNext() = peek() != null
        override fun next() = popOr("No more arguments available")
    }
}
