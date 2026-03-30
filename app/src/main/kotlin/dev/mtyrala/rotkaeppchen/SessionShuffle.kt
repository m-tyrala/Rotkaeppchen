package dev.mtyrala.rotkaeppchen

import kotlin.random.Random

/**
 * Process-level shuffle seed — created once when the app process starts,
 * lives until the process is killed. Both MainActivity and PlayerActivity
 * use the same seed so the kid sees a consistent random order.
 */
object SessionShuffle {
    private val seed: Long = System.currentTimeMillis()

    fun <T> shuffle(list: List<T>): List<T> = list.shuffled(Random(seed))
}
