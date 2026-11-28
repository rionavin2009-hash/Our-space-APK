package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.CoupleUser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Our Space", appName)
    }

    @Test
    fun `only Rion and Sylvita credentials are accepted`() {
        assertEquals(CoupleUser.RION, CoupleUser.authenticateCredentials("Rion", "rion2009"))
        assertEquals(CoupleUser.SYLVITA, CoupleUser.authenticateCredentials("Sylvita", "sylvita2009"))
        assertNull(CoupleUser.authenticateCredentials("Rion", "wrongpass"))
        assertNull(CoupleUser.authenticateCredentials("Alex", "rion2009"))
    }
}
