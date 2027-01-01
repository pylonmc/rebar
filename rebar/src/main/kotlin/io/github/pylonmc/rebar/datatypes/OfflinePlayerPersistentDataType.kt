package io.github.pylonmc.rebar.datatypes

import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import java.util.UUID

object OfflinePlayerPersistentDataType : DelegatingPersistentDataType<LongArray, UUID, OfflinePlayer>(UUIDPersistentDataType) {
    override fun toDelegatedType(complex: OfflinePlayer): UUID = complex.uniqueId
    override fun fromDelegatedType(primitive: UUID): OfflinePlayer = Bukkit.getOfflinePlayer(primitive)
    override fun getComplexType(): Class<OfflinePlayer> = OfflinePlayer::class.java
}