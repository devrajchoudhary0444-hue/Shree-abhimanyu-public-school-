package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.LocalAppStrings
import com.example.data.model.PortalRole
import com.example.data.model.SchoolCatalog
import com.example.data.model.SchoolSettings
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.onGoogleSignInClicked
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.SchoolLogoAvatar
import com.example.ui.components.ThoughtBannerCard
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PastelGreen
import com.example.ui.theme.PastelPurple
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SunnyYellow
import java.util.Locale

@Composable
fun GoogleAuthGateScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val strings = LocalAppStrings.current
    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PureWhite,
                            PastelPurple,
                            PastelYellow.copy(alpha = 0.75f),
                            PastelGreen.copy(alpha = 0.7f)
                        )
                    )
                )
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, OutlineSubtle)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(RoyalPurple, EmeraldGreen, SunnyYellow, CoralRed)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SchoolLogoAvatar(size = 84.dp)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = strings.schoolFullName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DeepPlum,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Didwana Road, Jayal, Rajasthan",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalPurple,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = MintSurface
                            ) {
                                Text(
                                    text = strings.directorLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF065F46),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Secure School Portal Authentication",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Sign in with your Google account first to establish encrypted cloud database access for Students, Parents, and School Administration.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (!authError.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = authError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    isLoading = true
                                    authError = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            authError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isLoading = false }
                                    )
                                },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_sign_in_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                ThoughtBannerCard(
                    thought = strings.thoughtOne,
                    attribution = "— ${strings.directorLabel}",
                    accentColor = SunnyYellow,
                    containerColor = PastelYellow
                )
            }
        }
    }
}

@Composable
fun PortalAuthScreen(
    settings: SchoolSettings,
    googleEmail: String,
    isAdminEligible: Boolean,
    hasConfiguredSecret: Boolean,
    isSubmitting: Boolean,
    actionMessage: String?,
    actionError: String?,
    onDismissFeedback: () -> Unit,
    onLoginId: (mobile: String, password: String) -> Unit,
    onCreateId: (
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        confirm: String,
        role: PortalRole,
        classId: String,
        admissionOrRoll: String,
        linkingCode: String
    ) -> Unit,
    onResetPassword: (mobile: String, email: String, newPassword: String) -> Unit,
    onAdminLogin: (loginId: String, password: String) -> Unit,
    onSwitchGoogleAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showForgotDialog by remember { mutableStateOf(false) }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Bright Pastel Header with 4-color top accent
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(PureWhite, PastelPurple, PastelYellow.copy(alpha = 0.65f))
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(RoyalPurple, EmeraldGreen, SunnyYellow, CoralRed)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SchoolLogoAvatar(logoBase64 = settings.logoBase64.ifBlank { null }, size = 58.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.schoolName,
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepPlum,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = settings.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalPurple,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MintSurface
                            ) {
                                Text(
                                    text = strings.directorLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF065F46),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (googleEmail.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Google: $googleEmail",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }
                    TextButton(
                        onClick = onSwitchGoogleAccount,
                        modifier = Modifier.testTag("switch_google_account_button")
                    ) {
                        Text("Switch", color = CoralRed, fontWeight = FontWeight.Bold)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(OutlineSubtle))
            }

            FeedbackBanner(message = actionMessage, error = actionError, onDismiss = onDismissFeedback)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(16.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(strings.loginIdTab) },
                            icon = { Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null) },
                            modifier = Modifier.testTag("tab_login_id")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(strings.createIdTab) },
                            icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                            modifier = Modifier.testTag("tab_create_id")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text(strings.adminLoginTab) },
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                            modifier = Modifier.testTag("tab_admin_login")
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    when (selectedTab) {
                        0 -> LoginIdForm(
                            isSubmitting = isSubmitting,
                            onLogin = onLoginId,
                            onForgotPassword = { showForgotDialog = true }
                        )
                        1 -> CreateIdForm(
                            defaultEmail = googleEmail,
                            isSubmitting = isSubmitting,
                            onCreateId = onCreateId
                        )
                        2 -> AdminLoginForm(
                            isAdminEligible = isAdminEligible,
                            hasConfiguredSecret = hasConfiguredSecret,
                            isSubmitting = isSubmitting,
                            onAdminLogin = onAdminLogin
                        )
                    }
                }
            }

            ThoughtBannerCard(
                thought = strings.thoughtTwo,
                attribution = "${strings.schoolShortName} • ${strings.directorLabel}",
                accentColor = EmeraldGreen,
                containerColor = PastelGreen,
                modifier = Modifier.widthIn(max = 560.dp).padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showForgotDialog = false },
            onSubmit = { mobile, email, nextPass ->
                onResetPassword(mobile, email, nextPass)
                showForgotDialog = false
            }
        )
    }
}

@Composable
private fun LoginIdForm(
    isSubmitting: Boolean,
    onLogin: (String, String) -> Unit,
    onForgotPassword: () -> Unit
) {
    var mobile by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Student & Parent Login",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it },
            label = { Text("Registered Mobile Number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("login_mobile_input")
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password"
                    )
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("login_password_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onForgotPassword, modifier = Modifier.testTag("forgot_password_button")) {
                Text("Forgot Password?")
            }
        }
        Button(
            onClick = { onLogin(mobile, password) },
            enabled = !isSubmitting && mobile.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("login_submit_button")
        ) {
            Text(if (isSubmitting) "Signing in..." else "Login to Portal")
        }
    }
}

@Composable
private fun CreateIdForm(
    defaultEmail: String,
    isSubmitting: Boolean,
    onCreateId: (String, String, String, String, String, PortalRole, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf(PortalRole.STUDENT) }
    var selectedClassId by remember { mutableStateOf(SchoolCatalog.DEFAULT_CLASSES.first().id) }
    var admissionOrRoll by remember { mutableStateOf("") }
    var linkingCode by remember { mutableStateOf("") }
    var classDropdownOpen by remember { mutableStateOf(false) }
    val selectedClassName = SchoolCatalog.DEFAULT_CLASSES.firstOrNull { it.id == selectedClassId }?.name ?: "LKG"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Create Student or Parent ID",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = role == PortalRole.STUDENT,
                onClick = { role = PortalRole.STUDENT },
                label = { Text("Student") },
                modifier = Modifier.testTag("role_student_chip")
            )
            FilterChip(
                selected = role == PortalRole.PARENT,
                onClick = { role = PortalRole.PARENT },
                label = { Text("Parent") },
                modifier = Modifier.testTag("role_parent_chip")
            )
        }
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_fullname_input")
        )
        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it },
            label = { Text("Mobile Number (10 digits)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_mobile_input")
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email Address") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_email_input")
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedClassName,
                onValueChange = {},
                readOnly = true,
                label = { Text(if (role == PortalRole.PARENT) "Child's Class" else "Class") },
                modifier = Modifier.fillMaxWidth()
            )
            Box(modifier = Modifier.matchParentSize().clickable { classDropdownOpen = true })
            DropdownMenu(expanded = classDropdownOpen, onDismissRequest = { classDropdownOpen = false }) {
                SchoolCatalog.DEFAULT_CLASSES.forEach { cls ->
                    DropdownMenuItem(
                        text = { Text(cls.name) },
                        onClick = {
                            selectedClassId = cls.id
                            classDropdownOpen = false
                        }
                    )
                }
            }
        }
        OutlinedTextField(
            value = admissionOrRoll,
            onValueChange = { admissionOrRoll = it },
            label = { Text(if (role == PortalRole.PARENT) "Child's Admission ID or Roll No" else "Admission ID or Roll No") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_admission_input")
        )
        OutlinedTextField(
            value = linkingCode,
            onValueChange = { linkingCode = it.uppercase(Locale.US) },
            label = { Text("One-Time School Linking Code (Optional now)") },
            supportingText = { Text("Issued by School Admin to auto-verify private student/fee access") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_linking_code_input")
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password (min 6 chars)") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password"
                    )
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_password_input")
        )
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_confirm_password_input")
        )
        Button(
            onClick = {
                onCreateId(
                    fullName, mobile, email, password, confirmPassword,
                    role, selectedClassId, admissionOrRoll, linkingCode
                )
            },
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_id_submit_button")
        ) {
            Text(if (isSubmitting) "Creating ID..." else "Create ID & Register")
        }
    }
}

@Composable
private fun AdminLoginForm(
    isAdminEligible: Boolean,
    hasConfiguredSecret: Boolean,
    isSubmitting: Boolean,
    onAdminLogin: (String, String) -> Unit
) {
    var loginId by remember { mutableStateOf(SchoolCatalog.ADMIN_LOGIN_ID) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Super Admin Access",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        ) {
            Text(
                text = when {
                    hasConfiguredSecret -> "Enter the Super Admin Login ID and Password. Any Google account can access the Admin Panel with the valid Admin password."
                    isAdminEligible -> "Enter your Super Admin Login ID and Admin Password (or set an initial 8+ char Admin password if setting up for the first time)."
                    else -> "Enter the Super Admin Login ID and Admin Password. You can sign in to the Admin Panel from any Google account using the correct Admin password."
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
        OutlinedTextField(
            value = loginId,
            onValueChange = { loginId = it },
            label = { Text("Admin Login ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_login_id_input")
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Admin Password") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password"
                    )
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
        )
        Button(
            onClick = { onAdminLogin(loginId, password) },
            enabled = !isSubmitting && loginId.isNotBlank() && password.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_login_submit_button")
        ) {
            Text(if (isSubmitting) "Verifying Admin..." else "Enter Super Admin Panel")
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Portal Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Verify your registered mobile number and email address to set a new password.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Registered Mobile") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Registered Email") }, singleLine = true)
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = { Text("New Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(mobile, email, newPass) },
                enabled = !isSubmitting && mobile.isNotBlank() && email.isNotBlank() && newPass.length >= 6
            ) { Text("Reset Password") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
