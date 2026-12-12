package com.maylove.launcher.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class LegalDocumentsTest {
    @Test
    fun developerIdentityAndContactAppearInBothTermsLanguages() {
        listOf("id", "en").forEach { language ->
            val terms = LegalDocuments.terms(language)
            assertTrue(terms.contains("DeV_MaYLoVE"))
            assertTrue(terms.contains("devmayloveofficial@gmail.com"))
        }
    }

    @Test
    fun developerIdentityAndContactAppearInBothPrivacyLanguages() {
        listOf("id", "en").forEach { language ->
            val privacy = LegalDocuments.privacy(language)
            assertTrue(privacy.contains("DeV_MaYLoVE"))
            assertTrue(privacy.contains("devmayloveofficial@gmail.com"))
        }
    }

    @Test
    fun licenseNoticeSeparatesApacheEplAndJsonLicenses() {
        listOf("id", "en").forEach { language ->
            val licenses = LegalDocuments.licenses(language)
            assertTrue(licenses.contains("Apache License 2.0"))
            assertTrue(licenses.contains("EPL-1.0"))
            assertTrue(licenses.contains("JSON License"))
            assertTrue(licenses.contains("2026.06.01"))
            assertTrue(licenses.contains("9.5.3"))
            assertTrue(licenses.contains("2.5.0"))
        }
    }
}
