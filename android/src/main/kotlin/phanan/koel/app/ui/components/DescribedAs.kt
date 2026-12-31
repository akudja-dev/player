package phanan.koel.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Says what this is to screen readers. */
fun Modifier.describedAs(label: String) = semantics { contentDescription = label }
