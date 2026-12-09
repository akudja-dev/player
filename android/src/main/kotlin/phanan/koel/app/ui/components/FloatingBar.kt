package phanan.koel.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import phanan.koel.app.ui.theme.KoelBars
import phanan.koel.app.ui.theme.KoelColors

/**
 * The rounded, hairline-edged surface both bottom bars float in, inset from the screen edges the way
 * iOS insets its tab bar and its mini player. [fill] and [shape] come from [KoelBars], so the dock and
 * the mini player stay one family.
 */
@Composable
fun FloatingBar(fill: Color, shape: Shape, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = fill,
        contentColor = KoelColors.text,
        border = KoelBars.border,
        content = content,
    )
}
