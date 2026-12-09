package net.gini.android.capture.internal.provider

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CameraScanModeSessionStoreTest {

    @Test
    fun `holds no mode before the user picks one`() {
        val store = CameraScanModeSessionStore()

        assertThat(store.get()).isNull()
    }

    @Test
    fun `returns the mode the user picked last`() {
        val store = CameraScanModeSessionStore()

        store.set(onlyQrCodeScanning = true)
        assertThat(store.get()).isTrue()

        store.set(onlyQrCodeScanning = false)
        assertThat(store.get()).isFalse()
    }

    @Test
    fun `reset forgets the picked mode so the next session starts in the default mode`() {
        val store = CameraScanModeSessionStore()
        store.set(onlyQrCodeScanning = true)

        store.reset()

        assertThat(store.get()).isNull()
    }
}
