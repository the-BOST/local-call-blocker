package com.localcallblocker.core.data.phone

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibPhoneNumberNormalizerTest {

    private lateinit var normalizer: LibPhoneNumberNormalizer

    @Before
    fun setUp() {
        normalizer = LibPhoneNumberNormalizer(ApplicationProvider.getApplicationContext())
    }

    private fun norm(raw: String, region: String = "FR") = normalizer.normalize(raw, region)

    @Test
    fun `french national mobile normalizes to E164`() {
        assertEquals("+33612345678", norm("0612345678"))
    }

    @Test
    fun `french landline with formatting normalizes`() {
        assertEquals("+33162000000", norm("01 62 00 00 00"))
        assertEquals("+33162000000", norm("01.62.00.00.00"))
        assertEquals("+33162000000", norm("(0)1-62-00-00-00".replace("(0)", "0")))
    }

    @Test
    fun `already E164 stays stable`() {
        assertEquals("+33612345678", norm("+33612345678"))
    }

    @Test
    fun `double-zero international prefix becomes plus`() {
        assertEquals("+33162000000", norm("0033162000000"))
    }

    @Test
    fun `international US number parses regardless of default region`() {
        assertEquals("+12025550182", norm("+1 202-555-0182"))
    }

    @Test
    fun `short code is preserved via fallback`() {
        // Not a valid full number; falls back to cleaned form, never throws.
        assertEquals("3949", norm("3949"))
    }

    @Test
    fun `blank input does not throw`() {
        // Should not crash; returns some best-effort string.
        norm("")
    }
}
