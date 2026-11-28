package com.openjarvis.agent

import java.util.Locale

/**
 * Resolves an app label only when the user's wording identifies one package.
 * Exact labels take priority; partial labels are accepted only if unique.
 */
internal object AppLabelResolver {
    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT)

    fun resolve(label: String, labeledApps: List<Pair<String, String>>): String? {
        val query = normalize(label)
        if (query.isBlank()) return null

        val apps = labeledApps
            .filter { it.first.isNotBlank() && it.second.isNotBlank() }
            .map { it.first to normalize(it.second) }
            .distinctBy { it.first }

        val exact = apps.filter { it.second == query }.map { it.first }.distinct()
        if (exact.size == 1) return exact.single()
        if (exact.size > 1) return null

        return apps
            .filter { it.second.contains(query) }
            .map { it.first }
            .distinct()
            .singleOrNull()
    }
}
