package io.github.youndie.field.engine

/**
 * The event engine's constants, as the shared script of the three `r5` prototypes names them in
 * `cfg()` and writes them inline (research §1.3, D3). Each is named here once; where `tokens.json`
 * names the same value, the token generator (B-07) holds the two together.
 */
internal object FieldEngineConstants {
    /** `cfg().cell`: the medium's grid step, dp. Token `medium.cell`. */
    const val CELL: Double = 8.0

    /** `cfg().q`: the light buffer's step, dp. */
    const val LIGHT_STEP: Double = 4.0

    /** `cfg().press`: how far a pressed contour moves inward, dp. Token `field.press`. */
    const val PRESS: Double = 2.0

    /** `cfg().amp`: how far the medium moves a contour vertex at full swing, dp. Token `medium.contour`. */
    const val AMP: Double = 2.0

    /** `cfg().edgeW`: the edge band inside the contour, dp. Token `edge.width`. */
    const val EDGE_WIDTH: Double = 1.5

    /** `cfg().bright`: the medium's brightness shift of a fill. Token `medium.brightness`. */
    const val BRIGHT: Double = 0.07

    /** `cfg().lightR`: how far a source's light reaches past its contour, dp. Token `light.radius`. */
    const val LIGHT_RADIUS: Double = 48.0

    /** `cfg().groundA`: the light's share on the ground. Token `light.ground`. */
    const val LIGHT_GROUND: Double = 0.34

    /** `cfg().fillA`: the light's share on neighbours' fills. Token `light.fill`. */
    const val LIGHT_FILL: Double = 0.16

    /** `cfg().edgeA`: the light's share on neighbours' edges and lines. Token `light.edge`. */
    const val LIGHT_EDGE: Double = 0.7

    /** `cfg().cloudLo`: the floor of the cloud mask. Token `light.mask.floor`. */
    const val CLOUD_FLOOR: Double = 0.3

    /** `cfg().morph`, ms. Token `field.morph`. */
    const val MORPH_MS: Double = 280.0

    /** `cfg().split`, ms. Token `field.split`. */
    const val SPLIT_MS: Double = 240.0

    /** `cfg().merge`, ms. Token `field.merge`. */
    const val MERGE_MS: Double = 200.0

    /** `cfg().gap`: a separated container's gap, dp. Token `card.gap`. */
    const val GAP: Double = 12.0

    /** `cfg().wave.speed`, dp/s. Token `medium.speed`. */
    const val WAVE_SPEED: Double = 720.0

    /** `cfg().wave.lam`, dp. Token `medium.wavelength`. */
    const val WAVE_LENGTH: Double = 32.0

    /** `cfg().wave.damp`, s: the local term's decay. Token `medium.damping` (360 ms). */
    const val WAVE_DAMP: Double = 0.36

    /** `cfg().wave.period`, s: the local term's ringing period. Not a token. */
    const val WAVE_PERIOD: Double = 0.26

    /** `cfg().wave.reach`, dp. Token `medium.reach`. */
    const val WAVE_REACH: Double = 170.0

    /** `cfg().wave.r0`, dp: the ring's starting radius. Not a token. */
    const val WAVE_R0: Double = 12.0

    /** The engine's 2π, written as 6.2832 in `fillGrid`; not `kotlin.math.PI * 2`. */
    const val TWO_PI: Double = 6.2832

    /** The ring's Gaussian envelope, `exp(-u² · 1.6)`. */
    const val RING_ENVELOPE: Double = 1.6

    /** The falloff with distance, `(1 - r / reach)^1.2`. */
    const val FALLOFF_POWER: Double = 1.2

    /** The local term's share, `v -= 0.7 · …`. */
    const val LOCAL_SHARE: Double = 0.7

    /** The local term's radius in wavelengths, `r / (lam · 0.9)`. */
    const val LOCAL_RADIUS: Double = 0.9

    /** An impulse's attack, s: `age < 0.05 ? age / 0.05 : 1`. */
    const val ATTACK: Double = 0.05

    /** At most this many impulses live; the oldest is dropped. */
    const val MAX_IMPULSES: Int = 16

    /** A ring's life past its reach, s: `(reach - r0 + lam) / speed + 0.1`. */
    const val LIFE_PAD: Double = 0.1

    /** A local impulse lives at least `damp · 4.5`. */
    const val LOCAL_LIFE: Double = 4.5

    /** The cloud mask's coarse scale, dp, and its weight. */
    const val CLOUD_SCALE_A: Double = 56.0
    const val CLOUD_WEIGHT_A: Double = 0.62

    /** The cloud mask's fine scale, dp, and its weight. */
    const val CLOUD_SCALE_B: Double = 26.0
    const val CLOUD_WEIGHT_B: Double = 0.38

    /** The cloud's threshold and gain: `(cl - 0.3 - breath) · 2.1`. */
    const val CLOUD_THRESHOLD: Double = 0.3
    const val CLOUD_GAIN: Double = 2.1

    /** The breath: `0.1 · sin(ct · 0.785)`, a period of 8.0 s. Token `light.breath`. */
    const val BREATH_DEPTH: Double = 0.1
    const val BREATH_RATE: Double = 0.785

    /** A passing wave raises the light by `1 + 1.2 · |med|`. */
    const val WAVE_LIGHT_GAIN: Double = 1.2

    /** A light level under this is dark. */
    const val LIGHT_EPSILON: Double = 0.004

    /** `layer`'s `if (al < 0.004) continue`: a primitive fainter than this is not drawn at all, nor lit. */
    const val ALPHA_SHOWN: Double = 0.004
}
