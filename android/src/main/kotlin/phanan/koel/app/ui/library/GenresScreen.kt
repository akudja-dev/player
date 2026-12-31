package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.LibraryRow
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.main.Route

@Composable
fun GenresScreen() {
    val app = LocalAppModel.current
    val genres by app.core.genres.items.collectAsStateWithLifecycle()
    val loading = rememberLoading { app.core.genres.fetch() }

    RefreshableListScaffold(
        title = stringResource(R.string.genres),
        loading = loading,
        isEmpty = genres.isEmpty(),
        placeholder = { ListPlaceholder(loading, stringResource(R.string.no_genres), emptyIcon = Icons.Outlined.Piano) },
    ) { topPadding ->
        LazyColumn(contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
            items(genres, key = { it.id }) { genre ->
                val name = genre.displayName
                LibraryRow(title = name, subtitle = app.texts.count(R.plurals.songs, genre.songCount)) {
                    app.navigator.push(Route.Genre(genre.id, name))
                }
            }
        }
    }
}
