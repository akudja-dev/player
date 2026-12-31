package phanan.koel.app

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/** The app's wording for code outside composition. Composables read theirs with stringResource. */
interface Texts {
    operator fun get(@StringRes id: Int, vararg arguments: Any): String

    fun count(@PluralsRes id: Int, count: Int): String
}

class ResourceTexts(private val context: Context) : Texts {
    override fun get(@StringRes id: Int, vararg arguments: Any): String =
        if (arguments.isEmpty()) context.getString(id) else context.getString(id, *arguments)

    override fun count(@PluralsRes id: Int, count: Int): String = context.resources.getQuantityString(id, count, count)
}
