package com.fileflow.app.core.ads

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Lets the consent helper and composables, which are not Hilt injection sites,
 * reach the ad managers.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdsEntryPoint {
    fun interstitialAdManager(): InterstitialAdManager
    fun rewardedAdManager(): RewardedAdManager
    fun adMoments(): AdMoments
}
