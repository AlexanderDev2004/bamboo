package com.bamboo.app.ui.radicals

import androidx.lifecycle.ViewModel
import com.bamboo.app.radicals.KangxiRadical
import com.bamboo.app.radicals.KangxiRadicals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RadicalsUiState(
    val query: String = "",
    val results: List<KangxiRadical> = KangxiRadicals.all,
)

class RadicalsViewModel : ViewModel() {

    private val _state = MutableStateFlow(RadicalsUiState())
    val state = _state.asStateFlow()

    fun onQueryChange(query: String) {
        _state.update {
            it.copy(query = query, results = KangxiRadicals.search(query))
        }
    }
}
