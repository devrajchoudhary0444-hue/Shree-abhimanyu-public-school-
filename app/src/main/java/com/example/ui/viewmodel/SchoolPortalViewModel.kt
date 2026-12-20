package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.toReadableFirestoreMessage
import com.example.data.model.AcademicSession
import com.example.data.model.ActivityLog
import com.example.data.model.ClassSubject
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.Examination
import com.example.data.model.FeeAccount
import com.example.data.model.FeeCategory
import com.example.data.model.FeeTransaction
import com.example.data.model.FeeTransactionEntry
import com.example.data.model.PortalRole
import com.example.data.model.PublishedResult
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StudentMark
import com.example.data.model.StudentParentLink
import com.example.data.model.StudentPrivate
import com.example.data.model.StudentPublic
import com.example.data.model.SubjectItem
import com.example.data.model.UploadedMedia
import com.example.data.model.UserAccount
import com.example.data.model.VerificationCode
import com.example.data.repository.AuthRepository
import com.example.data.repository.ExamAndAdminRepository
import com.example.data.repository.SchoolPreferences
import com.example.data.repository.StudentAndFeeRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface PortalSessionState {
    data object Loading : PortalSessionState
    data object NeedsPortalAuth : PortalSessionState
    data class Authenticated(
        val activeRole: PortalRole,
        val userAccount: UserAccount?,
        val isSuperAdmin: Boolean
    ) : PortalSessionState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolPortalViewModel(
    private val currentUserId: String,
    private val authRepo: AuthRepository,
    private val studentFeeRepo: StudentAndFeeRepository,
    private val examAdminRepo: ExamAndAdminRepository,
    private val prefs: SchoolPreferences
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Failed to observe $label", root)
                emit(UiState.Error(root.toReadableFirestoreMessage("Failed to load $label")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _isGoogleAdminEligible = MutableStateFlow(authRepo.isBootstrappedOwner())
    val isGoogleAdminEligible: StateFlow<Boolean> = _isGoogleAdminEligible.asStateFlow()

    private val _isCheckingAdmin = MutableStateFlow(!authRepo.isBootstrappedOwner())

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val language: StateFlow<AppLanguage> = prefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppLanguage.EN)

    val schoolSettings: StateFlow<SchoolSettings> = examAdminRepo.observeSchoolSettings()
        .catch { e ->
            val fs = generateSequence<Throwable>(e) { it.cause }.firstOrNull { it is FirebaseFirestoreException }
            if (fs == null && e is CancellationException) throw e
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SchoolSettings())

    val userAccount: StateFlow<UserAccount?> = authRepo.observeUserAccount(currentUserId)
        .catch { e ->
            val fs = generateSequence<Throwable>(e) { it.cause }.firstOrNull { it is FirebaseFirestoreException }
            if (fs == null && e is CancellationException) throw e
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val portalSession: StateFlow<PortalSessionState> = combine(
        userAccount,
        prefs.adminSessionFlow,
        prefs.portalLoggedOutFlow,
        _isGoogleAdminEligible,
        _isCheckingAdmin
    ) { account, adminActive, loggedOut, adminEligible, checkingAdmin ->
        when {
            adminActive && adminEligible -> PortalSessionState.Authenticated(
                activeRole = PortalRole.ADMIN,
                userAccount = account,
                isSuperAdmin = true
            )
            adminActive && checkingAdmin -> PortalSessionState.Loading
            loggedOut -> PortalSessionState.NeedsPortalAuth
            account != null && account.accountStatus == "active" -> PortalSessionState.Authenticated(
                activeRole = account.parsedRole,
                userAccount = account,
                isSuperAdmin = false
            )
            else -> PortalSessionState.NeedsPortalAuth
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PortalSessionState.Loading)

    private val isAdminActiveFlow: Flow<Boolean> = portalSession.map {
        it is PortalSessionState.Authenticated && it.isSuperAdmin
    }

    val classesState: StateFlow<UiState<List<SchoolClass>>> =
        studentFeeRepo.observeClasses().asUiState("classes")

    val publicStudentsState: StateFlow<UiState<List<StudentPublic>>> =
        studentFeeRepo.observePublicStudents().asUiState("students")

    val publishedResultsState: StateFlow<UiState<List<PublishedResult>>> =
        examAdminRepo.observePublishedResults().asUiState("published results")

    val subjectsState: StateFlow<UiState<List<SubjectItem>>> =
        examAdminRepo.observeSubjects().asUiState("subjects")

    val classSubjectsState: StateFlow<UiState<List<ClassSubject>>> =
        examAdminRepo.observeClassSubjects().asUiState("class subjects")

    val uploadedMediaState: StateFlow<UiState<List<UploadedMedia>>> =
        examAdminRepo.observeUploadedMedia().asUiState("school media")

    val academicSessionsState: StateFlow<UiState<List<AcademicSession>>> =
        examAdminRepo.observeAcademicSessions().asUiState("academic sessions")

    val examinationsState: StateFlow<UiState<List<Examination>>> = isAdminActiveFlow
        .flatMapLatest { isAdmin -> examAdminRepo.observeExaminations(isAdmin) }
        .asUiState("examinations")

    // Role-scoped private students & fee accounts
    val privateStudentsState: StateFlow<UiState<List<StudentPrivate>>> = portalSession
        .flatMapLatest { session ->
            when (session) {
                is PortalSessionState.Authenticated -> when {
                    session.isSuperAdmin -> studentFeeRepo.observeAllPrivateStudents()
                    session.activeRole == PortalRole.STUDENT -> studentFeeRepo.observeStudentOwnRecord(currentUserId)
                    session.activeRole == PortalRole.PARENT -> studentFeeRepo.observeParentChildrenRecords(currentUserId)
                    else -> flowOf(emptyList())
                }
                else -> flowOf(emptyList())
            }
        }
        .asUiState("private student records")

    val feeAccountsState: StateFlow<UiState<List<FeeAccount>>> = portalSession
        .flatMapLatest { session ->
            when (session) {
                is PortalSessionState.Authenticated -> when {
                    session.isSuperAdmin -> studentFeeRepo.observeAllFeeAccounts()
                    session.activeRole == PortalRole.STUDENT -> studentFeeRepo.observeStudentFeeAccounts(currentUserId)
                    session.activeRole == PortalRole.PARENT -> studentFeeRepo.observeParentFeeAccounts(currentUserId)
                    else -> flowOf(emptyList())
                }
                else -> flowOf(emptyList())
            }
        }
        .asUiState("fee accounts")

    // Admin-only reactive streams (never subscribed by non-admin)
    val adminFeeTransactionsState: StateFlow<UiState<List<FeeTransaction>>> = isAdminActiveFlow
        .flatMapLatest { if (it) studentFeeRepo.observeAllFeeTransactions() else flowOf(emptyList()) }
        .asUiState("fee transactions")

    val adminFeeCategoriesState: StateFlow<UiState<List<FeeCategory>>> = isAdminActiveFlow
        .flatMapLatest { if (it) studentFeeRepo.observeFeeCategories() else flowOf(emptyList()) }
        .asUiState("fee categories")

    val adminUsersState: StateFlow<UiState<List<UserAccount>>> = isAdminActiveFlow
        .flatMapLatest { if (it) examAdminRepo.observeAllUsers() else flowOf(emptyList()) }
        .asUiState("registered users")

    val adminLinksState: StateFlow<UiState<List<StudentParentLink>>> = isAdminActiveFlow
        .flatMapLatest { if (it) examAdminRepo.observeAllLinks() else flowOf(emptyList()) }
        .asUiState("student-parent links")

    val adminVerificationCodesState: StateFlow<UiState<List<VerificationCode>>> = isAdminActiveFlow
        .flatMapLatest { if (it) examAdminRepo.observeVerificationCodes() else flowOf(emptyList()) }
        .asUiState("verification codes")

    val adminLogsState: StateFlow<UiState<List<ActivityLog>>> = isAdminActiveFlow
        .flatMapLatest { if (it) examAdminRepo.observeActivityLogs() else flowOf(emptyList()) }
        .asUiState("activity logs")

    private val _selectedExamId = MutableStateFlow("")
    val selectedExamMarksState: StateFlow<UiState<List<StudentMark>>> = combine(
        isAdminActiveFlow,
        _selectedExamId
    ) { isAdmin, examId -> isAdmin to examId }
        .flatMapLatest { (isAdmin, examId) ->
            if (isAdmin && examId.isNotBlank()) examAdminRepo.observeMarksForExam(examId)
            else flowOf(emptyList())
        }
        .asUiState("exam marks")

    init {
        viewModelScope.launch {
            _isGoogleAdminEligible.value = authRepo.checkIsAdmin()
            _isCheckingAdmin.value = false
            if (_isGoogleAdminEligible.value) {
                authRepo.ensureSeedSchoolData(currentUserId)
            }
        }
    }

    fun clearFeedback() {
        _actionMessage.value = null
        _actionError.value = null
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
            prefs.setLanguage(next)
        }
    }

    fun selectExamForMarks(examId: String) {
        _selectedExamId.value = examId
    }

    fun hasConfiguredAdminSecret(): Boolean = authRepo.hasConfiguredInitialAdminSecret()

    private fun <T> runAction(
        successMsg: (T) -> String? = { null },
        block: suspend () -> Result<T>
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionError.value = null
            _actionMessage.value = null
            val res = block()
            _isSubmitting.value = false
            res.onSuccess { value ->
                successMsg(value)?.let { _actionMessage.value = it }
            }.onFailure { err ->
                _actionError.value = err.toReadableFirestoreMessage("Operation failed")
            }
        }
    }

    fun createPortalAccount(
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        confirmPassword: String,
        role: PortalRole,
        classId: String,
        admissionOrRoll: String,
        linkingCode: String
    ) {
        if (password != confirmPassword) {
            _actionError.value = "Password and Confirm Password do not match."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionError.value = null
            _actionMessage.value = null
            val res = authRepo.createPortalAccount(fullName, mobile, email, password, role, classId, admissionOrRoll)
            res.onSuccess { created ->
                prefs.setAdminSessionActive(false)
                prefs.setPortalLoggedOut(false)
                if (linkingCode.isNotBlank()) {
                    val claim = authRepo.claimVerificationCode(linkingCode, classId, admissionOrRoll, created)
                    claim.onSuccess { studentName ->
                        _actionMessage.value = "Registration & verification succeeded! Linked to $studentName."
                    }.onFailure { err ->
                        _actionMessage.value = "ID created! Verification pending: ${err.message}. You can verify from your dashboard."
                    }
                } else {
                    _actionMessage.value = "Account created! Enter your School Linking Code on the dashboard to unlock private student & fee records."
                }
            }.onFailure { err ->
                _actionError.value = err.toReadableFirestoreMessage("Registration failed")
            }
            _isSubmitting.value = false
        }
    }

    fun loginPortalAccount(mobile: String, password: String) {
        runAction(successMsg = { "Welcome back, ${it.fullName}!" }) {
            val res = authRepo.loginPortalAccount(mobile, password)
            if (res.isSuccess) {
                prefs.setAdminSessionActive(false)
                prefs.setPortalLoggedOut(false)
            }
            res
        }
    }

    fun resetPortalPassword(mobile: String, email: String, newPassword: String) {
        runAction(successMsg = { "Password reset successfully. You can now sign in." }) {
            authRepo.resetPortalPassword(mobile, email, newPassword)
        }
    }

    fun loginAsSuperAdmin(loginId: String, password: String) {
        runAction(successMsg = { "Super Admin authenticated." }) {
            val res = authRepo.bootstrapOrVerifyAdminLogin(loginId, password)
            if (res.isSuccess) {
                _isGoogleAdminEligible.value = true
                _isCheckingAdmin.value = false
                prefs.setAdminSessionActive(true)
                prefs.setPortalLoggedOut(false)
            }
            res
        }
    }

    fun logoutPortalSessionOnly() {
        viewModelScope.launch {
            prefs.setAdminSessionActive(false)
            prefs.setPortalLoggedOut(true)
        }
    }

    fun claimVerificationCode(code: String, classId: String, admissionOrRoll: String) {
        val account = userAccount.value ?: run {
            _actionError.value = "Create a Student or Parent ID first."
            return
        }
        runAction(successMsg = { "Verified and linked to $it!" }) {
            authRepo.claimVerificationCode(code, classId, admissionOrRoll, account)
        }
    }

    fun switchActiveChild(studentId: String) {
        runAction { authRepo.switchActiveChild(studentId) }
    }

    fun saveStudent(student: StudentPrivate) {
        runAction(successMsg = { "Student record saved." }) { studentFeeRepo.saveStudent(student) }
    }

    fun deleteStudent(student: StudentPrivate) {
        runAction(successMsg = { "Student record deleted." }) { studentFeeRepo.deleteStudent(student) }
    }

    fun saveFeeCategory(category: FeeCategory) {
        runAction(successMsg = { "Class fee template saved." }) { studentFeeRepo.saveFeeCategory(category) }
    }

    fun updateStudentFeeStructure(
        student: StudentPrivate,
        admission: Double,
        tuition: Double,
        exam: Double,
        books: Double,
        transport: Double,
        other: Double,
        discount: Double
    ) {
        runAction(successMsg = { "Fee structure updated." }) {
            studentFeeRepo.updateStudentFeeStructure(student, admission, tuition, exam, books, transport, other, discount)
        }
    }

    fun recordFeeTransaction(
        student: StudentPrivate,
        amountPaid: Double,
        paymentDate: String,
        paymentMethod: String,
        transactionId: String,
        description: String,
        onReceiptCreated: (FeeTransactionEntry) -> Unit = {}
    ) {
        runAction(successMsg = { entry ->
            onReceiptCreated(entry)
            "Fee receipt ${entry.receiptNumber} recorded."
        }) {
            studentFeeRepo.recordFeeTransaction(student, amountPaid, paymentDate, paymentMethod, transactionId, description)
        }
    }

    fun editFeeTransaction(
        tx: FeeTransaction,
        amount: Double,
        date: String,
        method: String,
        ref: String,
        desc: String
    ) {
        runAction(successMsg = { "Fee transaction updated." }) {
            studentFeeRepo.editFeeTransaction(tx, amount, date, method, ref, desc)
        }
    }

    fun saveSubject(subject: SubjectItem) {
        runAction(successMsg = { "Subject saved." }) { examAdminRepo.saveSubject(subject) }
    }

    fun deleteSubject(subjectId: String) {
        runAction(successMsg = { "Subject deleted." }) { examAdminRepo.deleteSubject(subjectId) }
    }

    fun assignClassSubject(classId: String, className: String, subject: SubjectItem, maxMarks: Long, passingMarks: Long) {
        runAction(successMsg = { "Assigned ${subject.subjectName} to $className." }) {
            examAdminRepo.assignClassSubject(classId, className, subject, maxMarks, passingMarks)
        }
    }

    fun deleteClassSubject(id: String) {
        runAction(successMsg = { "Subject removed from class." }) { examAdminRepo.deleteClassSubject(id) }
    }

    fun saveExamination(exam: Examination, subjects: List<ExamSubjectConfig>) {
        runAction(successMsg = { "Examination saved." }) { examAdminRepo.saveExamination(exam, subjects) }
    }

    fun deleteExamination(examId: String) {
        runAction(successMsg = { "Examination deleted." }) { examAdminRepo.deleteExamination(examId) }
    }

    fun saveStudentMarks(
        exam: Examination,
        student: StudentPrivate,
        subjectObtainedMap: Map<String, Double>,
        teacherRemarks: String,
        improvementSuggestions: String,
        confidentialNotes: String,
        publishRemarks: Boolean
    ) {
        runAction(successMsg = { "Marks saved for ${student.studentName}." }) {
            examAdminRepo.saveStudentMarksAndRemarks(
                exam, student.id, student.studentName, student.rollNumber,
                subjectObtainedMap, teacherRemarks, improvementSuggestions, confidentialNotes, publishRemarks
            )
        }
    }

    fun deleteStudentMark(markId: String) {
        runAction(successMsg = { "Mark entry deleted." }) { examAdminRepo.deleteStudentMark(markId) }
    }

    fun publishOrUnpublishExam(exam: Examination, publish: Boolean) {
        runAction(successMsg = { count ->
            if (publish) "Published results for $count students." else "Results unpublished."
        }) {
            examAdminRepo.publishOrUnpublishExam(exam, publish)
        }
    }

    fun generateLinkingCode(student: StudentPrivate, targetRole: String) {
        runAction(successMsg = { code -> "One-Time Linking Code for ${student.studentName}: $code" }) {
            examAdminRepo.generateVerificationCodeForStudent(student, targetRole)
        }
    }

    fun adminDirectLink(user: UserAccount, student: StudentPrivate) {
        runAction(successMsg = { "Linked ${user.fullName} to ${student.studentName}." }) {
            examAdminRepo.adminDirectLinkUser(user, student)
        }
    }

    fun revokeLink(link: StudentParentLink) {
        runAction(successMsg = { "Link revoked." }) { examAdminRepo.revokeStudentParentLink(link) }
    }

    fun updateUserStatus(userId: String, status: String) {
        runAction(successMsg = { "Account status updated to $status." }) {
            examAdminRepo.updateUserStatus(userId, status)
        }
    }

    fun updateSchoolSettings(name: String, shortName: String, address: String, session: String) {
        runAction(successMsg = { "School settings saved." }) {
            examAdminRepo.updateSchoolSettings(name, shortName, address, session)
        }
    }

    fun saveUploadedMedia(title: String, category: String, classId: String, base64: String) {
        runAction(successMsg = { "Media uploaded and applied." }) {
            examAdminRepo.saveUploadedMedia(title, category, classId, base64)
        }
    }

    fun deleteUploadedMedia(mediaId: String) {
        runAction(successMsg = { "Media removed." }) { examAdminRepo.deleteUploadedMedia(mediaId) }
    }

    fun saveAcademicSession(name: String, start: String, end: String, active: Boolean) {
        runAction(successMsg = { "Academic session saved." }) {
            examAdminRepo.saveAcademicSession(name, start, end, active)
        }
    }

    fun changeAdminPassword(current: String, next: String) {
        runAction(successMsg = { "Admin password updated securely." }) {
            authRepo.changeAdminPassword(current, next)
        }
    }

    fun authorizeAdditionalAdmin(uid: String, email: String) {
        runAction(successMsg = { "Admin UID authorized." }) {
            authRepo.authorizeAdditionalAdmin(uid, email)
        }
    }

    fun exportBackup(onReady: (String) -> Unit) {
        runAction(successMsg = { json ->
            onReady(json)
            "Backup JSON exported (${json.length} chars)."
        }) {
            examAdminRepo.exportBackupSnapshotJson()
        }
    }

    private companion object {
        const val TAG = "SchoolPortalVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
