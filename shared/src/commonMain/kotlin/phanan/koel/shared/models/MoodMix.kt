package phanan.koel.shared.models

/**
 * The mixes a SaaS server builds from its analyzed songs, in the order the web app shows them.
 * [rgb] is the tile color the web app gives the mix.
 */
enum class MoodMix(val slug: String, val rgb: Int) {
    CHILL("chill", 0x1D4A58),
    FEEL_GOOD("feel-good", 0x5A5216),
    ENERGY("energy", 0x6A3310),
    ROMANCE("romance", 0x5A2240),
    SAD("sad", 0x29335E),
    INTENSE("intense", 0x432A5C),
}
