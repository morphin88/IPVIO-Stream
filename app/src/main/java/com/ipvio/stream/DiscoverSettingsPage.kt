package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ipvio.stream.DiscoverSettingsLogic as L

/**
 * T-275d: Settings > Discover. The switches of [DiscoverStore] for the active profile, plus "Reset recommendation profile"
 * and "Clear recommendation history" (danger style with confirmation, DESIGN 4.1). Only the shared settings components
 * (`ToggleRow`, `ConfirmPill`, `Hint`, `SectionTitle`); no new look. Reads one small preferences file when the page opens,
 * like the other settings pages; nothing is computed and nothing runs in the background here.
 *
 * Switching the main switch off stops the candidate pool at once ([DiscoverPool.off], T-275c). Switching it on starts
 * nothing: the pool is built when the Discover screen opens (T-275f).
 */
@Composable
internal fun DiscoverSettingsPage(ctx: Context) {
    val keyWorks = remember { MetaRepo.enabled() }
    var s by remember(Profiles.active) { mutableStateOf(DiscoverStore.settings(ctx)) }
    val on = L.effectiveOn(s.on, keyWorks)

    ToggleRow(L.MAIN.title, L.MAIN.desc, on, more = if (keyWorks) null else L.NO_KEY) { v ->
        DiscoverStore.setFlag(ctx, L.MAIN.key, v)
        if (L.stopsPool(on, v)) DiscoverPool.off()
        s = DiscoverStore.settings(ctx)
        DiscoverGate.changed()   // T-275e: the sidebar entry follows the main switch
    }

    L.ROWS.forEach { row ->
        ToggleRow(row.title, row.desc, L.shown(row, s, on)) { v ->
            DiscoverStore.setFlag(ctx, row.key, L.toStore(row, v))
            s = DiscoverStore.settings(ctx)
            DiscoverGate.changed()   // T-275e: "Show the menu entry when Discover is off"
        }
    }

    // Both actions work with Discover off as well; they keep every switch (DiscoverStore.resetProfile / clearHistory)
    SectionTitle(L.DATA_TITLE)
    // One box per action, so each text stands with its own button (T-475)
    SettingBox {
        Hint(L.RESET_PROFILE_HINT)
        ConfirmPill(L.RESET_PROFILE) {
            DiscoverStore.resetProfile(ctx)
            AppToast.show(ctx, Lang.tr(L.RESET_PROFILE_DONE))
        }
    }
    SettingBox {
        Hint(L.CLEAR_HISTORY_HINT)
        ConfirmPill(L.CLEAR_HISTORY) {
            DiscoverStore.clearHistory(ctx)
            AppToast.show(ctx, Lang.tr(L.CLEAR_HISTORY_DONE))
        }
    }
}
