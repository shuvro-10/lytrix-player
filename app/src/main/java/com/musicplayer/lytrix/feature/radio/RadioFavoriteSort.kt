package com.musicplayer.lytrix.feature.radio

import java.text.CollationKey
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

enum class RadioFavoriteSort(val id: String, val label: String) {
    Newest("newest", "Newest added"),
    Oldest("oldest", "Oldest added"),
    NameAscending("name_asc", "Name (A–Z)"),
    NameDescending("name_desc", "Name (Z–A)"),
    Country("country", "By country"),
    Genre("genre", "By genre"),
    Custom("custom", "Custom order");

    companion object {
        val Default = Newest

        fun fromId(id: String?): RadioFavoriteSort = entries.firstOrNull { it.id == id } ?: Default
    }
}

internal data class RadioFavoriteGroup<T>(val key: String, val title: String?, val items: List<T>)

internal fun radioFavoriteGroups(
    items: List<RadioStation>,
    sort: RadioFavoriteSort,
    locale: Locale = Locale.getDefault(),
    customOrder: List<String> = emptyList()
): List<RadioFavoriteGroup<RadioStation>> {
    if (items.isEmpty()) return emptyList()
    val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
    val entries = items.mapIndexed { index, station ->
        RankedStation(station, index, collator.getCollationKey(station.name.trim()))
    }
    val byName = compareBy<RankedStation> { it.nameKey }.thenBy { it.index }
    val newest = compareByDescending<RankedStation> { it.station.addedAt }.thenBy { it.index }
    return when (sort) {
        RadioFavoriteSort.Newest -> listOf(ungrouped(sort, entries.sortedWith(newest)))
        RadioFavoriteSort.Oldest -> listOf(ungrouped(sort, entries.sortedWith(newest.reversed())))
        RadioFavoriteSort.NameAscending -> listOf(ungrouped(sort, entries.sortedWith(byName)))
        RadioFavoriteSort.NameDescending -> listOf(ungrouped(sort, entries.sortedWith(byName.reversed())))
        RadioFavoriteSort.Country -> grouped(sort, entries, collator, byName, "Other countries") { s ->
            val code = s.countryCode.trim().uppercase(Locale.ROOT)
            val display = if (code.isNotBlank()) {
                runCatching { Locale.Builder().setRegion(code).build().getDisplayCountry(locale) }
                    .getOrDefault("")
                    .takeIf { it.isNotBlank() && !it.equals(code, true) }
            } else null
            display ?: s.country.trim().takeIf(String::isNotBlank)
        }
        RadioFavoriteSort.Genre -> grouped(sort, entries, collator, byName, "Other genres") { s ->
            primaryRadioGenre(s.tags)?.displayName
        }
        RadioFavoriteSort.Custom -> {
            val positions = customOrder.withIndex().associate { (pos, id) -> id to pos }
            listOf(ungrouped(sort, entries.sortedWith(compareBy<RankedStation> { positions[it.station.uuid] ?: Int.MAX_VALUE }.thenBy { it.index })))
        }
    }
}

internal fun customRadioFavoriteOrder(favoriteIds: List<String>, movedIds: List<String>): List<String> {
    val saved = favoriteIds.toSet()
    return movedIds.filter(saved::contains).distinct()
}

internal fun primaryRadioGenre(tags: List<String>): RadioCategory? {
    for (tag in tags) {
        val words = " ${normalizeRadioGenreTag(tag)} "
        var match: RadioCategory? = null
        var matchIndex = Int.MAX_VALUE
        for ((category, aliases) in radioGenreAliases) {
            for (alias in aliases) {
                val index = words.indexOf(alias)
                if (index in 0 until matchIndex) {
                    match = category
                    matchIndex = index
                }
            }
        }
        if (match != null) return match
    }
    return null
}

private class RankedStation(val station: RadioStation, val index: Int, val nameKey: CollationKey)

private fun ungrouped(sort: RadioFavoriteSort, entries: List<RankedStation>) =
    RadioFavoriteGroup(sort.id, null, entries.map { it.station })

private fun grouped(
    sort: RadioFavoriteSort,
    entries: List<RankedStation>,
    collator: Collator,
    byName: Comparator<RankedStation>,
    fallbackTitle: String,
    title: (RadioStation) -> String?
): List<RadioFavoriteGroup<RadioStation>> = entries.groupBy { title(it.station) }
    .map { (groupTitle, members) -> Triple(groupTitle, groupTitle?.let(collator::getCollationKey), members) }
    .sortedWith(compareBy<Triple<String?, CollationKey?, List<RankedStation>>> { it.first == null }.thenBy { it.second })
    .map { (groupTitle, _, members) ->
        RadioFavoriteGroup(
            key = "${sort.id}:${groupTitle ?: ""}",
            title = groupTitle ?: fallbackTitle,
            items = members.sortedWith(byName).map { it.station }
        )
    }

private val combiningMarks = Regex("\\p{Mn}+")
private val punctuation = Regex("[^\\p{L}\\p{N}]+")

private fun normalizeRadioGenreTag(tag: String): String =
    Normalizer.normalize(tag.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .replace(punctuation, " ")
        .trim()

private val radioGenreAliases: List<Pair<RadioCategory, List<String>>> = listOf(
    RadioCategory.HipHop to listOf(" hip hop ", " hiphop ", " rap ", " trap "),
    RadioCategory.Electronic to listOf(" electronic ", " edm ", " techno ", " house ", " trance "),
    RadioCategory.Dance to listOf(" dance ", " club ", " disco "),
    RadioCategory.Chill to listOf(" chill ", " chillout ", " lounge ", " ambient ", " lofi "),
    RadioCategory.Classical to listOf(" classical ", " symphony ", " opera ", " baroque "),
    RadioCategory.Jazz to listOf(" jazz ", " blues ", " swing "),
    RadioCategory.Rock to listOf(" rock ", " metal ", " punk ", " indie ", " alternative "),
    RadioCategory.Pop to listOf(" pop ", " top 40 ", " hits "),
    RadioCategory.News to listOf(" news ", " information "),
    RadioCategory.Sport to listOf(" sport ", " sports "),
    RadioCategory.Talk to listOf(" talk ", " podcast ", " comedy "),
    RadioCategory.Music to listOf(" music ")
)
