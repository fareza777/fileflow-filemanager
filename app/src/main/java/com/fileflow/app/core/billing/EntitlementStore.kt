package com.fileflow.app.core.billing

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

// A file of its own, not the settings store: "Reset settings" clears every
// preference there, and that must not take a purchase with it.
private val Context.entitlementStore: DataStore<Preferences> by
    preferencesDataStore(name = "fileflow_entitlements")

/** Remembers the purchase on the device, so ads stay off with no connection. */
@Singleton
class EntitlementStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val adsRemovedKey = booleanPreferencesKey("ads_removed")
    private val adFreeUntilKey = longPreferencesKey("ad_free_until")

    /** Emits the stored answer; a read failure is treated as "not purchased". */
    val adsRemoved: Flow<Boolean> = context.entitlementStore.data
        .map { it[adsRemovedKey] ?: false }
        .catch { emit(false) }

    suspend fun setAdsRemoved(value: Boolean) {
        runCatching { context.entitlementStore.edit { it[adsRemovedKey] = value } }
    }

    /** Epoch ms until which a rewarded ad keeps ads hidden; 0 when none was earned. */
    val adFreeUntil: Flow<Long> = context.entitlementStore.data
        .map { it[adFreeUntilKey] ?: 0L }
        .catch { emit(0L) }

    suspend fun setAdFreeUntil(value: Long) {
        runCatching { context.entitlementStore.edit { it[adFreeUntilKey] = value } }
    }
}