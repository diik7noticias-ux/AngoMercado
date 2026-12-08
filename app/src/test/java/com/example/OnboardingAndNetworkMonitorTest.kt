package com.example

import com.example.data.OnboardingPreferences
import com.example.util.NetworkMonitor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingAndNetworkMonitorTest {

    @Test
    fun `onboarding preferences defaults to false and persists true in DataStore`() = runTest {
        val prefs = OnboardingPreferences(RuntimeEnvironment.getApplication())
        assertFalse(prefs.onboardingCompleted.first())

        prefs.setOnboardingCompleted(true)
        assertTrue(prefs.onboardingCompleted.first())
    }

    @Test
    fun `network monitor activates bluetooth p2p when offline and deactivates when online`() {
        val monitor = NetworkMonitor(RuntimeEnvironment.getApplication())

        monitor.handleConnectivityChanged(online = false)
        assertFalse(monitor.isOnline.value)
        assertTrue(monitor.isBluetoothP2pActive.value)

        monitor.handleConnectivityChanged(online = true)
        assertTrue(monitor.isOnline.value)
        assertFalse(monitor.isBluetoothP2pActive.value)
    }
}
