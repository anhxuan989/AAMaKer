package net.prototux.aare.ui

import net.prototux.aare.host.CarRuntime
import net.prototux.aare.ui.car.isPackagePinned
import net.prototux.aare.ui.car.matchesAppSearch

/** Filter tabs for the phone-side AARE Apps configuration screen. */
internal enum class PhoneAppFilterMode {
    ALL,
    SELECTED,
    PINNED,
}

/**
 * Pure helper functions for selecting, searching, and filtering phone apps and Android Auto apps
 * inside `Cài đặt nâng cao -> Ứng dụng` (`AppsCard`), synchronized directly with `CarRuntime.applyApps`.
 */
internal object AareAppsSelectionLogic {

    /**
     * Checks whether a normal phone app (`standalone:<pkg>`) is currently visible on the car screen:
     * - When [standaloneApps] is off, no standalone phone app is shown.
     * - When [showAllPhoneApps] is on, every installed phone app is shown unless `pkg` or `standalone:<pkg>` is in [hiddenApps].
     * - When [showAllPhoneApps] is off, only packages in [standaloneAppPackages] that are not in [hiddenApps] are shown.
     */
    fun isPhoneAppVisibleInCar(
        pkg: String,
        standaloneApps: Boolean,
        showAllPhoneApps: Boolean,
        standaloneAppPackages: Set<String>,
        hiddenApps: Set<String>,
    ): Boolean {
        if (!standaloneApps) return false
        val standaloneId = CarRuntime.standaloneId(pkg)
        if (pkg in hiddenApps || standaloneId in hiddenApps) return false
        return if (showAllPhoneApps) true else pkg in standaloneAppPackages
    }

    /**
     * Checks whether an Android Auto interface entry (`car:...`, `car_driving:<pkg>`, `media:<pkg>`, `messages:<pkg>`)
     * is currently visible on the car screen.
     */
    fun isAaEntryVisibleInCar(
        entryId: String,
        pkg: String,
        hiddenApps: Set<String>,
    ): Boolean = pkg !in hiddenApps && entryId !in hiddenApps

    /**
     * Computes updated `(hiddenApps, standaloneAppPackages)` when toggling ONLY an Android Auto interface entry
     * without accidentally hiding or showing the sibling normal phone app (`standalone:<pkg>`):
     * - Turning OFF adds [entryId] to `hiddenApps` (and removes any legacy package-wide `pkg` hide only when turning ON).
     * - If `pkg` was previously hidden at the package level and the user turns [entryId] ON while its standalone
     *   phone sibling was hidden via `pkg`, `pkg` is migrated to `standalone:<pkg>` + other AA ids if needed.
     */
    fun toggleAaEntryVisibility(
        entryId: String,
        pkg: String,
        visible: Boolean,
        currentHidden: Set<String>,
    ): Set<String> {
        return if (visible) {
            if (pkg in currentHidden) {
                (currentHidden - pkg - entryId) + CarRuntime.standaloneId(pkg)
            } else {
                currentHidden - entryId
            }
        } else {
            currentHidden + entryId
        }
    }

    /**
     * Computes updated state when toggling a normal phone app (`standalone:<pkg>`):
     * - If [standaloneApps] was false and [visible] is true, enables `standaloneApps = true`.
     * - In `showAllPhoneApps == true` mode: toggles `standalone:<pkg>` inside `hiddenApps` (and if `pkg` was in
     *   `hiddenApps` when turning ON, removes `pkg` so `standalone:<pkg>` can appear).
     * - In `showAllPhoneApps == false` mode: adds/removes `pkg` in `standaloneAppPackages`, and ensures neither
     *   `pkg` nor `standalone:<pkg>` blocks it in `hiddenApps` when turned ON.
     */
    data class PhoneAppToggleResult(
        val standaloneApps: Boolean,
        val showAllPhoneApps: Boolean,
        val standaloneAppPackages: Set<String>,
        val hiddenApps: Set<String>,
    )

    fun togglePhoneAppVisibility(
        pkg: String,
        visible: Boolean,
        standaloneApps: Boolean,
        showAllPhoneApps: Boolean,
        standaloneAppPackages: Set<String>,
        hiddenApps: Set<String>,
    ): PhoneAppToggleResult {
        val standaloneId = CarRuntime.standaloneId(pkg)
        if (visible) {
            val cleanedHidden = hiddenApps - standaloneId - pkg
            return if (showAllPhoneApps) {
                PhoneAppToggleResult(
                    standaloneApps = true,
                    showAllPhoneApps = true,
                    standaloneAppPackages = standaloneAppPackages,
                    hiddenApps = cleanedHidden,
                )
            } else {
                PhoneAppToggleResult(
                    standaloneApps = true,
                    showAllPhoneApps = false,
                    standaloneAppPackages = standaloneAppPackages + pkg,
                    hiddenApps = cleanedHidden,
                )
            }
        } else {
            return if (showAllPhoneApps) {
                PhoneAppToggleResult(
                    standaloneApps = standaloneApps,
                    showAllPhoneApps = true,
                    standaloneAppPackages = standaloneAppPackages - pkg,
                    hiddenApps = hiddenApps + standaloneId,
                )
            } else {
                PhoneAppToggleResult(
                    standaloneApps = standaloneApps,
                    showAllPhoneApps = false,
                    standaloneAppPackages = standaloneAppPackages - pkg,
                    hiddenApps = hiddenApps - standaloneId,
                )
            }
        }
    }

    /**
     * Bulk Select All / Deselect All across [targetPackages] (either all installed phone apps or the
     * currently searched subset):
     * - Selecting all when `targetPackages` covers every installed app cleanly resets `standalone:<pkg>` hides
     *   in `showAllPhoneApps` mode, or adds all `targetPackages` to `standaloneAppPackages` in manual mode.
     * - Deselecting all when `targetPackages` covers every installed app switches `showAllPhoneApps = false` and
     *   clears `standaloneAppPackages` so the user can pick individual apps cleanly from zero!
     */
    fun bulkSetPhoneAppsVisibility(
        targetPackages: Collection<String>,
        allInstalledPackages: Collection<String>,
        visible: Boolean,
        standaloneApps: Boolean,
        showAllPhoneApps: Boolean,
        standaloneAppPackages: Set<String>,
        hiddenApps: Set<String>,
    ): PhoneAppToggleResult {
        val targets = targetPackages.toSet()
        if (targets.isEmpty()) {
            return PhoneAppToggleResult(standaloneApps, showAllPhoneApps, standaloneAppPackages, hiddenApps)
        }
        val coversAll = allInstalledPackages.isNotEmpty() && targets.containsAll(allInstalledPackages)
        val targetStandaloneIds = targets.mapTo(HashSet(targets.size)) { CarRuntime.standaloneId(it) }

        return if (visible) {
            val cleanedHidden = hiddenApps - targetStandaloneIds - targets
            if (showAllPhoneApps) {
                PhoneAppToggleResult(
                    standaloneApps = true,
                    showAllPhoneApps = true,
                    standaloneAppPackages = standaloneAppPackages,
                    hiddenApps = cleanedHidden,
                )
            } else {
                PhoneAppToggleResult(
                    standaloneApps = true,
                    showAllPhoneApps = false,
                    standaloneAppPackages = standaloneAppPackages + targets,
                    hiddenApps = cleanedHidden,
                )
            }
        } else {
            if (coversAll) {
                // Cleanest representation of 0 phone apps selected: manual whitelist mode with empty set
                PhoneAppToggleResult(
                    standaloneApps = true,
                    showAllPhoneApps = false,
                    standaloneAppPackages = emptySet(),
                    hiddenApps = hiddenApps - targetStandaloneIds,
                )
            } else if (showAllPhoneApps) {
                PhoneAppToggleResult(
                    standaloneApps = standaloneApps,
                    showAllPhoneApps = true,
                    standaloneAppPackages = standaloneAppPackages - targets,
                    hiddenApps = hiddenApps + targetStandaloneIds,
                )
            } else {
                PhoneAppToggleResult(
                    standaloneApps = standaloneApps,
                    showAllPhoneApps = false,
                    standaloneAppPackages = standaloneAppPackages - targets,
                    hiddenApps = hiddenApps - targetStandaloneIds,
                )
            }
        }
    }

    /** Pin rank for sorting phone apps (pinned apps in pin order first, then `Int.MAX_VALUE`). */
    fun packagePinRank(pkg: String, pinnedKeys: List<String>): Int {
        for (i in pinnedKeys.indices) {
            val k = pinnedKeys[i]
            if (k == pkg || k.endsWith(":$pkg")) return i
        }
        return Int.MAX_VALUE
    }

    /** Checks whether an item passes the active [query] and [filterMode]. */
    fun matchesFilter(
        label: String,
        pkg: String,
        isVisible: Boolean,
        pinnedKeys: List<String>,
        query: String,
        filterMode: PhoneAppFilterMode,
    ): Boolean {
        if (!matchesAppSearch(label, pkg, query)) return false
        return when (filterMode) {
            PhoneAppFilterMode.ALL -> true
            PhoneAppFilterMode.SELECTED -> isVisible
            PhoneAppFilterMode.PINNED -> isPackagePinned(pkg, pinnedKeys)
        }
    }
}
