package io.github.pylonmc.rebar.recipe

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.recipe.vanilla.*
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.delayTicks
import kotlinx.coroutines.launch
import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.inventory.*
import java.util.*

/**
 * Serves as a registry and container for recipes of a specific type.
 *
 * Iteration order will be defined by [comparator]. You should never assume that the list
 * of recipes is static, as recipes may be added or removed at any time.
 */
open class RecipeType<T : RebarRecipe>(private val key: NamespacedKey) : Keyed, Iterable<T> {

    private val internalRecipes = mutableListOf<T>()
    private val recipesByKey = mutableMapOf<NamespacedKey, T>()

    /**
     * Override this to sort recipes differently, for example if you need to disambiguate recipes with similar inputs.
     * By default, sorts recipes by their keys.
     * The comparator must never change after the first call to [addRecipe].
     */
    protected open val comparator: Comparator<in T> = compareBy { it.key.toString() }

    val recipes: List<T>
        get() = Collections.unmodifiableList(internalRecipes)

    fun hasRecipe(key: NamespacedKey) = key in recipesByKey

    fun getRecipe(key: NamespacedKey): T? = recipesByKey[key]

    fun getRecipeOrThrow(key: NamespacedKey): T {
        return recipesByKey[key] ?: throw NoSuchElementException("No recipe found for key $key in ${this.key}")
    }

    fun addRecipe(recipe: T) {
        if (recipe.key in recipesByKey) return
        var index = internalRecipes.binarySearch(recipe, comparator)
        if (index < 0) {
            index = -index - 1
        }
        internalRecipes.add(index, recipe)
        recipesByKey[recipe.key] = recipe
        onRecipeAdd(recipe)
    }

    protected open fun onRecipeAdd(recipe: T) {}

    fun removeRecipe(recipe: NamespacedKey) {
        internalRecipes.removeAll { it.key == recipe }
        recipesByKey.remove(recipe)?.let(::onRecipeRemove)
    }

    protected open fun onRecipeRemove(recipe: T) {}

    fun register() {
        RebarRegistry.RECIPE_TYPES.register(this)
    }

    fun stream() = recipes.stream()

    override fun iterator() = recipes.iterator()

    override fun getKey(): NamespacedKey = key

    companion object {
        private val recipeRegisterQueue = mutableSetOf<Recipe>()
        private val recipeUnregisterQueue = mutableSetOf<NamespacedKey>()

        init {
            Rebar.scope.launch {
                while (true) {
                    processRecipeQueue()
                    delayTicks(1)
                }
            }
        }

        /**
         * Key: `minecraft:blasting`
         * @see BlastingRebarRecipe
         */
        @JvmField
        val VANILLA_BLASTING = BlastingRecipeType

        /**
         * Key: `minecraft:campfire_cooking`
         * @see CampfireRebarRecipe
         */
        @JvmField
        val VANILLA_CAMPFIRE = CampfireRecipeType

        /**
         * Key: `minecraft:smelting`
         * @see SmeltingRebarRecipe
         */
        @JvmField
        val VANILLA_SMELTING = SmeltingRecipeType

        /**
         * Key: `minecraft:crafting_shaped`
         * @see ShapedRebarRecipe
         */
        @JvmField
        val VANILLA_SHAPED = ShapedRecipeType

        /**
         * Key: `minecraft:crafting_shapeless`
         * @see ShapelessRebarRecipe
         */
        @JvmField
        val VANILLA_SHAPELESS = ShapelessRecipeType

        /**
         * Key: `minecraft:smithing_transform`
         * @see SmithingTransformRebarRecipe
         */
        @JvmField
        val VANILLA_SMITHING_TRANSFORM = SmithingTransformRecipeType

        /**
         * Key: `minecraft:smithing_trim`
         * @see SmithingTrimRebarRecipe
         */
        @JvmField
        val VANILLA_SMITHING_TRIM = SmithingTrimRecipeType

        /**
         * Key: `minecraft:smoking`
         * @see SmokingRebarRecipe
         */
        @JvmField
        val VANILLA_SMOKING = SmokingRecipeType

        /**
         * The dummy holder of all [DummyCraftingRebarRecipe]
         * @see DummyRecipeType
         */
        @JvmField
        val DUMMY_CRAFTING = DummyCraftingRecipeType

        /**
         * The dummy holder of all [DummyCookingRebarRecipe]
         * @see DummyRecipeType
         */
        @JvmField
        val DUMMY_COOKING = DummyCookingRecipeType

        /**
         * The dummy holder of all [DummySmithingRebarRecipe]
         * @see DummyRecipeType
         */
        @JvmField
        val DUMMY_SMITHING = DummySmithingRecipeType

        init {
            VANILLA_BLASTING.register()
            VANILLA_CAMPFIRE.register()
            VANILLA_SMELTING.register()
            VANILLA_SHAPED.register()
            VANILLA_SHAPELESS.register()
            VANILLA_SMITHING_TRANSFORM.register()
            VANILLA_SMITHING_TRIM.register()
            VANILLA_SMOKING.register()
            DUMMY_CRAFTING.register()
        }

        @JvmStatic
        fun vanillaCraftingRecipes() = VANILLA_SHAPED
            .union(VANILLA_SHAPELESS)

        @JvmStatic
        fun vanillaSmithingRecipes() = VANILLA_SMITHING_TRANSFORM.recipes
            .union(VANILLA_SMITHING_TRIM.recipes)

        @JvmStatic
        fun isDummyRecipe(recipe: Recipe?) =
            recipe is Keyed && isDummyRecipe(recipe.key)

        @JvmStatic
        fun isDummyRecipe(key: NamespacedKey) = DUMMY_CRAFTING.hasRecipe(key)
                || DUMMY_COOKING.hasRecipe(key)
                || DUMMY_SMITHING.hasRecipe(key)

        @JvmSynthetic
        internal fun addVanillaRecipes() {
            for (recipe in Bukkit.recipeIterator()) {
                // @formatter:off
                when (recipe) {
                    is BlastingRecipe -> VANILLA_BLASTING.addNonRebarRecipe(BlastingRebarRecipe.fromVanilla(recipe))
                    is CampfireRecipe -> VANILLA_CAMPFIRE.addNonRebarRecipe(CampfireRebarRecipe.fromVanilla(recipe))
                    is FurnaceRecipe -> VANILLA_SMELTING.addNonRebarRecipe(SmeltingRebarRecipe.fromVanilla(recipe))
                    is ShapedRecipe -> VANILLA_SHAPED.addNonRebarRecipe(ShapedRebarRecipe.fromVanilla(recipe))
                    is ShapelessRecipe -> VANILLA_SHAPELESS.addNonRebarRecipe(ShapelessRebarRecipe.fromVanilla(recipe))
                    is SmithingTrimRecipe -> VANILLA_SMITHING_TRIM.addNonRebarRecipe(SmithingTrimRebarRecipe.fromVanilla(recipe))
                    is SmithingTransformRecipe -> VANILLA_SMITHING_TRANSFORM.addNonRebarRecipe(SmithingTransformRebarRecipe.fromVanilla(recipe))
                    is SmokingRecipe -> VANILLA_SMOKING.addNonRebarRecipe(SmokingRebarRecipe.fromVanilla(recipe))
                }
                // @formatter:on
            }
        }

        /**
         * Used to queue a recipe to be registered, the next time the queue is processed
         * all recipes queued will be registered at once for performance. By default, the queue
         * is processed once per tick, but it can be manually triggered.
         */
        @JvmStatic
        fun queueRegisterRecipe(recipe: Recipe) {
            recipeRegisterQueue.add(recipe)
        }

        /**
         * Used to queue a recipe to be unregistered, the next time the queue is processed
         * all recipes queued will be unregistered at once for performance. By default, the queue
         * is processed once per tick, but it can be manually triggered.
         */
        @JvmStatic
        fun queueUnregisterRecipe(recipeKey: NamespacedKey) {
            recipeUnregisterQueue.add(recipeKey)
        }

        /**
         * Immediately processes all recipes in the register & unregister queue
         * @see queueRegisterRecipe
         * @see queueUnregisterRecipe
         */
        @JvmStatic
        fun processRecipeQueue() {
            if (recipeUnregisterQueue.isNotEmpty()) {
                val unregistering = recipeUnregisterQueue.toSet()
                recipeUnregisterQueue.clear()
                Bukkit.removeRecipes(unregistering)
            }

            if (recipeRegisterQueue.isNotEmpty()) {
                val registering = recipeRegisterQueue.toSet()
                recipeRegisterQueue.clear()
                Bukkit.addRecipes(registering)
            }
        }
    }
}