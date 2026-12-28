package io.github.pylonmc.rebar.recipe.vanilla

import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.item.ItemTypeWrapper
import io.github.pylonmc.rebar.item.RebarItem
import io.github.pylonmc.rebar.recipe.ConfigurableRecipeType
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice
import io.github.pylonmc.rebar.recipe.RebarRecipe
import io.github.pylonmc.rebar.recipe.RecipeType
import io.github.pylonmc.rebar.recipe.logic.RecipeMatchingService
import io.github.pylonmc.rebar.recipe.logic.RebarRecipeListener
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.inventory.BlastingRecipe
import org.bukkit.inventory.CampfireRecipe
import org.bukkit.inventory.CookingRecipe
import org.bukkit.inventory.FurnaceRecipe
import org.bukkit.inventory.Recipe
import org.bukkit.inventory.RecipeChoice
import org.bukkit.inventory.SmokingRecipe

/**
 * A [RebarRecipe] with a bukkit [Recipe] that needs to be (un)registered
 * alongside this recipe.
 *
 * @see CraftingRebarRecipe
 * @see CookingRebarRecipe
 * @see SmithingRebarRecipe
 */
sealed interface BukkitRebarRecipe : RebarRecipe {
    val bukkitRecipe: Recipe
}

/**
 * A [ConfigurableRecipeType] that automatically handles (un)registering of its recipes' bukkit counterparts.
 */
sealed class BukkitRecipeType<T: BukkitRebarRecipe>(key: NamespacedKey) : ConfigurableRecipeType<T>(key) {
    override fun addRecipe(recipe: T) {
        super.addRecipe(recipe)
        if (Bukkit.hasRecipe(recipe.key)) {
            queueUnregisterRecipe(recipe.key)
        }
        queueRegisterRecipe(recipe.bukkitRecipe)
    }

    override fun removeRecipe(recipe: NamespacedKey) {
        super.removeRecipe(recipe)
        queueUnregisterRecipe(recipe)
    }
}

/**
 * A wrapper around a vanilla recipe type of some kind. (Crafting, Smelting, etc.)
 *
 * @param key The vanilla id for this recipe type (for ex: `crafting_shaped`)
 *
 * @see ShapedRecipeType
 * @see ShapelessRecipeType
 * @see SmeltingRecipeType
 * @see CampfireRecipeType
 * @see SmithingTransformRecipeType
 */
sealed class VanillaRecipeType<T : BukkitRebarRecipe>(
    key: String
) : BukkitRecipeType<T>(NamespacedKey.minecraft(key)) {

    @JvmSynthetic
    internal fun addNonRebarRecipe(recipe: T) {
        registeredRecipes[recipe.key] = recipe
        nonRebarRecipes.add(recipe.key)
    }

    companion object {
        @JvmSynthetic
        internal val nonRebarRecipes: MutableSet<NamespacedKey> = mutableSetOf()
    }
}

@JvmSynthetic
internal fun RecipeChoice.toItemChoice(): ItemChoice {
    return when (this) {
        is RecipeChoice.ExactChoice -> ItemChoice.Builder().apply {
            for (choice in this@toItemChoice.choices) {
                addExact(choice)
            }
        }.build()

        is RecipeChoice.MaterialChoice -> ItemChoice.Builder().apply {
            for (choice in this@toItemChoice.choices) {
                addFuzzy(ItemTypeWrapper(choice))
            }
        }.build()

        is RecipeChoice.PredicateChoice -> ItemChoice.Builder().apply {
            // TODO: Update this when the multiple example stacks is merged to use the exposed predicate instead of a lambda against test,
            //  currently this will get very messy debug wise depending on how back and forth this goes.

            // TODO: also possibly support multiple example stacks per one predicate? Soon PredicateChoice will support multiple examples
            // so unless we want to add an internal choice per example stack all with the same predicate, we should probably support multiple examples here too

            addPredicate(this@toItemChoice.itemStack, this@toItemChoice::test)
        }.build()

        else -> throw IllegalArgumentException("Unsupported RecipeChoice type: ${this::class.java.name}")
    }
}

@get:JvmSynthetic
val CookingRecipe<*>.rebarRecipeType: VanillaRecipeType<out CookingRebarRecipe>?
    get() = when (this) {
        is BlastingRecipe -> BlastingRecipeType
        is CampfireRecipe -> CampfireRecipeType
        is FurnaceRecipe -> SmeltingRecipeType
        is SmokingRecipe -> SmokingRecipeType
        else -> null
    }