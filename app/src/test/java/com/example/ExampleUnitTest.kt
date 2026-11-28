package com.example

import com.example.model.CoupleUser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun onlyRionAndSylvitaCredentialsAreAccepted() {
        assertEquals(CoupleUser.RION, CoupleUser.authenticateCredentials("Rion", "rion2009"))
        assertEquals(CoupleUser.RION, CoupleUser.authenticateCredentials("rion", "rion2009"))
        assertEquals(CoupleUser.SYLVITA, CoupleUser.authenticateCredentials("Sylvita", "sylvita2009"))
        assertNull(CoupleUser.authenticateCredentials("Rion", "wrongpass"))
        assertNull(CoupleUser.authenticateCredentials("Alex", "rion2009"))
    }
}
