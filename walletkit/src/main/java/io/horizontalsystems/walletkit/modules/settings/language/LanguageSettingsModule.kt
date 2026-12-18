package io.horizontalsystems.walletkit.modules.settings.language

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.horizontalsystems.walletkit.R
import io.horizontalsystems.walletkit.core.App
import io.horizontalsystems.walletkit.helpers.LocaleType

object LanguageSettingsModule {
    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LanguageSettingsViewModel(App.languageManager, App.localStorage) as T
        }
    }

}

val LocaleType.icon: Int
    get() {
        return when(this) {
            LocaleType.De -> R.drawable.icon_32_flag_germany
            LocaleType.En -> R.drawable.icon_32_flag_england
            LocaleType.Es -> R.drawable.icon_32_flag_spain
            LocaleType.PtBr -> R.drawable.icon_32_flag_brazil
            LocaleType.Fa -> R.drawable.icon_32_flag_iran
            LocaleType.Fr -> R.drawable.icon_32_flag_france
            LocaleType.Kk -> R.drawable.icon_32_flag_kazakhstan
            LocaleType.Ko -> R.drawable.icon_32_flag_korea
            LocaleType.Ru -> R.drawable.icon_32_flag_russia
            LocaleType.Tr -> R.drawable.icon_32_flag_turkey
            LocaleType.Zh -> R.drawable.icon_32_flag_china
        }
    }

data class LanguageViewItem(
    val localeType: LocaleType,
    val name: String,
    val nativeName: String,
    val icon: Int,
    var current: Boolean,
)
