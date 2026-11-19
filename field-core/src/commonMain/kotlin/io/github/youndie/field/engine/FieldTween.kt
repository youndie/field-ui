package io.github.youndie.field.engine

/**
 * The engine's `tw(k, target, dur, keep)`: a value that eases to its target with a smoothstep
 * `p²(3 - 2p)` whenever the target changes. Under reduced motion a change is instant unless [at] is
 * asked to [keep] its duration.
 */
internal class FieldTween(
    initial: Double,
) {
    private var from = initial
    private var to = initial
    private var t0 = -1e9
    private var dur = 0.0

    var value: Double = initial
        private set

    /** Whether the last [at] was mid-way, the engine's `s.active = true`. */
    var moving: Boolean = false
        private set

    fun at(
        target: Double,
        durationMs: Double,
        nowMs: Double,
        reducedMotion: Boolean = false,
        keep: Boolean = false,
    ): Double {
        if (to != target) {
            from = value
            to = target
            t0 = nowMs
            dur = if (reducedMotion && !keep) 0.0 else durationMs
        }
        var p = if (dur > 0) (nowMs - t0) / dur else 1.0
        if (p >= 1) {
            value = to
            moving = false
        } else {
            if (p < 0) p = 0.0
            value = from + (to - from) * p * p * (3 - 2 * p)
            moving = true
        }
        return value
    }
}
