package io.github.codingparsa.orb.data

/** Pure rules for choosing which languages of a downloaded model pack to pin to the keyboard. */
object PackPinRules {
    /** Multi-language packs ask which languages to add; single-language packs pin their only language directly. */
    fun needsLanguagePicker(pack: CatalogPack): Boolean = pack.languages.size > 1

    /** Whether tapping Download should open the language picker before starting. */
    fun needsPickerForDownload(
        pack: CatalogPack,
        alreadyPinned: Collection<String>,
        maxPinned: Int = SettingsRules.MAX_PINNED,
    ): Boolean {
        val selectable = selectableCodes(pack, alreadyPinned)
        if (selectable.isEmpty()) return false
        if (needsLanguagePicker(pack)) return true
        // Single-language pack with no free pin slots: show the picker so the user sees why
        // it cannot be pinned automatically and can still download without pinning.
        return remainingSlots(alreadyPinned.size, maxPinned) <= 0
    }

    fun remainingSlots(pinnedCount: Int, maxPinned: Int = SettingsRules.MAX_PINNED): Int =
        (maxPinned - pinnedCount).coerceAtLeast(0)

    fun selectableCodes(pack: CatalogPack, alreadyPinned: Collection<String>): List<String> =
        pack.languages.map { it.code }.filter { it !in alreadyPinned }.distinct()

    /**
     * Default checks in the picker: all not-yet-pinned languages when they fit in the remaining
     * pin slots, otherwise just the pack's primary language (never more than the slots allow).
     */
    fun initialSelection(
        pack: CatalogPack,
        alreadyPinned: Collection<String>,
        maxPinned: Int = SettingsRules.MAX_PINNED,
    ): Set<String> {
        val selectable = selectableCodes(pack, alreadyPinned)
        val slots = remainingSlots(alreadyPinned.size, maxPinned)
        return when {
            slots <= 0 || selectable.isEmpty() -> emptySet()
            selectable.size <= slots -> selectable.toSet()
            else -> setOf(selectable.first())
        }
    }

    fun canToggle(
        code: String,
        selected: Set<String>,
        alreadyPinned: Collection<String>,
        maxPinned: Int = SettingsRules.MAX_PINNED,
    ): Boolean {
        if (code in alreadyPinned) return false
        if (code in selected) return true
        return selected.size < remainingSlots(alreadyPinned.size, maxPinned)
    }

    /**
     * Repairs older installs that downloaded a pack (e.g. Persian) without pinning any of its
     * languages: pin each installed pack's primary language when the pack has no pinned language.
     */
    fun autoPinInstalledPrimaries(
        installedPacks: List<CatalogPack>,
        current: AppSettings,
        maxPinned: Int = SettingsRules.MAX_PINNED,
    ): AppSettings {
        var next = current
        for (pack in installedPacks) {
            if (next.pinnedLanguages.size >= maxPinned) break
            if (pack.languages.any { it.code in next.pinnedLanguages }) continue
            val primary = pack.languages.firstOrNull { it.code.isNotBlank() } ?: continue
            next = SettingsRules.pin(next, primary.code)
        }
        return next
    }
}
