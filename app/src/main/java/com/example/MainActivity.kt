package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.EnglishStrings
import com.example.core.HindiStrings
import com.example.core.LocalAppStrings
import com.example.data.model.PortalRole
import com.example.data.model.SchoolClass
import com.example.data.model.StudentPublic
import com.example.data.repository.AuthRepository
import com.example.data.repository.ExamAndAdminRepository
import com.example.data.repository.SchoolPreferences
import com.example.data.repository.StudentAndFeeRepository
import com.example.data.repository.signOutGoogle
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolTopBanner
import com.example.ui.screens.AdminDashboardHub
import com.example.ui.screens.AdminModule
import com.example.ui.screens.ClassDetailScreen
import com.example.ui.screens.ClassStudentDirectoryScreen
import com.example.ui.screens.ClassesHomeDashboard
import com.example.ui.screens.GoogleAuthGateScreen
import com.example.ui.screens.ManageClassesAdminScreen
import com.example.ui.screens.ManageExamsAndMarksScreen
import com.example.ui.screens.ManageFeesScreen
import com.example.ui.screens.ManageLinksAndCodesScreen
import com.example.ui.screens.ManageStudentsScreen
import com.example.ui.screens.ManageSubjectsScreen
import com.example.ui.screens.ManageUsersAdminScreen
import com.example.ui.screens.PortalAuthScreen
import com.example.ui.screens.PublishedResultsBrowserScreen
import com.example.ui.screens.SchoolMediaAdminScreen
import com.example.ui.screens.SchoolSettingsAndSecurityScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudentDetailProfileScreen
import com.example.ui.screens.StudentParentPrivateHubScreen
import com.example.ui.theme.SchoolTheme
import com.example.ui.viewmodel.PortalSessionState
import com.example.ui.viewmodel.SchoolPortalViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            SchoolTheme(darkTheme = false) {
                AppNavigation()
            }
        }
    }
}

private enum class MainTab { CLASSES, RESULTS, FEES, PROFILE, ADMIN }

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (showSplash) {
        SplashScreen(onSplashFinished = { showSplash = false })
        return
    }

    val user = currentUser
    if (user == null) {
        GoogleAuthGateScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedSchoolRoot(
                currentUserId = uid,
                googleEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedSchoolRoot(
    currentUserId: String,
    googleEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SchoolPortalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SchoolPortalViewModel(
                    currentUserId = currentUserId,
                    authRepo = AuthRepository(db),
                    studentFeeRepo = StudentAndFeeRepository(db),
                    examAdminRepo = ExamAndAdminRepository(db),
                    prefs = SchoolPreferences(app)
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val settings by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val session by viewModel.portalSession.collectAsStateWithLifecycle()
    val isAdminEligible by viewModel.isGoogleAdminEligible.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val strings = if (language == AppLanguage.HI) HindiStrings else EnglishStrings

    CompositionLocalProvider(LocalAppStrings provides strings) {
        when (val s = session) {
            is PortalSessionState.Loading -> {
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { inner ->
                    Box(Modifier.fillMaxSize().padding(inner)) {
                        LoadingStateBox("Restoring Shree Abhimanyu School session...")
                    }
                }
            }
            is PortalSessionState.NeedsPortalAuth -> {
                PortalAuthScreen(
                    settings = settings,
                    googleEmail = googleEmail,
                    isAdminEligible = isAdminEligible,
                    hasConfiguredSecret = viewModel.hasConfiguredAdminSecret(),
                    isSubmitting = isSubmitting,
                    actionMessage = actionMessage,
                    actionError = actionError,
                    onDismissFeedback = viewModel::clearFeedback,
                    onLoginId = viewModel::loginPortalAccount,
                    onCreateId = viewModel::createPortalAccount,
                    onResetPassword = viewModel::resetPortalPassword,
                    onAdminLogin = viewModel::loginAsSuperAdmin,
                    onSwitchGoogleAccount = {
                        signOutGoogle(credentialManager, scope)
                    }
                )
            }
            is PortalSessionState.Authenticated -> {
                SchoolPortalWorkspace(
                    viewModel = viewModel,
                    session = s,
                    onFullLogout = {
                        viewModel.logoutPortalSessionOnly()
                        signOutGoogle(credentialManager, scope)
                    }
                )
            }
        }
    }
}

@Composable
private fun SchoolPortalWorkspace(
    viewModel: SchoolPortalViewModel,
    session: PortalSessionState.Authenticated,
    onFullLogout: () -> Unit
) {
    val strings = LocalAppStrings.current
    val settings by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val publicStudentsState by viewModel.publicStudentsState.collectAsStateWithLifecycle()
    val privateStudentsState by viewModel.privateStudentsState.collectAsStateWithLifecycle()
    val feeAccountsState by viewModel.feeAccountsState.collectAsStateWithLifecycle()
    val publishedResultsState by viewModel.publishedResultsState.collectAsStateWithLifecycle()
    val examinationsState by viewModel.examinationsState.collectAsStateWithLifecycle()
    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val classSubjectsState by viewModel.classSubjectsState.collectAsStateWithLifecycle()
    val uploadedMediaState by viewModel.uploadedMediaState.collectAsStateWithLifecycle()
    val academicSessionsState by viewModel.academicSessionsState.collectAsStateWithLifecycle()
    val adminFeeTransactionsState by viewModel.adminFeeTransactionsState.collectAsStateWithLifecycle()
    val adminFeeCategoriesState by viewModel.adminFeeCategoriesState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminLinksState by viewModel.adminLinksState.collectAsStateWithLifecycle()
    val adminCodesState by viewModel.adminVerificationCodesState.collectAsStateWithLifecycle()
    val adminLogsState by viewModel.adminLogsState.collectAsStateWithLifecycle()
    val selectedExamMarksState by viewModel.selectedExamMarksState.collectAsStateWithLifecycle()

    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val classes = (classesState as? UiState.Success)?.data ?: emptyList()
    val publicStudents = (publicStudentsState as? UiState.Success)?.data ?: emptyList()
    val privateStudents = (privateStudentsState as? UiState.Success)?.data ?: emptyList()
    val feeAccounts = (feeAccountsState as? UiState.Success)?.data ?: emptyList()
    val publishedResults = (publishedResultsState as? UiState.Success)?.data ?: emptyList()
    val examinations = (examinationsState as? UiState.Success)?.data ?: emptyList()
    val subjects = (subjectsState as? UiState.Success)?.data ?: emptyList()
    val classSubjects = (classSubjectsState as? UiState.Success)?.data ?: emptyList()
    val uploadedMedia = (uploadedMediaState as? UiState.Success)?.data ?: emptyList()
    val academicSessions = (academicSessionsState as? UiState.Success)?.data ?: emptyList()
    val feeTransactions = (adminFeeTransactionsState as? UiState.Success)?.data ?: emptyList()
    val feeCategories = (adminFeeCategoriesState as? UiState.Success)?.data ?: emptyList()
    val allUsers = (adminUsersState as? UiState.Success)?.data ?: emptyList()
    val allLinks = (adminLinksState as? UiState.Success)?.data ?: emptyList()
    val allCodes = (adminCodesState as? UiState.Success)?.data ?: emptyList()
    val allLogs = (adminLogsState as? UiState.Success)?.data ?: emptyList()
    val selectedExamMarks = (selectedExamMarksState as? UiState.Success)?.data ?: emptyList()

    val privateMap = remember(privateStudents) { privateStudents.associateBy { it.id } }
    val feeMap = remember(feeAccounts) { feeAccounts.associateBy { it.studentId } }

    var activeTab by rememberSaveable {
        mutableStateOf(if (session.isSuperAdmin) MainTab.ADMIN else MainTab.CLASSES)
    }
    var selectedClass by remember { mutableStateOf<SchoolClass?>(null) }
    var classSubMode by remember { mutableStateOf<String?>(null) } // "students" | "results"
    var selectedPublicStudent by remember { mutableStateOf<StudentPublic?>(null) }
    var activeAdminModule by remember { mutableStateOf(AdminModule.DASHBOARD) }

    val roleLabel = when {
        session.isSuperAdmin -> "SUPER ADMIN"
        session.activeRole == PortalRole.PARENT -> "PARENT"
        else -> "STUDENT"
    }

    val navItems = remember(session.isSuperAdmin) {
        if (session.isSuperAdmin) {
            listOf(
                Triple(MainTab.ADMIN, strings.adminPanelLabel, Icons.Default.AdminPanelSettings),
                Triple(MainTab.CLASSES, strings.classesTitle, Icons.Default.Class),
                Triple(MainTab.RESULTS, strings.resultsLabel, Icons.Default.Assessment)
            )
        } else {
            listOf(
                Triple(MainTab.CLASSES, strings.classesTitle, Icons.Default.Class),
                Triple(MainTab.RESULTS, strings.resultsLabel, Icons.Default.Assessment),
                Triple(MainTab.FEES, strings.feesLabel, Icons.Default.Payments),
                Triple(MainTab.PROFILE, strings.profileLabel, Icons.Default.Person)
            )
        }
    }

    val isCompact = LocalConfiguration.current.screenWidthDp < 600

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (isCompact) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    navItems.forEach { (tab, label, icon) ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = {
                                activeTab = tab
                                selectedClass = null
                                classSubMode = null
                                selectedPublicStudent = null
                                if (tab == MainTab.ADMIN) activeAdminModule = AdminModule.DASHBOARD
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!isCompact) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    navItems.forEach { (tab, label, icon) ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = {
                                activeTab = tab
                                selectedClass = null
                                classSubMode = null
                                selectedPublicStudent = null
                                if (tab == MainTab.ADMIN) activeAdminModule = AdminModule.DASHBOARD
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                SchoolTopBanner(
                    title = settings.shortName,
                    subtitle = settings.address,
                    logoBase64 = settings.logoBase64.ifBlank { null },
                    roleBadge = roleLabel,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onLogout = onFullLogout
                )
                FeedbackBanner(message = actionMessage, error = actionError, onDismiss = viewModel::clearFeedback)

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        MainTab.CLASSES -> {
                            when {
                                selectedPublicStudent != null -> {
                                    val pub = selectedPublicStudent!!
                                    StudentDetailProfileScreen(
                                        settings = settings,
                                        publicStudent = pub,
                                        privateStudent = privateMap[pub.id],
                                        feeAccount = feeMap[pub.id],
                                        publishedResults = publishedResults,
                                        onBack = { selectedPublicStudent = null }
                                    )
                                }
                                selectedClass != null && classSubMode == "students" -> {
                                    ClassStudentDirectoryScreen(
                                        schoolClass = selectedClass!!,
                                        publicStudents = publicStudents,
                                        authorizedPrivateMap = privateMap,
                                        onBack = { classSubMode = null },
                                        onSelectStudent = { selectedPublicStudent = it }
                                    )
                                }
                                selectedClass != null && classSubMode == "results" -> {
                                    PublishedResultsBrowserScreen(
                                        settings = settings,
                                        classes = classes,
                                        initialClassId = selectedClass!!.id,
                                        resultsState = publishedResultsState,
                                        onBack = { classSubMode = null }
                                    )
                                }
                                selectedClass != null -> {
                                    val cls = selectedClass!!
                                    ClassDetailScreen(
                                        schoolClass = cls,
                                        studentCount = publicStudents.count { it.classId == cls.id },
                                        publishedCount = publishedResults.count { it.classId == cls.id },
                                        onBack = { selectedClass = null },
                                        onOpenStudents = { classSubMode = "students" },
                                        onOpenResults = { classSubMode = "results" }
                                    )
                                }
                                else -> {
                                    ClassesHomeDashboard(
                                        settings = settings,
                                        classesState = classesState,
                                        publicStudentsState = publicStudentsState,
                                        publishedResultsState = publishedResultsState,
                                        activeRole = session.activeRole,
                                        userAccount = session.userAccount,
                                        linkedStudents = privateStudents,
                                        onSelectClass = { selectedClass = it; classSubMode = null },
                                        onSwitchChild = viewModel::switchActiveChild,
                                        onOpenPrivateProfile = { activeTab = MainTab.PROFILE },
                                        onOpenFees = { activeTab = MainTab.FEES }
                                    )
                                }
                            }
                        }
                        MainTab.RESULTS -> {
                            PublishedResultsBrowserScreen(
                                settings = settings,
                                classes = classes,
                                initialClassId = null,
                                resultsState = publishedResultsState
                            )
                        }
                        MainTab.FEES -> {
                            StudentParentPrivateHubScreen(
                                settings = settings,
                                userAccount = session.userAccount,
                                classes = classes,
                                linkedStudents = privateStudents,
                                feeAccounts = feeAccounts,
                                publishedResults = publishedResults,
                                isSubmitting = isSubmitting,
                                showFeesFirst = true,
                                onVerifyCode = viewModel::claimVerificationCode,
                                onSwitchChild = viewModel::switchActiveChild
                            )
                        }
                        MainTab.PROFILE -> {
                            StudentParentPrivateHubScreen(
                                settings = settings,
                                userAccount = session.userAccount,
                                classes = classes,
                                linkedStudents = privateStudents,
                                feeAccounts = feeAccounts,
                                publishedResults = publishedResults,
                                isSubmitting = isSubmitting,
                                showFeesFirst = false,
                                onVerifyCode = viewModel::claimVerificationCode,
                                onSwitchChild = viewModel::switchActiveChild
                            )
                        }
                        MainTab.ADMIN -> {
                            when (activeAdminModule) {
                                AdminModule.DASHBOARD -> AdminDashboardHub(
                                    classes = classes,
                                    students = privateStudents,
                                    feeAccounts = feeAccounts,
                                    examinations = examinations,
                                    publishedResults = publishedResults,
                                    users = allUsers,
                                    onOpenModule = { activeAdminModule = it }
                                )
                                AdminModule.CLASSES -> ManageClassesAdminScreen(
                                    classes = classes,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onUploadClassBanner = { clsId, clsName, b64 ->
                                        viewModel.saveUploadedMedia("$clsName Banner", "class_banner", clsId, b64)
                                    }
                                )
                                AdminModule.STUDENTS -> ManageStudentsScreen(
                                    classes = classes,
                                    students = privateStudents,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onSaveStudent = viewModel::saveStudent,
                                    onDeleteStudent = viewModel::deleteStudent,
                                    onGenerateCode = { stu -> viewModel.generateLinkingCode(stu, "any") }
                                )
                                AdminModule.FEES -> ManageFeesScreen(
                                    settings = settings,
                                    classes = classes,
                                    students = privateStudents,
                                    feeAccounts = feeAccounts,
                                    feeTransactions = feeTransactions,
                                    feeCategories = feeCategories,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onSaveCategory = viewModel::saveFeeCategory,
                                    onUpdateFeeStructure = viewModel::updateStudentFeeStructure,
                                    onRecordPayment = { stu, amt, date, method, txId, desc ->
                                        viewModel.recordFeeTransaction(stu, amt, date, method, txId, desc)
                                    },
                                    onEditTransaction = viewModel::editFeeTransaction
                                )
                                AdminModule.SUBJECTS -> ManageSubjectsScreen(
                                    classes = classes,
                                    subjects = subjects,
                                    classSubjects = classSubjects,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onSaveSubject = viewModel::saveSubject,
                                    onDeleteSubject = viewModel::deleteSubject,
                                    onAssignClassSubject = viewModel::assignClassSubject,
                                    onDeleteClassSubject = viewModel::deleteClassSubject
                                )
                                AdminModule.EXAMS, AdminModule.RESULTS -> ManageExamsAndMarksScreen(
                                    settings = settings,
                                    classes = classes,
                                    subjects = subjects,
                                    classSubjects = classSubjects,
                                    students = privateStudents,
                                    examinations = examinations,
                                    selectedExamMarks = selectedExamMarks,
                                    onSelectExamForMarks = viewModel::selectExamForMarks,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onSaveExam = viewModel::saveExamination,
                                    onDeleteExam = viewModel::deleteExamination,
                                    onPublishExam = viewModel::publishOrUnpublishExam,
                                    onSaveStudentMarks = viewModel::saveStudentMarks,
                                    onDeleteMark = viewModel::deleteStudentMark
                                )
                                AdminModule.LINKS -> ManageLinksAndCodesScreen(
                                    students = privateStudents,
                                    users = allUsers,
                                    links = allLinks,
                                    codes = allCodes,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onGenerateCode = viewModel::generateLinkingCode,
                                    onDirectLink = viewModel::adminDirectLink,
                                    onRevokeLink = viewModel::revokeLink
                                )
                                AdminModule.USERS -> ManageUsersAdminScreen(
                                    users = allUsers,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onUpdateStatus = viewModel::updateUserStatus
                                )
                                AdminModule.IMAGES -> SchoolMediaAdminScreen(
                                    mediaList = uploadedMedia,
                                    onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                    onUploadMedia = viewModel::saveUploadedMedia,
                                    onDeleteMedia = viewModel::deleteUploadedMedia
                                )
                                AdminModule.SETTINGS, AdminModule.SECURITY, AdminModule.BACKUP, AdminModule.LOGS, AdminModule.FUTURE ->
                                    SchoolSettingsAndSecurityScreen(
                                        mode = activeAdminModule,
                                        settings = settings,
                                        sessions = academicSessions,
                                        logs = allLogs,
                                        onBack = { activeAdminModule = AdminModule.DASHBOARD },
                                        onUpdateSettings = viewModel::updateSchoolSettings,
                                        onSaveSession = viewModel::saveAcademicSession,
                                        onChangeAdminPassword = viewModel::changeAdminPassword,
                                        onAuthorizeAdmin = viewModel::authorizeAdditionalAdmin,
                                        onExportBackup = viewModel::exportBackup
                                    )
                            }
                        }
                    }
                }
            }
        }
    }
}
