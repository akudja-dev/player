package phanan.koel.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color

/**
 * The app's motion language in one place: every spring and timing the player and its controls move
 * on. Springs are physically based and interruptible, so a gesture can reverse an animation mid
 * flight without a jump, which is what makes the iOS app feel continuous; the timed fades are for
 * the few transitions that read better on a fixed clock. Components read from here instead of
 * hardcoding numbers, so this is the single knob to turn when tuning how the app feels.
 */
object KoelMotion {
    // Springs, all animating a Float (a scale, an offset, an icon pop).

    /** The cover easing between its full playing size and its smaller paused size. */
    val artworkScale: SpringSpec<Float> = spring(dampingRatio = 0.6f, stiffness = 300f)

    /** A released swipe settling closed or onto its revealed actions. */
    val swipeSettle: SpringSpec<Float> = spring(dampingRatio = 0.85f)

    /** The heart popping as it fills or empties. */
    val favoritePop: SpringSpec<Float> = spring(dampingRatio = 0.5f)

    /** Play and pause springing into each other. */
    val playPause: SpringSpec<Float> = spring(dampingRatio = 0.6f)

    // Timed transitions.

    /** The cover tint easing into the next song's dominant color. */
    val coverColorFade: TweenSpec<Color> = tween(800, easing = FastOutSlowInEasing)

    /** A song's waveform bars rising left to right as the track loads. */
    val waveformGrowth: TweenSpec<Float> = tween(900, easing = FastOutSlowInEasing)

    /** Milliseconds the blurred cover behind Now Playing takes to fade into the next one. */
    const val BACKDROP_FADE_MILLIS = 600

    /** Milliseconds a toast takes to fade and settle in, or back out. */
    const val TOAST_MILLIS = 300

    /** Milliseconds the scrubber takes to thicken while it is dragged. */
    const val SCRUBBER_BAR_MILLIS = 250

    /** Milliseconds an equalizer band takes to ease to a new gain when it is not being dragged. */
    const val EQUALIZER_MILLIS = 300
}
