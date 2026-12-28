package io.github.pylonmc.rebar.advancements.reward

import io.github.pylonmc.rebar.advancements.reward.base.GrantExperienceReward

object RebarAdvancementRewards {
    @JvmField
    val GRANT_EXPERIENCE = GrantExperienceReward

    init {
        GRANT_EXPERIENCE.register()
    }

    fun init() {

    }
}