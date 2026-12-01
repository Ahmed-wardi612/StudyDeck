package com.ahmed.studydeck

/**
 * Merges the data of two devices. Pure Kotlin, used by both the phone and the desktop.
 *
 * Rules:
 * - Decks and cards are matched by ID; when both devices have one, the newest version wins
 *   (decks by their own fields, cards one by one, so edits on both devices are kept).
 * - Something deleted on either device stays deleted, unless it was changed after the deletion.
 * - Merging is repeatable: merging the result again with the same data changes nothing.
 */
fun mergeAppData(local: AppData, remote: AppData): AppData {
    val deletedIds = buildMap {
        putAll(local.deletedIds)
        remote.deletedIds.forEach { (id, deletedAt) -> put(id, maxOf(deletedAt, get(id) ?: deletedAt)) }
    }

    fun isDeleted(id: String, updatedAt: Long): Boolean =
        deletedIds[id]?.let { deletedAt -> deletedAt >= updatedAt } ?: false

    val decks = (local.decks + remote.decks)
        .groupBy { it.id }
        .values
        .mapNotNull { versions ->
            val newest = versions.maxBy { it.updatedAt }
            if (isDeleted(newest.id, newest.updatedAt)) return@mapNotNull null

            val cards = versions
                .flatMap { it.cards }
                .groupBy { it.id }
                .values
                .map { cardVersions -> cardVersions.maxBy { it.updatedAt } }
                .filterNot { isDeleted(it.id, it.updatedAt) }

            newest.copy(cards = cards)
        }

    return AppData(decks = decks, deletedIds = deletedIds)
}
