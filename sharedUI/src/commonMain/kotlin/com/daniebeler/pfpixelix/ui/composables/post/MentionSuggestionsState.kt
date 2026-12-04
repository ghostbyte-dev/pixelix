package com.daniebeler.pfpixelix.ui.composables.post

data class SuggestionsState(
    val isLoading: Boolean = false,
    /**
     * suggestions: Pair of text, imageUrl
     */
    val suggestions: List<Pair<String, String?>> = emptyList(),
    val error: String = ""
)
