package org.tasks.locale

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import androidx.core.app.LocaleManagerCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.dialogs.DialogBuilder
import java.util.Locale
import javax.inject.Inject

/** p4 fork: the language of the phone, Russian or English. */
@AndroidEntryPoint
class LocalePickerDialog : DialogFragment() {
    @Inject lateinit var dialogBuilder: DialogBuilder

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val names = languageTags.map { name(context, it) }
        return dialogBuilder
            .newDialog(R.string.p4_language)
            .setSingleChoiceItems(names, languageTags.indexOf(chosen(context))) { _, which ->
                val fragmentManager = parentFragmentManager
                // a new language opens the screen again, the dialog has to be gone by then
                dismissNow()
                fragmentManager.setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(EXTRA_LOCALE to languageTags[which])
                )
            }
            .setNegativeButton(R.string.cancel, null)
            .create()
    }

    companion object {
        const val EXTRA_LOCALE = "extra_locale"
        const val REQUEST_KEY = "locale_picker_result"

        /** The empty tag is the language of the phone. */
        private const val SYSTEM = ""
        private val languageTags = listOf(SYSTEM, "ru", "en")

        fun newLocalePickerDialog(): LocalePickerDialog = LocalePickerDialog()

        fun chosenName(context: Context): String = name(context, chosen(context))

        private fun chosen(context: Context): String =
            LocaleManagerCompat.getApplicationLocales(context)[0]?.language ?: SYSTEM

        private fun name(context: Context, languageTag: String): String =
            if (languageTag == SYSTEM) {
                context.getString(R.string.p4_language_system)
            } else {
                val locale = Locale.forLanguageTag(languageTag)
                locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
            }
    }
}
