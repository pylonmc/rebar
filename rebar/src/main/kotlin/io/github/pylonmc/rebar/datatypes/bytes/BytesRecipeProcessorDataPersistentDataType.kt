package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.block.interfaces.RecipeProcessorRebarBlock
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesOptionalAdapter
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.registry.RebarRegistry
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.Optional

object BytesRecipeProcessorDataPersistentDataType : BytesPersistentDataType<RecipeProcessorRebarBlock.RecipeProcessorData<*>>() {
    private val recipeTypeType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_KEYED.fromRegistry(RebarRegistry.RECIPE_TYPES))
    private val currentRecipeType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_NAMESPACED_KEY)
    private val ticksType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_INTEGER)
    private val progressItemType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_PROGRESS_ITEM)

    override fun getComplexType(): Class<RecipeProcessorRebarBlock.RecipeProcessorData<*>> = RecipeProcessorRebarBlock.RecipeProcessorData::class.java

    override fun toBuffer(
        complex: RecipeProcessorRebarBlock.RecipeProcessorData<*>,
        context: PersistentDataAdapterContext
    ): ByteBuffer {
        val typeBytes = recipeTypeType.toArray(Optional.ofNullable(complex.recipeType), context)
        val recipeBytes = currentRecipeType.toArray(Optional.ofNullable(complex.currentRecipe?.key), context)
        val ticksBytes = ticksType.toArray(Optional.ofNullable(complex.recipeTimeTicks), context)
        val ticksRemainingBytes = ticksType.toArray(Optional.ofNullable(complex.recipeTicksRemaining), context)
        val progressItemBytes = progressItemType.toArray(Optional.ofNullable(complex.progressItem), context)
        val lastRecipeBytes = currentRecipeType.toArray(Optional.ofNullable(complex.lastRecipe?.key), context)
        val buffer = ByteBuffer.allocate(
            typeBytes.size
                    + recipeBytes.size
                    + ticksBytes.size
                    + ticksRemainingBytes.size
                    + progressItemBytes.size
                    + lastRecipeBytes.size
        )
        return buffer.put(typeBytes)
            .put(recipeBytes)
            .put(ticksBytes)
            .put(ticksRemainingBytes)
            .put(progressItemBytes)
            .put(lastRecipeBytes)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): RecipeProcessorRebarBlock.RecipeProcessorData<*> {
        val recipeType = recipeTypeType.fromBuffer(buffer, context).orElse(null)
        val currentRecipe = currentRecipeType.fromBuffer(buffer, context).map { recipeType?.getRecipe(it) }.orElse(null)
        val recipeTimeTicks = ticksType.fromBuffer(buffer, context).orElse(null)
        val recipeTicksRemaining = ticksType.fromBuffer(buffer, context).orElse(null)
        val progressItem = progressItemType.fromBuffer(buffer, context).orElse(null)
        val lastRecipe = currentRecipeType.fromBuffer(buffer, context).map { recipeType?.getRecipe(it) }.orElse(null)
        return RecipeProcessorRebarBlock.RecipeProcessorData(recipeType, currentRecipe, recipeTimeTicks, recipeTicksRemaining, progressItem, lastRecipe)
    }
}
