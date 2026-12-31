package phanan.koel.app.ui.components

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import phanan.koel.app.R
import phanan.koel.app.Texts

/** An episode's date the way iOS lists it: relative while recent, the date itself after half a year. */
object EpisodeDates {
    private const val RELATIVE_LIMIT_DAYS = 180L

    fun label(texts: Texts, createdAt: String, now: Instant, zone: ZoneId = ZoneId.systemDefault(), locale: Locale = Locale.getDefault()): String? {
        val date = parse(createdAt) ?: return null
        val days = Duration.between(date, now).toDays()
        if (days > RELATIVE_LIMIT_DAYS) {
            return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date.atZone(zone))
        }
        return when {
            days < 1 -> texts[R.string.today]
            days < 2 -> texts[R.string.yesterday]
            days < 7 -> texts.count(R.plurals.days_ago, days.toInt())
            days < 14 -> texts[R.string.last_week]
            days < 30 -> texts.count(R.plurals.weeks_ago, (days / 7).toInt())
            days < 60 -> texts[R.string.last_month]
            else -> texts.count(R.plurals.months_ago, (days / 30).toInt())
        }
    }

    private fun parse(value: String): Instant? =
        runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
            ?: runCatching { Instant.parse(value) }.getOrNull()
}
