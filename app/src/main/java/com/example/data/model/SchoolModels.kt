package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PortalRole(val wire: String) {
    ADMIN("admin"),
    STUDENT("student"),
    PARENT("parent");

    companion object {
        fun fromWire(value: String?): PortalRole =
            entries.firstOrNull { it.wire == value } ?: STUDENT
    }
}

enum class AccountStatus(val wire: String) {
    ACTIVE("active"),
    SUSPENDED("suspended"),
    DEACTIVATED("deactivated");

    companion object {
        fun fromWire(value: String?): AccountStatus =
            entries.firstOrNull { it.wire == value } ?: ACTIVE
    }
}

enum class VerificationStatus(val wire: String) {
    UNVERIFIED("unverified"),
    VERIFIED("verified");

    companion object {
        fun fromWire(value: String?): VerificationStatus =
            entries.firstOrNull { it.wire == value } ?: UNVERIFIED
    }
}

object SchoolCatalog {
    data class ClassSeed(val id: String, val name: String, val sortOrder: Int)

    val DEFAULT_CLASSES: List<ClassSeed> = listOf(
        ClassSeed("lkg", "LKG", 1),
        ClassSeed("ukg", "UKG", 2),
        ClassSeed("class_1", "Class 1", 3),
        ClassSeed("class_2", "Class 2", 4),
        ClassSeed("class_3", "Class 3", 5),
        ClassSeed("class_4", "Class 4", 6),
        ClassSeed("class_5", "Class 5", 7),
        ClassSeed("class_6", "Class 6", 8),
        ClassSeed("class_7", "Class 7", 9),
        ClassSeed("class_8", "Class 8", 10),
        ClassSeed("class_9", "Class 9", 11),
        ClassSeed("class_10", "Class 10", 12),
        ClassSeed("class_11", "Class 11", 13),
        ClassSeed("class_12", "Class 12", 14)
    )

    val EXAM_TEMPLATES: List<String> = listOf(
        "Unit Test 1",
        "Unit Test 2",
        "Monthly Test",
        "Weekly Test",
        "Half Yearly Examination",
        "Annual Examination",
        "Pre-Board Examination"
    )

    val PAYMENT_METHODS: List<String> = listOf(
        "Cash", "UPI", "Bank Transfer", "Cheque", "Card"
    )

    const val ADMIN_LOGIN_ID = "shree abhimanyu school jayal"
    const val SCHOOL_FULL_NAME = "Shree Abhimanyu Public Senior Secondary School"
    const val SCHOOL_SHORT_NAME = "Shree Abhimanyu School"
    const val SCHOOL_ADDRESS = "Didwana Road, Jayal, Rajasthan, India"

    fun calculateGrade(percentage: Double): String = when {
        percentage >= 91.0 -> "A+"
        percentage >= 81.0 -> "A"
        percentage >= 71.0 -> "B+"
        percentage >= 61.0 -> "B"
        percentage >= 51.0 -> "C+"
        percentage >= 41.0 -> "C"
        percentage >= 33.0 -> "D"
        else -> "F"
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val mobileNumber: String = "",
    val emailAddress: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val role: String = PortalRole.STUDENT.wire,
    val accountStatus: String = AccountStatus.ACTIVE.wire,
    val verificationStatus: String = VerificationStatus.UNVERIFIED.wire,
    val requestedClassId: String = "",
    val requestedAdmissionOrRoll: String = "",
    val linkedStudentIds: List<String> = emptyList(),
    val activeChildStudentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: PortalRole get() = PortalRole.fromWire(role)
    val parsedStatus: AccountStatus get() = AccountStatus.fromWire(accountStatus)
    val parsedVerification: VerificationStatus get() = VerificationStatus.fromWire(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class AdminAccount(
    @DocumentId val id: String = "",
    val loginId: String = SchoolCatalog.ADMIN_LOGIN_ID,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolSettings(
    @DocumentId val id: String = "",
    val schoolName: String = SchoolCatalog.SCHOOL_FULL_NAME,
    val shortName: String = SchoolCatalog.SCHOOL_SHORT_NAME,
    val address: String = SchoolCatalog.SCHOOL_ADDRESS,
    val activeSessionName: String = "2026-27",
    val logoBase64: String = "",
    val splashBase64: String = "",
    val dashboardBannerBase64: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val name: String = "",
    val sortOrder: Long = 0L,
    val sectionDefault: String = "A",
    val studentCount: Long = 0L,
    val bannerBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentPrivate(
    @DocumentId val id: String = "",
    val studentName: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val mobileNumber: String = "",
    val parentMobileNumber: String = "",
    val emailAddress: String = "",
    val residentialAddress: String = "",
    val dateOfBirth: String = "",
    val gender: String = "Male",
    val classId: String = "",
    val className: String = "",
    val section: String = "A",
    val rollNumber: String = "",
    val admissionNumber: String = "",
    val admissionDate: String = "",
    val photoBase64: String = "",
    val academicStatus: String = "active",
    val authorizedStudentUid: String = "",
    val authorizedParentUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentPublic(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val section: String = "A",
    val studentName: String = "",
    val rollNumber: String = "",
    val admissionNumber: String = "",
    val academicStatus: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentParentLink(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val className: String = "",
    val admissionNumber: String = "",
    val rollNumber: String = "",
    val linkRole: String = "parent",
    val verificationCode: String = "",
    val linkStatus: String = "verified",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationCode(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val admissionNumber: String = "",
    val rollNumber: String = "",
    val targetRole: String = "any",
    val used: Boolean = false,
    val usedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeCategory(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val academicSession: String = "2026-27",
    val admissionFees: Double = 0.0,
    val tuitionFees: Double = 0.0,
    val examinationFees: Double = 0.0,
    val bookFees: Double = 0.0,
    val transportFees: Double = 0.0,
    val otherCharges: Double = 0.0,
    val totalAnnualFees: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeTransactionEntry(
    val receiptNumber: String = "",
    val amountPaid: Double = 0.0,
    val paymentDate: String = "",
    val paymentMethod: String = "Cash",
    val transactionId: String = "",
    val description: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "receiptNumber" to receiptNumber,
        "amountPaid" to amountPaid,
        "paymentDate" to paymentDate,
        "paymentMethod" to paymentMethod,
        "transactionId" to transactionId,
        "description" to description
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): FeeTransactionEntry = FeeTransactionEntry(
            receiptNumber = map["receiptNumber"] as? String ?: "",
            amountPaid = (map["amountPaid"] as? Number)?.toDouble() ?: 0.0,
            paymentDate = map["paymentDate"] as? String ?: "",
            paymentMethod = map["paymentMethod"] as? String ?: "Cash",
            transactionId = map["transactionId"] as? String ?: "",
            description = map["description"] as? String ?: ""
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FeeAccount(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val className: String = "",
    val admissionNumber: String = "",
    val totalAnnualFees: Double = 0.0,
    val admissionFees: Double = 0.0,
    val tuitionFees: Double = 0.0,
    val examinationFees: Double = 0.0,
    val bookFees: Double = 0.0,
    val transportFees: Double = 0.0,
    val otherCharges: Double = 0.0,
    val discount: Double = 0.0,
    val totalPaidFees: Double = 0.0,
    val pendingFees: Double = 0.0,
    val lastPaymentDate: String = "",
    val transactions: List<Map<String, Any>> = emptyList(),
    val authorizedStudentUid: String = "",
    val authorizedParentUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedTransactions: List<FeeTransactionEntry>
        get() = transactions.map { FeeTransactionEntry.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class FeeTransaction(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val className: String = "",
    val admissionNumber: String = "",
    val amountPaid: Double = 0.0,
    val paymentDate: String = "",
    val paymentMethod: String = "Cash",
    val transactionId: String = "",
    val description: String = "",
    val receiptNumber: String = "",
    val authorizedStudentUid: String = "",
    val authorizedParentUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectItem(
    @DocumentId val id: String = "",
    val subjectName: String = "",
    val subjectCode: String = "",
    val defaultMaxMarks: Long = 100L,
    val defaultPassingMarks: Long = 33L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClassSubject(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val maxMarks: Long = 100L,
    val passingMarks: Long = 33L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamSubjectConfig(
    val subjectId: String = "",
    val subjectName: String = "",
    val maxMarks: Double = 100.0,
    val passingMarks: Double = 33.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "subjectId" to subjectId,
        "subjectName" to subjectName,
        "maxMarks" to maxMarks,
        "passingMarks" to passingMarks
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ExamSubjectConfig = ExamSubjectConfig(
            subjectId = map["subjectId"] as? String ?: "",
            subjectName = map["subjectName"] as? String ?: "",
            maxMarks = (map["maxMarks"] as? Number)?.toDouble() ?: 100.0,
            passingMarks = (map["passingMarks"] as? Number)?.toDouble() ?: 33.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Examination(
    @DocumentId val id: String = "",
    val examName: String = "",
    val classId: String = "",
    val className: String = "",
    val examDate: String = "",
    val academicSession: String = "2026-27",
    val description: String = "",
    val subjectConfigs: List<Map<String, Any>> = emptyList(),
    val published: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSubjects: List<ExamSubjectConfig>
        get() = subjectConfigs.map { ExamSubjectConfig.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class StudentMark(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examName: String = "",
    val classId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val maxMarks: Double = 100.0,
    val passingMarks: Double = 33.0,
    val obtainedMarks: Double = 0.0,
    val percentage: Double = 0.0,
    val grade: String = "A",
    val passed: Boolean = true,
    val teacherRemarks: String = "",
    val improvementSuggestions: String = "",
    val publishRemarks: Boolean = false,
    val examDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentRemark(
    @DocumentId val id: String = "",
    val examId: String = "",
    val studentId: String = "",
    val classId: String = "",
    val teacherRemarks: String = "",
    val improvementSuggestions: String = "",
    val confidentialNotes: String = "",
    val publishable: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectScoreEntry(
    val subjectName: String = "",
    val maxMarks: Double = 100.0,
    val passingMarks: Double = 33.0,
    val obtainedMarks: Double = 0.0,
    val percentage: Double = 0.0,
    val grade: String = "A",
    val passed: Boolean = true
) {
    fun toMap(): Map<String, Any> = mapOf(
        "subjectName" to subjectName,
        "maxMarks" to maxMarks,
        "passingMarks" to passingMarks,
        "obtainedMarks" to obtainedMarks,
        "percentage" to percentage,
        "grade" to grade,
        "passed" to passed
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): SubjectScoreEntry = SubjectScoreEntry(
            subjectName = map["subjectName"] as? String ?: "",
            maxMarks = (map["maxMarks"] as? Number)?.toDouble() ?: 100.0,
            passingMarks = (map["passingMarks"] as? Number)?.toDouble() ?: 33.0,
            obtainedMarks = (map["obtainedMarks"] as? Number)?.toDouble() ?: 0.0,
            percentage = (map["percentage"] as? Number)?.toDouble() ?: 0.0,
            grade = map["grade"] as? String ?: "C",
            passed = map["passed"] as? Boolean ?: false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PublishedResult(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examName: String = "",
    val examDate: String = "",
    val academicSession: String = "2026-27",
    val classId: String = "",
    val className: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val subjectScores: List<Map<String, Any>> = emptyList(),
    val totalMaxMarks: Double = 0.0,
    val totalObtainedMarks: Double = 0.0,
    val overallPercentage: Double = 0.0,
    val grade: String = "C",
    val passed: Boolean = false,
    val publishedRemark: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedScores: List<SubjectScoreEntry>
        get() = subjectScores.map { SubjectScoreEntry.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class UploadedMedia(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "gallery",
    val classId: String = "",
    val imageBase64: String = "",
    val uploadedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AcademicSession(
    @DocumentId val id: String = "",
    val sessionName: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
