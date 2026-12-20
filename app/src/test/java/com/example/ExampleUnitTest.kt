package com.example

import com.example.core.AttemptRateLimiter
import com.example.core.EnglishStrings
import com.example.core.HindiStrings
import com.example.core.SecurityCrypto
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.FeeAccount
import com.example.data.model.FeeTransactionEntry
import com.example.data.model.PortalRole
import com.example.data.model.PublishedResult
import com.example.data.model.SchoolCatalog
import com.example.data.model.SubjectScoreEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `password hashing and verification are deterministic and salt isolated`() {
        val saltA = SecurityCrypto.generateSalt()
        val saltB = SecurityCrypto.generateSalt()
        assertNotEquals(saltA, saltB)

        val hashA = SecurityCrypto.hashPassword("Abhimanyu@123", saltA)
        assertTrue(SecurityCrypto.verifyPassword("Abhimanyu@123", saltA, hashA))
        assertFalse(SecurityCrypto.verifyPassword("WrongPass", saltA, hashA))
        assertFalse(SecurityCrypto.verifyPassword("Abhimanyu@123", saltB, hashA))
        assertFalse(SecurityCrypto.verifyPassword("", saltA, hashA))
    }

    @Test
    fun `mobile email and linking code validation enforce school portal format`() {
        assertEquals("9876543210", SecurityCrypto.normalizeMobile("+91 98765-43210"))
        assertTrue(SecurityCrypto.isValidMobile("9876543210"))
        assertFalse(SecurityCrypto.isValidMobile("12345"))

        assertTrue(SecurityCrypto.isValidEmail("parent@jayal.edu.in"))
        assertFalse(SecurityCrypto.isValidEmail("invalid-email"))
        assertEquals("parent_jayal_edu_in", SecurityCrypto.normalizeEmailKey("Parent@Jayal.edu.in"))

        val code = SecurityCrypto.generateVerificationCode()
        assertTrue(code.startsWith("SAP-"))
        assertEquals(10, code.length)
        assertTrue(code.matches(Regex("^SAP-[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{6}$")))
    }

    @Test
    fun `rate limiter locks out after max failed attempts and resets cleanly`() {
        val limiter = AttemptRateLimiter(maxAttempts = 3, lockoutDurationMs = 30_000L)
        assertTrue(limiter.checkAllowed(1_000L).isSuccess)
        limiter.recordFailure(1_000L)
        limiter.recordFailure(2_000L)
        assertTrue(limiter.checkAllowed(2_500L).isSuccess)
        limiter.recordFailure(3_000L)
        assertTrue(limiter.checkAllowed(10_000L).isFailure)
        assertTrue(limiter.checkAllowed(35_000L).isSuccess)
        limiter.reset()
        assertTrue(limiter.checkAllowed(35_001L).isSuccess)
    }

    @Test
    fun `school catalog classes and grade calculation cover all tiers`() {
        assertEquals(14, SchoolCatalog.DEFAULT_CLASSES.size)
        assertEquals("LKG", SchoolCatalog.DEFAULT_CLASSES.first().name)
        assertEquals("Class 12", SchoolCatalog.DEFAULT_CLASSES.last().name)
        assertEquals("shree abhimanyu school jayal", SchoolCatalog.ADMIN_LOGIN_ID)

        assertEquals("A+", SchoolCatalog.calculateGrade(95.0))
        assertEquals("A", SchoolCatalog.calculateGrade(85.0))
        assertEquals("B+", SchoolCatalog.calculateGrade(75.0))
        assertEquals("B", SchoolCatalog.calculateGrade(65.0))
        assertEquals("C+", SchoolCatalog.calculateGrade(55.0))
        assertEquals("C", SchoolCatalog.calculateGrade(45.0))
        assertEquals("D", SchoolCatalog.calculateGrade(35.0))
        assertEquals("F", SchoolCatalog.calculateGrade(20.0))
    }

    @Test
    fun `fee and published result map roundtrips preserve values`() {
        val tx = FeeTransactionEntry(
            receiptNumber = "SAP-100201",
            amountPaid = 4500.0,
            paymentDate = "2026-07-15",
            paymentMethod = "UPI",
            transactionId = "UPI-998877",
            description = "Quarter 1 Tuition"
        )
        val account = FeeAccount(
            studentId = "stu_1",
            totalAnnualFees = 18000.0,
            discount = 1000.0,
            totalPaidFees = 4500.0,
            pendingFees = 12500.0,
            transactions = listOf(tx.toMap())
        )
        assertEquals(1, account.parsedTransactions.size)
        assertEquals(tx, account.parsedTransactions.first())

        val score = SubjectScoreEntry("Mathematics", 100.0, 33.0, 92.0, 92.0, "A+", true)
        val result = PublishedResult(subjectScores = listOf(score.toMap()))
        assertEquals(1, result.parsedScores.size)
        assertEquals(score, result.parsedScores.first())

        val cfg = ExamSubjectConfig("sub_math", "Mathematics", 100.0, 33.0)
        assertEquals(cfg, ExamSubjectConfig.fromMap(cfg.toMap()))
    }

    @Test
    fun `bilingual strings and roles are complete`() {
        assertEquals(PortalRole.ADMIN, PortalRole.fromWire("admin"))
        assertEquals(PortalRole.PARENT, PortalRole.fromWire("parent"))
        assertEquals(PortalRole.STUDENT, PortalRole.fromWire("unknown"))
        assertTrue(EnglishStrings.schoolFullName.contains("SHREE ABHIMANYU"))
        assertTrue(HindiStrings.schoolFullName.contains("अभिमन्यु"))
        assertTrue(HindiStrings.classesTitle.isNotBlank())
    }
}
