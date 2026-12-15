package io.github.pylonmc.rebar.recipe.ingredient

import io.github.pylonmc.rebar.guide.button.ItemButton
import io.github.pylonmc.rebar.item.ItemTypeWrapper
import io.github.pylonmc.rebar.logistics.slot.LogisticSlot
import io.github.pylonmc.rebar.recipe.logic.RebarRecipeListener
import io.github.pylonmc.rebar.recipe.logic.RecipeMatchingService
import io.github.pylonmc.rebar.recipe.vanilla.BukkitRebarRecipe
import io.github.pylonmc.rebar.util.componentsEqual
import io.github.pylonmc.rebar.util.hasDefaultComponents
import io.github.pylonmc.rebar.util.isDefaultComponents
import io.github.pylonmc.rebar.util.matchesComponents
import io.github.pylonmc.rebar.util.overriddenComponents
import io.github.pylonmc.rebar.util.overriddenDataTypes
import io.papermc.paper.datacomponent.DataComponentType
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.RecipeChoice
import org.jetbrains.annotations.Contract
import java.util.function.Predicate

/**
 * Represents an item being used in a recipe.
 *
 * @see ItemChoice.Builder
 */
class ItemChoice internal constructor(
    @get:JvmSynthetic
    internal val internalChoices: List<InternalItemChoice>,
    val amount: Int,
) : FluidOrItemChoice, Predicate<ItemStack> {

    val exampleItems: List<ItemStack> = internalChoices.map { it.exampleItem.apply { amount = this@ItemChoice.amount } }

    internal class InternalItemChoice(
        val exampleItem: ItemStack,
        val predicate: Predicate<ItemStack>,
    ) {
        fun matches(stack: ItemStack?): Boolean = stack != null && predicate.test(stack)
        fun matches(slot: LogisticSlot) = matches(slot.getItemStack())
    }

    @Contract("null -> false")
    fun matchesIgnoringAmount(stack: ItemStack?)
            = stack != null && internalChoices.any { it.matches(stack) }

    fun matchesIgnoringAmount(slot: LogisticSlot) = slot.getItemStack()?.let { stack ->
        internalChoices.any { choice -> choice.matches(stack) }
    } ?: false

    @Contract("null -> false")
    fun matches(stack: ItemStack?)
            = stack != null && stack.amount >= amount && matchesIgnoringAmount(stack)

    fun matches(slot: LogisticSlot)
            = slot.getAmount() >= amount && matchesIgnoringAmount(slot)

    override fun test(stack: ItemStack) = matches(stack)

    override fun button() = ItemButton.of(this)

    /**
     * Returns a [RecipeChoice] which REPRESENTS this ItemChoice for use in a [BukkitRebarRecipe]
     *
     * This is not directly used to match recipes because it cannot represent all the possible
     * inputs that [ItemChoice] can.
     *
     * @see RecipeMatchingService
     * @see RebarRecipeListener
     */
    @JvmSynthetic
    internal fun toRepresentativeRecipeChoice(): RecipeChoice {
        if (internalChoices.isEmpty()) {
            return RecipeChoice.empty()
        }

        val allUnmodifiedMaterials = internalChoices.all { it.predicate is ItemTypePredicate && it.predicate.type is ItemTypeWrapper.Vanilla }
        if (allUnmodifiedMaterials) {
            return RecipeChoice.MaterialChoice(internalChoices.map { ((it.predicate as ItemTypePredicate).type as ItemTypeWrapper.Vanilla).material })
        }

        // TODO: Awaiting paper PR to support multiple example stacks.
        return RecipeChoice.predicateChoice(this, exampleItems.first())
    }

    /**
     * Builds an [ItemChoice] which requires [amount] items. Accepts nothing by default.
     */
    class Builder {

        internal val internalChoices = mutableListOf<InternalItemChoice>()
        private var amount: Int = 1

        fun amount(amount: Int) = apply { this.amount = amount }

        private fun add(internalChoice: InternalItemChoice) = apply { internalChoices.add(internalChoice) }

        private fun add(exampleItem: ItemStack, predicate: Predicate<ItemStack>) = add(
            InternalItemChoice(exampleItem, predicate)
        )

        /**
         * Matches the stack that passes [predicate], and uses [exampleType] for the example stack.
         */
        fun addPredicate(exampleType: ItemTypeWrapper, predicate: Predicate<ItemStack>) = add(
            InternalItemChoice(exampleType.createItemStack(), predicate)
        )

        /**
         * Matches the stack that passes [predicate], and uses [exampleStack] for the example stack.
         */
        fun addPredicate(exampleStack: ItemStack, predicate: Predicate<ItemStack>) = add(
            InternalItemChoice(exampleStack, predicate)
        )

        /**
         * Matches stacks of the given [type].
         *
         * Does not check that the components of any item being compared are the default ones for this [type].
         */
        fun addFuzzy(type: ItemTypeWrapper) = add(type.createItemStack(), ItemTypePredicate(type))

        /**
         * Matches stacks of the given [type].
         *
         * Only checks that the provided [components] of any item being compared match the [type]'s default
         * values.
         */
        fun addFuzzy(type: ItemTypeWrapper, components: Set<DataComponentType>) = if (components.isEmpty()) {
            addFuzzy(type)
        } else {
            add(type.createItemStack(), PartialDefaultComponentsPredicate(type, components))
        }

        /**
         * Matches stacks containing at least [amount] of the given [stack].
         *
         * Checks that the provided [components] of any item being compared match the corresponding value.
         */
        fun addFuzzy(type: ItemTypeWrapper, components: Map<DataComponentType, Any?>) = if (components.isEmpty()) {
            addFuzzy(type)
        } else {
            add(type.createItemStack(), PartialComponentsPredicate(type, components))
        }

        /**
         * Matches stacks containing at least [amount] of the given [stack]'s type
         *
         * Only checks the provided [stack]'s overridden components of any item being compared
         */
        fun addFuzzy(stack: ItemStack) = apply {
            val type = ItemTypeWrapper(stack)
            val components = stack.overriddenComponents(false)
            add(stack.asOne(), PartialComponentsPredicate(type, components))
        }

        /**
         * Matches stacks containing at least [amount] of the given [type] or 1 if [amount] is not provided.
         *
         * Checks that the components of any item being compared are the default ones for this [type].
         */
        fun addExact(type: ItemTypeWrapper) = add(type.createItemStack(), DefaultComponentsPredicate(type))

        /**
         * Matches stacks containing at least [amount] of the given [type].
         *
         * Checks that the components of any item being compared are the default ones for this [type], except for
         * the provided [componentsToIgnore].
         */
        fun addExact(type: ItemTypeWrapper, componentsToIgnore: Set<DataComponentType>) = if (componentsToIgnore.isEmpty()) {
            addExact(type)
        } else {
            add(type.createItemStack(), NonDefaultComponentsPredicate(type, componentsToIgnore))
        }

        /**
         * Matches stacks containing at least [amount] of the given [stack].
         *
         * Checks that all components of any item being compared match the components of [stack], except for
         * the provided [componentsToIgnore].
         */
        @JvmOverloads
        fun addExact(stack: ItemStack, componentsToIgnore: Set<DataComponentType> = emptySet()) = apply {
            val type = ItemTypeWrapper(stack)
            if (stack.isDefaultComponents) {
                addExact(type, componentsToIgnore)
                return@apply
            }

            val components = stack.overriddenComponents(true).filterKeys { it !in componentsToIgnore }
            add(stack.asOne(), ExactComponentsPredicate(type, components))
        }

        fun build() = ItemChoice(internalChoices, amount)
    }

    private class ItemTypePredicate(val type: ItemTypeWrapper) : Predicate<ItemStack> {
        override fun test(stack: ItemStack): Boolean {
            return type.matches(stack)
        }
    }

    private class DefaultComponentsPredicate(val type: ItemTypeWrapper) : Predicate<ItemStack> {
        override fun test(stack: ItemStack): Boolean {
            return type.matches(stack) && stack.isDefaultComponents
        }
    }

    private class PartialDefaultComponentsPredicate(val type: ItemTypeWrapper, val components: Set<DataComponentType>) : Predicate<ItemStack> {
        override fun test(stack: ItemStack): Boolean {
            return type.matches(stack) && stack.hasDefaultComponents(components)
        }
    }

    private class NonDefaultComponentsPredicate(val type: ItemTypeWrapper, val componentsToIgnore: Set<DataComponentType>) : Predicate<ItemStack> {
        override fun test(stack: ItemStack): Boolean {
            return type.matches(stack) && stack.overriddenDataTypes().subtract(componentsToIgnore).isEmpty()
        }
    }

    private class PartialComponentsPredicate(val type: ItemTypeWrapper, val components: Map<DataComponentType, Any?>) : Predicate<ItemStack> {
        override fun test(stack: ItemStack): Boolean {
            return type.matches(stack) && stack.matchesComponents(components)
        }
    }

    private class ExactComponentsPredicate(val type: ItemTypeWrapper, val components: Map<DataComponentType, Any?>) : Predicate<ItemStack> {
        override fun test(stack: ItemStack): Boolean {
            return type.matches(stack) && stack.componentsEqual(components)
        }
    }

    companion object {
        @JvmStatic
        fun matches(stack: ItemStack?, choice: ItemChoice?): Boolean {
            if (choice == null) {
                return stack == null || stack.isEmpty
            } else if (stack == null) {
                return false
            }
            return choice.matches(stack)
        }

        @JvmStatic
        fun builder(): Builder = Builder()

        /**
         * Matches the stack that passes [predicate], and uses [exampleType] for the example stack.
         */
        @JvmStatic
        fun predicate(exampleType: ItemTypeWrapper, predicate: Predicate<ItemStack>) = builder().addPredicate(exampleType, predicate).build()

        /**
         * Matches the stack that passes [predicate], and uses [exampleStack] for the example stack.
         */
        @JvmStatic
        fun predicate(exampleStack: ItemStack, predicate: Predicate<ItemStack>) = builder().addPredicate(exampleStack, predicate).build()

        /**
         * Matches stacks of the given [type].
         *
         * Does not check that the components of any item being compared are the default ones for this [type].
         */
        @JvmStatic
        fun fuzzy(type: ItemTypeWrapper) = builder().addFuzzy(type).build()

        /**
         * Matches stacks of the given [type].
         *
         * Only checks that the provided [components] of any item being compared match the [type]'s default
         * values.
         */
        @JvmStatic
        fun fuzzy(type: ItemTypeWrapper, components: Set<DataComponentType>) = builder().addFuzzy(type, components).build()

        /**
         * Matches stacks containing at least [amount] of the given [type].
         *
         * Checks that the provided [components] of any item being compared match the corresponding value.
         */
        @JvmStatic
        fun fuzzy(type: ItemTypeWrapper, components: Map<DataComponentType, Any?>) = builder().addFuzzy(type, components).build()

        /**
         * Matches stacks containing at least [amount] of the given [stack]'s type
         *
         * Only checks the provided [stack]'s overridden components of any item being compared
         */
        @JvmStatic
        fun fuzzy(stack: ItemStack) = builder().addFuzzy(stack).build()

        /**
         * Matches stacks containing at least [amount] of the given [type] or 1 if [amount] is not provided.
         *
         * Checks that the components of any item being compared are the default ones for this [type].
         */
        @JvmStatic
        fun exact(type: ItemTypeWrapper) = builder().addExact(type).build()

        /**
         * Matches stacks containing at least [amount] of the given [type].
         *
         * Checks that the components of any item being compared are the default ones for this [type], except for
         * the provided [componentsToIgnore].
         */
        @JvmStatic
        fun exact(type: ItemTypeWrapper, componentsToIgnore: Set<DataComponentType>) = builder().addExact(type, componentsToIgnore).build()

        /**
         * Matches stacks containing at least [amount] of the given [stack].
         *
         * Checks that all components of any item being compared match the components of [stack], except for
         * the provided [componentsToIgnore].
         */
        @JvmStatic
        @JvmOverloads
        fun exact(stack: ItemStack, componentsToIgnore: Set<DataComponentType> = emptySet()) = builder().addExact(stack, componentsToIgnore).build()
    }
}