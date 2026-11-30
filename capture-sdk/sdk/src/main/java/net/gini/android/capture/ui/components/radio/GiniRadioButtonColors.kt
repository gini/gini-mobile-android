package net.gini.android.capture.ui.components.radio

import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import net.gini.android.capture.ui.theme.GiniTheme

/**
 * Colors of [GiniRadioButton].
 *
 * @property selectedColor ring and dot when selected
 * @property unselectedColor ring when not selected
 * @property disabledColor ring and dot when disabled
 * @property errorColor ring and dot when the button is in the error state
 */
@Immutable
data class GiniRadioButtonColors(
    val selectedColor: Color = Color.Unspecified,
    val unselectedColor: Color = Color.Unspecified,
    val disabledColor: Color = Color.Unspecified,
    val errorColor: Color = Color.Unspecified,
) {

    /**
     * These colors with every [Color.Unspecified] one replaced by its theme default from
     * [colors], so a partly specified instance still shows every state in the Gini colors.
     */
    @Composable
    internal fun orDefaults(): GiniRadioButtonColors {
        val defaults = colors()
        return GiniRadioButtonColors(
            selectedColor = selectedColor.takeOrElse { defaults.selectedColor },
            unselectedColor = unselectedColor.takeOrElse { defaults.unselectedColor },
            disabledColor = disabledColor.takeOrElse { defaults.disabledColor },
            errorColor = errorColor.takeOrElse { defaults.errorColor },
        )
    }

    @Composable
    internal fun toMaterialRadioButtonColors(isError: Boolean): RadioButtonColors {
        val resolved = orDefaults()
        return RadioButtonDefaults.colors(
            selectedColor = if (isError) resolved.errorColor else resolved.selectedColor,
            unselectedColor = if (isError) resolved.errorColor else resolved.unselectedColor,
            disabledSelectedColor = resolved.disabledColor,
            disabledUnselectedColor = resolved.disabledColor,
        )
    }

    companion object {
        @Composable
        fun colors(
            selectedColor: Color = GiniTheme.colorScheme.text.accent,
            unselectedColor: Color = GiniTheme.colorScheme.checkbox.box.unchecked,
            disabledColor: Color = GiniTheme.colorScheme.checkbox.box.disabled,
            errorColor: Color = GiniTheme.colorScheme.errorHint.content,
        ) = GiniRadioButtonColors(
            selectedColor = selectedColor,
            unselectedColor = unselectedColor,
            disabledColor = disabledColor,
            errorColor = errorColor,
        )
    }
}
