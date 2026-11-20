package io.github.youndie.field.theme

import androidx.compose.runtime.Immutable

/**
 * Accessible names of the kit's own controls, set once through [FieldTheme] so an app can localise them
 * (research D13: English by default). A string no control reads is removed rather than kept.
 *
 * @property close the close button of a dialog, a sheet or a snackbar
 * @property clear the clear button of a text field or a search bar
 * @property delete the delete action of a list's row, for the keyboard and a screen reader
 * @property refresh the refresh action of a pull-to-refresh, for a screen reader
 * @property moreActions the arrow of a split button, which opens its other actions
 */
@Immutable
public class FieldStrings(
    public val close: String = "Close",
    public val clear: String = "Clear",
    public val delete: String = "Delete",
    public val refresh: String = "Refresh",
    public val moreActions: String = "More actions",
)
