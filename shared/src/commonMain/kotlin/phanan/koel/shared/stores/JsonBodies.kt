package phanan.koel.shared.stores

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.models.Playable

/**
 * The body every endpoint that works on a set of songs expects: `{"songs": ["id", …]}`.
 * Taking songs out of a playlist and deleting them from the library share it.
 */
internal fun songsBody(playables: List<Playable>) = buildJsonObject {
    put("songs", JsonArray(playables.map { JsonPrimitive(it.id) }))
}
