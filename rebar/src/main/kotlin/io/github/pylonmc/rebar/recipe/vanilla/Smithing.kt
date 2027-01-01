package io.github.pylonmc.rebar.recipe.vanilla

import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.guide.button.ItemButton
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItem
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice
import io.github.pylonmc.rebar.util.gui.GuiItems
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.SmithingTransformRecipe
import org.bukkit.inventory.SmithingTrimRecipe
import org.bukkit.inventory.meta.trim.TrimPattern
import xyz.xenondevs.invui.gui.Gui

/**
 * A generic rebar smithing recipe.
 *
 * @see SmithingTransformRebarRecipe
 * @see SmithingTrimRebarRecipe
 */
sealed class SmithingRebarRecipe(
    val result: FluidOrItem.Item,
    val copyDataComponents: Boolean,
    @JvmField val key: NamespacedKey,
) : BukkitRebarRecipe() {
    abstract val template: ItemChoice?
    abstract val base: ItemChoice?
    abstract val addition: ItemChoice?

    override val inputs = listOfNotNull(template, base, addition)
    override val results = listOf(result)

    fun matches(templateInput: ItemStack?, baseInput: ItemStack?, addition: ItemStack?): Boolean {
        return ItemChoice.matches(templateInput, template)
            && ItemChoice.matches(baseInput, base)
            && ItemChoice.matches(addition, this.addition)
    }

    override fun display() = Gui.builder()
        .setStructure(
            "# # # # # # # # #",
            "# # # # # # # # #",
            "# b # 0 1 2 # r #",
            "# # # # # # # # #",
            "# # # # # # # # #",
        )
        .addIngredient('#', GuiItems.backgroundBlack())
        .addIngredient('b', ItemButton.of(ItemStack.of(Material.SMITHING_TABLE)))
        .addIngredient('0', ItemButton.of(template))
        .addIngredient('1', ItemButton.of(base))
        .addIngredient('2', ItemButton.of(addition))
        .addIngredient('r', ItemButton.of(result))
        .build()

    override fun getKey(): NamespacedKey = key
}

/**
 * Rebar's equivalent of [SmithingTransformRecipe]
 */
class SmithingTransformRebarRecipe @JvmOverloads constructor(
    override val template: ItemChoice,
    override val base: ItemChoice,
    override val addition: ItemChoice,
    result: FluidOrItem.Item,
    copyDataComponents: Boolean,
    key: NamespacedKey,
    override val bukkitRecipe: SmithingTransformRecipe = SmithingTransformRecipe(key, result.item, template.toRepresentativeRecipeChoice(), base.toRepresentativeRecipeChoice(), addition.toRepresentativeRecipeChoice(), copyDataComponents)
) : SmithingRebarRecipe(result, copyDataComponents, key) {
    companion object {
        @JvmStatic
        fun fromVanilla(recipe: SmithingTransformRecipe): SmithingTransformRebarRecipe {
            return SmithingTransformRebarRecipe(
                recipe.template.toItemChoice(),
                recipe.base.toItemChoice(),
                recipe.addition.toItemChoice(),
                FluidOrItem.of(recipe.result),
                recipe.willCopyDataComponents(),
                recipe.key,
                recipe
            )
        }
    }
}

/**
 * Rebar's equivalent of [SmithingTrimRecipe]
 */
class SmithingTrimRebarRecipe @JvmOverloads constructor(
    override val template: ItemChoice,
    override val base: ItemChoice,
    override val addition: ItemChoice,
    val trimPattern: TrimPattern,
    key: NamespacedKey,
    override val bukkitRecipe: SmithingTrimRecipe = SmithingTrimRecipe(key, template.toRepresentativeRecipeChoice(), base.toRepresentativeRecipeChoice(), addition.toRepresentativeRecipeChoice(), trimPattern)
) : SmithingRebarRecipe(FluidOrItem.Item.EMPTY, true, key) {
    companion object {
        @JvmStatic
        fun fromVanilla(recipe: SmithingTrimRecipe): SmithingTrimRebarRecipe {
            return SmithingTrimRebarRecipe(
                recipe.template.toItemChoice(),
                recipe.base.toItemChoice(),
                recipe.addition.toItemChoice(),
                recipe.trimPattern,
                recipe.key,
                recipe
            )
        }
    }
}

/**
 * Key: `minecraft:smithing_transform`
 * @see SmithingTransformRebarRecipe
 */
object SmithingTransformRecipeType : VanillaRecipeType<SmithingTransformRebarRecipe>("smithing_transform") {
    override fun loadRecipe(key: NamespacedKey, section: ConfigSection): SmithingTransformRebarRecipe {
        val template = section.getOrThrow("template", ConfigAdapter.ITEM_CHOICE)
        val base = section.getOrThrow("base", ConfigAdapter.ITEM_CHOICE)
        val addition = section.getOrThrow("addition", ConfigAdapter.ITEM_CHOICE)
        val result = FluidOrItem.of(section.getOrThrow("result", ConfigAdapter.ITEM_STACK))
        val copyData = section.get("copydata", ConfigAdapter.BOOLEAN, true)
        return SmithingTransformRebarRecipe(template, base, addition, result, copyData, key)
    }
}

/**
 * Key: `minecraft:smithing_trim`
 * @see SmithingTrimRebarRecipe
 */
object SmithingTrimRecipeType : VanillaRecipeType<SmithingTrimRebarRecipe>("smithing_trim") {
    private val TRIM_PATTERN_ADAPTER = ConfigAdapter.KEYED.fromRegistry(
        RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN)
    )

    override fun loadRecipe(key: NamespacedKey, section: ConfigSection): SmithingTrimRebarRecipe {
        val template = section.getOrThrow("template", ConfigAdapter.ITEM_CHOICE)
        val base = section.getOrThrow("base", ConfigAdapter.ITEM_CHOICE)
        val addition = section.getOrThrow("addition", ConfigAdapter.ITEM_CHOICE)
        val pattern = section.getOrThrow("pattern", TRIM_PATTERN_ADAPTER)
        return SmithingTrimRebarRecipe(template, base, addition, pattern, key)
    }
}
