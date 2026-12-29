package io.github.pylonmc.rebar.block.ownership

enum class RespectOwnership(
    val checksPlayer: Boolean = false, val checksChunks: Boolean = false
) {
    NONE,
    PLAYER(true),
    CHUNK(false, true),
    BOTH(true, true),;
}