package net.gini.android.bank.sdk.exampleapp.ui.resources

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * The Skonto texts of the Return Assistant screen, built the way the SDK builds them, so a test
 * compares against the SDK's own `R.string` in the device locale instead of a German or English
 * literal.
 *
 * The formatting copies `SkontoDiscountPercentageFormatter` and `SkontoRemainingDaysFormatter`,
 * which are `internal` to `bank-sdk:sdk`. Edit them together.
 */
object SkontoTexts {

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    fun sdkString(resId: Int, vararg args: Any): String = context.getString(resId, *args)

    /** A percentage as the SDK writes it: "3.0" → "3%", "2.50" → "2.5%". */
    fun percent(percentage: String): String {
        val value = BigDecimal(percentage).setScale(2, RoundingMode.HALF_UP)
        return "${value.toString().trimEnd('0').trimEnd('.')}%"
    }

    /** The remaining days as the SDK writes them. */
    fun remainingDays(days: Int): String =
        if (days != 0) {
            context.resources.getQuantityString(
                net.gini.android.bank.sdk.R.plurals.days,
                days,
                days.toString()
            )
        } else {
            context.getString(net.gini.android.bank.sdk.R.string.days_zero)
        }

    /** The info text of a discount without an edge case, e.g. "Zahlung in 14 Tagen: 3% Skonto". */
    fun normalMessage(days: Int, percentage: String): String =
        sdkString(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_discount_info_banner_normal_message,
            remainingDays(days),
            percent(percentage)
        )

    /**
     * [normalMessage] with any number of days. Against the real API the remaining days come from
     * the backend and shrink every day, so only the percentage is fixed.
     */
    fun normalMessagePattern(percentage: String): Regex {
        val template = context.getString(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_discount_info_banner_normal_message
        )
        val parts = template.split("%1\$s", "%2\$s")
        require(parts.size == 3) { "Unexpected template: $template" }
        val daysFirst = template.indexOf("%1\$s") < template.indexOf("%2\$s")
        val days = ".+"
        val percent = Regex.escape(percent(percentage))
        val (first, second) = if (daysFirst) days to percent else percent to days
        return Regex(
            Regex.escape(parts[0]) + first + Regex.escape(parts[1]) + second + Regex.escape(parts[2])
        )
    }

    /** A one-argument format string with the argument removed, for "contains" checks. */
    fun templateWithoutArgument(resId: Int): String =
        context.getString(resId).replace("%1\$s", "").trim()

    // region texts in a given locale (PP-4163)
    //
    // The functions above read the device's — or the app's — current language. The ones below
    // read the language a test names, the way HelpTexts does: a configuration that holds only
    // [Locale], so the expected text does not depend on whether the per-app language reached
    // the instrumentation context, and a screen in the wrong language fails the comparison.

    private fun localizedContext(locale: Locale): Context {
        val configuration = Configuration(context.resources.configuration).apply {
            setLocales(LocaleList(locale))
        }
        return context.createConfigurationContext(configuration)
    }

    /**
     * [resId] in [locale], formatted with [args]. Without arguments the raw template comes back,
     * placeholders included — `getString(id, *emptyArray())` would try to format it and throw on
     * the first `%1$s`.
     */
    fun string(@StringRes resId: Int, locale: Locale, vararg args: Any): String {
        val localized = localizedContext(locale)
        return if (args.isEmpty()) localized.getString(resId) else localized.getString(resId, *args)
    }

    /** [remainingDays] with the plural rules and words of [locale]. */
    fun remainingDays(days: Int, locale: Locale): String {
        val localized = localizedContext(locale)
        return if (days != 0) {
            localized.resources.getQuantityString(
                net.gini.android.bank.sdk.R.plurals.days,
                days,
                days.toString()
            )
        } else {
            localized.getString(net.gini.android.bank.sdk.R.string.days_zero)
        }
    }

    /** [normalMessage] in [locale], e.g. "Zahlung in 7 Tagen: 3% Skonto". */
    fun normalMessage(days: Int, percentage: String, locale: Locale): String =
        string(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_discount_info_banner_normal_message,
            locale,
            remainingDays(days, locale),
            percent(percentage)
        )

    /**
     * The template [resId] in [locale] as a full-match pattern: the literal parts escaped, and
     * every `%n$s` placeholder either the escaped value [fixedArgs] holds for `n`, or `.+`.
     *
     * For texts whose values come from the API rather than from the test: against the real
     * backend the remaining days shrink every day, and the expired fixture's percentage is
     * whatever the extraction returns. Fixing what is known and leaving the rest open still
     * tells one banner variant from another, which is the point of the assertion.
     */
    fun templatePattern(@StringRes resId: Int, locale: Locale, fixedArgs: Map<Int, String> = emptyMap()): Regex {
        val template = string(resId, locale)
        val pattern = StringBuilder()
        var literalStart = 0
        PLACEHOLDER.findAll(template).forEach { placeholder ->
            pattern.append(Regex.escape(template.substring(literalStart, placeholder.range.first)))
            val argument = fixedArgs[placeholder.groupValues[1].toInt()]
            pattern.append(argument?.let { Regex.escape(it) } ?: ANY_VALUE)
            literalStart = placeholder.range.last + 1
        }
        pattern.append(Regex.escape(template.substring(literalStart)))
        return Regex(pattern.toString())
    }

    /**
     * The normal info-banner message in [locale] with the days and the percentage each either
     * fixed or open (`null`). Argument order follows `getInfoBannerText` in the SDK: the
     * remaining days are `%1$s`, the percentage `%2$s`.
     */
    fun normalMessagePattern(locale: Locale, days: Int? = null, percentage: String? = null): Regex {
        val fixed = buildMap<Int, String> {
            days?.let { put(1, remainingDays(it, locale)) }
            percentage?.let { put(2, percent(it)) }
        }
        return templatePattern(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_discount_info_banner_normal_message,
            locale,
            fixed
        )
    }

    /** A `%n$s` (or `%n$d`) placeholder; group 1 is `n`. */
    private val PLACEHOLDER = Regex("%(\\d+)\\$[sd]")

    private const val ANY_VALUE = ".+"

    // endregion
}
