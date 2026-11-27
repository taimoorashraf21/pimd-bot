package com.tam.pimdbot

/**
 * Party hit patterns from the PIMD community guides.
 *
 * A pattern is a list of hit counts, one per round. Between rounds the bot
 * waits for energy to regenerate (default 5 minutes). When the pattern is
 * over it starts again from the first round and keeps hitting until the
 * party round limit is reached.
 *
 * Rave / Eat / Swipe:  2 hits, regen, 1 hit, regen, 2 hits, regen, 1 hit …
 * Snark / Peace-Sign / Fight: 2-2-2-2-1
 * Sigh / Giggle / Brofist: 5 hits, regen, 4 hits, regen …
 * Lecture / Facepalm / Chug: 3 hits, regen, 3 hits, regen …
 */
enum class HitPattern(val displayName: String, val rounds: List<Int>) {
    RAVE("Rave / Eat / Swipe — 2-1", listOf(2, 1)),
    SNARK("Snark / Peace-Sign / Fight — 2-2-2-2-1", listOf(2, 2, 2, 2, 1)),
    SIGH("Sigh / Giggle / Brofist — 5-4", listOf(5, 4)),
    LECTURE("Lecture / Facepalm / Chug — 3-3", listOf(3, 3))
}
