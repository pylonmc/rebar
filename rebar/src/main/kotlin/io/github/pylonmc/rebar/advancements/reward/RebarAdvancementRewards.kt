package io.github.pylonmc.rebar.advancements.reward

import io.github.pylonmc.rebar.advancements.reward.base.GrantExperienceReward
import io.github.pylonmc.rebar.advancements.reward.base.GrantItemReward
import io.github.pylonmc.rebar.advancements.reward.base.GrantLootTableReward
import io.github.pylonmc.rebar.advancements.reward.base.GrantPotionEffectReward
import io.github.pylonmc.rebar.advancements.reward.base.GrantResearchReward
import io.github.pylonmc.rebar.advancements.reward.base.PlaySoundReward
import io.github.pylonmc.rebar.advancements.reward.base.SendMessageReward
import io.github.pylonmc.rebar.advancements.reward.base.SpawnConfettiReward
import io.github.pylonmc.rebar.advancements.reward.base.WeightedRewardsReward

object RebarAdvancementRewards {
    @JvmField
    val GRANT_EXPERIENCE = GrantExperienceReward
    init {
        GRANT_EXPERIENCE.register()
    }

    @JvmField
    val SPAWN_CONFETTI = SpawnConfettiReward
    init {
        SPAWN_CONFETTI.register()
    }

    @JvmField
    val GRANT_RESEARCH = GrantResearchReward
    init {
        GRANT_RESEARCH.register()
    }

    @JvmField
    val PLAY_SOUND = PlaySoundReward
    init {
        PLAY_SOUND.register()
    }

    @JvmField
    val GRANT_ITEM = GrantItemReward
    init {
        GRANT_ITEM.register()
    }

    @JvmField
    val SEND_MESSAGE = SendMessageReward
    init {
        SEND_MESSAGE.register()
    }

    @JvmField
    val GRANT_POTION_EFFECT = GrantPotionEffectReward
    init {
        GRANT_POTION_EFFECT.register()
    }

    @JvmField
    val GRANT_LOOT_TABLE = GrantLootTableReward
    init {
        GRANT_LOOT_TABLE.register()
    }

    @JvmField
    val WEIGHTED_REWARDS = WeightedRewardsReward
    init {
        WEIGHTED_REWARDS.register()
    }

    fun init() {

    }
}