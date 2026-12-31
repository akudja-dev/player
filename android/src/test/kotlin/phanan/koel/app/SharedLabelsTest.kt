package phanan.koel.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import phanan.koel.app.ui.components.failureMessage
import phanan.koel.app.ui.components.label
import phanan.koel.app.ui.components.podcastAddFailure
import phanan.koel.shared.api.HttpResponseException
import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.models.Song
import phanan.koel.shared.models.SortOptions
import phanan.koel.shared.player.PlaybackState

class SharedLabelsTest {
    @Test
    fun everySortOptionHasALabel() {
        val everyOption = with(SortOptions) {
            songs + albums + artists + genreSongs + albumSongs + artistSongs + podcastEpisodes + podcasts + playlistSongs(supportsCustomOrder = true)
        }

        assertTrue(everyOption.all { EnglishTexts[it.label].isNotBlank() })
        assertEquals(listOf("Last played", "Subscribed", "Title", "Author"), SortOptions.podcasts.map { EnglishTexts[it.label] })
    }

    @Test
    fun theFailureNamesWhatCouldntPlay() {
        fun message(state: PlaybackState) = EnglishTexts[state.failureMessage]

        assertEquals("Couldn't play this song", message(PlaybackState(current = Song(id = "s1", title = "Song"))))
        assertEquals("Couldn't play this episode", message(PlaybackState(current = Episode(id = "e1", title = "Episode"))))
        assertEquals("Couldn't play this station", message(PlaybackState(radioStation = RadioStation(id = "r1", name = "Station", url = "https://radio.test"))))
    }

    @Test
    fun saysWhenThePodcastIsAlreadySubscribed() {
        assertEquals("You are already subscribed to this podcast.", EnglishTexts[podcastAddFailure(HttpResponseException(409, ""))])
        assertEquals("Something wrong happened. Please try again.", EnglishTexts[podcastAddFailure(HttpResponseException(500, ""))])
        assertEquals("Something wrong happened. Please try again.", EnglishTexts[podcastAddFailure(IllegalStateException("offline"))])
    }
}
