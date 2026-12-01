package io.github.pylonmc.rebar.config.adapter

import io.github.pylonmc.rebar.block.BlockChoice

object BlockChoiceConfigAdapter : ConfigAdapter<BlockChoice> {

    override val type = BlockChoice::class.java

    override fun convert(value: Any): BlockChoice = when (value) {
        is String -> when {
            value.startsWith('#') -> BlockChoice.ofBlockTypeWrapperTag(ConfigAdapter.BLOCK_TAG.convert(value))
            '[' in value -> BlockChoice.ofBlockDatas(listOf(ConfigAdapter.BLOCK_DATA.convert(value)))
            else -> BlockChoice.ofKeys(ConfigAdapter.NAMESPACED_KEY.convert(value))
        }

        is List<*> -> ConfigAdapter.LIST.from(this).convert(value).fold(BlockChoice.empty(), BlockChoice::plus)

        else -> throw IllegalArgumentException("Cannot convert $value to MultiblockComponent")
    }
}