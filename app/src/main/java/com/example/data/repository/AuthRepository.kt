package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.BuildConfig
import com.example.R
import com.example.core.AttemptRateLimiter
import com.example.core.OperationType
import com.example.core.SecurityCrypto
import com.example.core.handleFirestoreError
import com.example.data.model.AdminAccount
import com.example.data.model.PortalRole
import com.example.data.model.SchoolCatalog
import com.example.data.model.UserAccount
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

class AuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val loginLimiter = AttemptRateLimiter(maxAttempts = 5, lockoutDurationMs = 60_000L)
    private val verifyLimiter = AttemptRateLimiter(maxAttempts = 5, lockoutDurationMs = 60_000L)

    fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google first.")

    fun isBootstrappedOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && (
            user.email.equals("devrajchoudhary0444@gmail.com", ignoreCase = true) ||
            user.email.equals("devrajchowdhary044@gmail.com", ignoreCase = true)
        )
    }

    suspend fun checkIsAdmin(): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        if (isBootstrappedOwner()) return true
        return try {
            val doc = db.collection("admins").document(uid).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> {
        val path = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun createPortalAccount(
        fullName: String,
        mobileNumber: String,
        emailAddress: String,
        password: String,
        role: PortalRole,
        requestedClassId: String,
        requestedAdmissionOrRoll: String
    ): Result<UserAccount> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(role == PortalRole.STUDENT || role == PortalRole.PARENT) {
                "Public registration only permits Student or Parent accounts."
            }
            val cleanName = fullName.trim()
            require(cleanName.length in 2..120) { "Full name must be 2 to 120 characters." }
            val normalizedMobile = SecurityCrypto.normalizeMobile(mobileNumber)
            require(SecurityCrypto.isValidMobile(normalizedMobile)) { "Enter a valid 10-digit mobile number." }
            val cleanEmail = emailAddress.trim().lowercase()
            require(SecurityCrypto.isValidEmail(cleanEmail)) { "Enter a valid email address." }
            require(password.length >= 6) { "Password must be at least 6 characters." }

            val mobileLookupId = "mobile_$normalizedMobile"
            val emailLookupId = "email_${SecurityCrypto.normalizeEmailKey(cleanEmail)}"

            val mobileLookup = db.collection("user_lookups").document(mobileLookupId).get().await()
            if (mobileLookup.exists() && mobileLookup.getString("ownerUid") != uid) {
                return Result.failure(IllegalStateException("This mobile number is already registered to another ID."))
            }
            val emailLookup = db.collection("user_lookups").document(emailLookupId).get().await()
            if (emailLookup.exists() && emailLookup.getString("ownerUid") != uid) {
                return Result.failure(IllegalStateException("This email address is already registered to another ID."))
            }

            val salt = SecurityCrypto.generateSalt()
            val hash = SecurityCrypto.hashPassword(password, salt)

            val batch = db.batch()
            val userPayload = mapOf(
                "userId" to uid,
                "fullName" to cleanName,
                "mobileNumber" to normalizedMobile,
                "emailAddress" to cleanEmail,
                "passwordHash" to hash,
                "passwordSalt" to salt,
                "role" to role.wire,
                "accountStatus" to "active",
                "verificationStatus" to "unverified",
                "requestedClassId" to requestedClassId,
                "requestedAdmissionOrRoll" to requestedAdmissionOrRoll.trim(),
                "linkedStudentIds" to emptyList<String>(),
                "activeChildStudentId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(db.collection("users").document(uid), userPayload)
            if (!mobileLookup.exists()) {
                batch.set(
                    db.collection("user_lookups").document(mobileLookupId),
                    mapOf(
                        "ownerUid" to uid,
                        "lookupType" to "mobile",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (!emailLookup.exists()) {
                batch.set(
                    db.collection("user_lookups").document(emailLookupId),
                    mapOf(
                        "ownerUid" to uid,
                        "lookupType" to "email",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            val created = db.collection("users").document(uid).get().await()
                .toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserAccount(id = uid, userId = uid, fullName = cleanName, mobileNumber = normalizedMobile, emailAddress = cleanEmail, role = role.wire)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun loginPortalAccount(mobileNumber: String, password: String): Result<UserAccount> {
        loginLimiter.checkAllowed().onFailure { return Result.failure(it) }
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val normalizedMobile = SecurityCrypto.normalizeMobile(mobileNumber)
            val snap = db.collection("users").document(uid).get().await()
            val account = snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("No portal ID found for this Google account. Use CREATE ID first."))
            if (account.accountStatus != "active") {
                return Result.failure(IllegalStateException("This account is currently ${account.accountStatus}. Contact the school office."))
            }
            if (account.mobileNumber != normalizedMobile ||
                !SecurityCrypto.verifyPassword(password, account.passwordSalt, account.passwordHash)
            ) {
                loginLimiter.recordFailure()
                return Result.failure(IllegalArgumentException("Invalid mobile number or password."))
            }
            loginLimiter.reset()
            Result.success(account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun resetPortalPassword(mobileNumber: String, emailAddress: String, newPassword: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(newPassword.length >= 6) { "New password must be at least 6 characters." }
            val snap = db.collection("users").document(uid).get().await()
            val account = snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("No portal ID found for this account."))
            val normalizedMobile = SecurityCrypto.normalizeMobile(mobileNumber)
            val normalizedEmail = emailAddress.trim().lowercase()
            if (account.mobileNumber != normalizedMobile || account.emailAddress.lowercase() != normalizedEmail) {
                return Result.failure(IllegalArgumentException("Mobile number and email do not match our records."))
            }
            val newSalt = SecurityCrypto.generateSalt()
            val newHash = SecurityCrypto.hashPassword(newPassword, newSalt)
            db.collection("users").document(uid).update(
                mapOf(
                    "passwordHash" to newHash,
                    "passwordSalt" to newSalt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimVerificationCode(
        codeRaw: String,
        classId: String,
        admissionOrRoll: String,
        userAccount: UserAccount
    ): Result<String> {
        verifyLimiter.checkAllowed().onFailure { return Result.failure(it) }
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = codeRaw.trim().uppercase()
        return try {
            require(code.matches(Regex("^[A-Z0-9_\\-]{4,40}$"))) { "Enter a valid linking code (e.g. SAP-XXXXXX)." }
            val codeRef = db.collection("verification_codes").document(code)
            val codeSnap = try {
                codeRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    verifyLimiter.recordFailure()
                    return Result.failure(IllegalStateException("This linking code is invalid or has already been claimed by another user."))
                }
                handleFirestoreError(e, OperationType.GET, "verification_codes/$code")
                return Result.failure(e)
            }
            if (!codeSnap.exists()) {
                verifyLimiter.recordFailure()
                return Result.failure(
                    IllegalArgumentException(
                        "Linking code '$code' not found. Enter the One-Time Linking Code (e.g. SAP-7K9M2P) generated by the School Admin."
                    )
                )
            }
            val used = codeSnap.getBoolean("used") ?: true
            if (used) {
                verifyLimiter.recordFailure()
                return Result.failure(IllegalStateException("This linking code has already been used."))
            }
            val studentId = codeSnap.getString("studentId") ?: ""
            val studentName = codeSnap.getString("studentName") ?: ""
            val codeClassId = codeSnap.getString("classId") ?: ""
            val codeAdmission = codeSnap.getString("admissionNumber") ?: ""
            val codeRoll = codeSnap.getString("rollNumber") ?: ""
            val targetRole = codeSnap.getString("targetRole") ?: "any"

            if (classId.isNotBlank() && codeClassId != classId) {
                verifyLimiter.recordFailure()
                return Result.failure(IllegalArgumentException("Selected class does not match this student record."))
            }
            val cleanInput = admissionOrRoll.trim()
            if (cleanInput.isNotBlank() && !cleanInput.equals(codeAdmission, ignoreCase = true) && !cleanInput.equals(codeRoll, ignoreCase = true)) {
                verifyLimiter.recordFailure()
                return Result.failure(IllegalArgumentException("Admission ID or Roll Number does not match this linking code."))
            }
            if (targetRole != "any" && targetRole != userAccount.role) {
                verifyLimiter.recordFailure()
                return Result.failure(IllegalArgumentException("This linking code is issued for a $targetRole account."))
            }

            // Read className safely from students_public
            val pubSnap = db.collection("students_public").document(studentId).get().await()
            val className = pubSnap.getString("className") ?: codeClassId

            // Check existing links for atomic update
            val updatedLinks = (userAccount.linkedStudentIds + studentId).distinct()
            val linkDocId = "${uid}_$studentId"

            val batch = db.batch()
            batch.update(
                codeRef,
                mapOf(
                    "used" to true,
                    "usedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("student_parent_links").document(linkDocId),
                mapOf(
                    "userId" to uid,
                    "studentId" to studentId,
                    "studentName" to studentName,
                    "classId" to codeClassId,
                    "className" to className,
                    "admissionNumber" to codeAdmission,
                    "rollNumber" to codeRoll,
                    "linkRole" to userAccount.role,
                    "verificationCode" to code,
                    "linkStatus" to "verified",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "verificationStatus" to "verified",
                    "linkedStudentIds" to updatedLinks,
                    "activeChildStudentId" to studentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (userAccount.role == PortalRole.STUDENT.wire) {
                batch.update(
                    db.collection("students").document(studentId),
                    mapOf(
                        "authorizedStudentUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("fee_accounts").document(studentId),
                    mapOf(
                        "authorizedStudentUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    db.collection("students").document(studentId),
                    mapOf(
                        "authorizedParentUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("fee_accounts").document(studentId),
                    mapOf(
                        "authorizedParentUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            verifyLimiter.reset()
            Result.success(studentName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "verification_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun switchActiveChild(studentId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "activeChildStudentId" to studentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun getAdminAccountStatus(): Result<AdminAccount?> {
        return try {
            requireUserId()
            val snap = db.collection("admin_accounts").document("super_admin").get().await()
            Result.success(snap.toObject(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admin_accounts/super_admin")
            Result.failure(e)
        }
    }

    fun hasConfiguredInitialAdminSecret(): Boolean {
        val secret = BuildConfig.INITIAL_ADMIN_PASSCODE
        return secret.isNotBlank() && secret != "SET_IN_AI_STUDIO_SECRETS"
    }

    suspend fun bootstrapOrVerifyAdminLogin(loginId: String, password: String): Result<Unit> {
        loginLimiter.checkAllowed().onFailure { return Result.failure(it) }
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            if (!loginId.trim().equals(SchoolCatalog.ADMIN_LOGIN_ID, ignoreCase = true)) {
                loginLimiter.recordFailure()
                return Result.failure(IllegalArgumentException("Invalid Admin Login ID."))
            }

            val adminRef = db.collection("admin_accounts").document("super_admin")
            val existing = adminRef.get().await().toObject(AdminAccount::class.java)
            if (existing == null) {
                val configuredSecret = BuildConfig.INITIAL_ADMIN_PASSCODE
                if (hasConfiguredInitialAdminSecret() && password != configuredSecret) {
                    loginLimiter.recordFailure()
                    return Result.failure(IllegalArgumentException("Initial Admin password does not match configured deployment secret."))
                }
                require(password.length >= 8) { "Admin password must be at least 8 characters." }
                val salt = SecurityCrypto.generateSalt()
                val hash = SecurityCrypto.hashPassword(password, salt)
                val batch = db.batch()
                batch.set(
                    adminRef,
                    mapOf(
                        "loginId" to SchoolCatalog.ADMIN_LOGIN_ID,
                        "passwordHash" to hash,
                        "passwordSalt" to salt,
                        "ownerUid" to uid,
                        "ownerEmail" to (auth.currentUser?.email ?: ""),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("admins").document(uid),
                    mapOf(
                        "uid" to uid,
                        "email" to (auth.currentUser?.email ?: ""),
                        "proofHash" to hash,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                loginLimiter.reset()
                ensureSeedSchoolData(uid)
                return Result.success(Unit)
            }

            if (!SecurityCrypto.verifyPassword(password, existing.passwordSalt, existing.passwordHash)) {
                loginLimiter.recordFailure()
                return Result.failure(IllegalArgumentException("Invalid Admin password."))
            }

            val adminRegRef = db.collection("admins").document(uid)
            if (!adminRegRef.get().await().exists()) {
                adminRegRef.set(
                    mapOf(
                        "uid" to uid,
                        "email" to (auth.currentUser?.email ?: ""),
                        "proofHash" to existing.passwordHash,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            loginLimiter.reset()
            ensureSeedSchoolData(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_accounts/super_admin")
            Result.failure(e)
        }
    }

    suspend fun changeAdminPassword(currentPassword: String, newPassword: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            if (!checkIsAdmin()) return Result.failure(IllegalStateException("Only Super Admin can change Admin password."))
            require(newPassword.length >= 8) { "New password must be at least 8 characters." }
            val adminRef = db.collection("admin_accounts").document("super_admin")
            val existing = adminRef.get().await().toObject(AdminAccount::class.java)
                ?: return Result.failure(IllegalStateException("Admin account not initialized yet."))
            if (!SecurityCrypto.verifyPassword(currentPassword, existing.passwordSalt, existing.passwordHash)) {
                return Result.failure(IllegalArgumentException("Current password is incorrect."))
            }
            val salt = SecurityCrypto.generateSalt()
            val hash = SecurityCrypto.hashPassword(newPassword, salt)
            adminRef.update(
                mapOf(
                    "passwordHash" to hash,
                    "passwordSalt" to salt,
                    "ownerUid" to uid,
                    "ownerEmail" to (auth.currentUser?.email ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "admin_accounts/super_admin")
            Result.failure(e)
        }
    }

    suspend fun authorizeAdditionalAdmin(targetUid: String, targetEmail: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            if (!checkIsAdmin()) {
                return Result.failure(IllegalStateException("Only an authenticated Super Admin can authorize another Admin UID."))
            }
            val cleanUid = targetUid.trim()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{4,128}$"))) { "Invalid Firebase UID format." }
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "uid" to cleanUid,
                    "email" to targetEmail.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "admins/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun ensureSeedSchoolData(actorUid: String) {
        try {
            val settingsRef = db.collection("school_settings").document("main")
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    mapOf(
                        "schoolName" to SchoolCatalog.SCHOOL_FULL_NAME,
                        "shortName" to SchoolCatalog.SCHOOL_SHORT_NAME,
                        "address" to SchoolCatalog.SCHOOL_ADDRESS,
                        "activeSessionName" to "2026-27",
                        "updatedByUid" to actorUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val existingClasses = db.collection("classes").limit(1).get().await()
            if (existingClasses.isEmpty) {
                val batch = db.batch()
                for (seed in SchoolCatalog.DEFAULT_CLASSES) {
                    batch.set(
                        db.collection("classes").document(seed.id),
                        mapOf(
                            "name" to seed.name,
                            "sortOrder" to seed.sortOrder,
                            "sectionDefault" to "A",
                            "studentCount" to 0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    db.collection("academic_sessions").document("2026_27"),
                    mapOf(
                        "sessionName" to "2026-27",
                        "startDate" to "2026-04-01",
                        "endDate" to "2027-03-31",
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "school_settings/classes")
        }
    }
}
