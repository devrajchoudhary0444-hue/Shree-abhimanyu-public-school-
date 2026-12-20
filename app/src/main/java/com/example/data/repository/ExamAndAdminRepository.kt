package com.example.data.repository

import com.example.core.OperationType
import com.example.core.SecurityCrypto
import com.example.core.handleFirestoreError
import com.example.data.model.AcademicSession
import com.example.data.model.ActivityLog
import com.example.data.model.ClassSubject
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.Examination
import com.example.data.model.PortalRole
import com.example.data.model.PublishedResult
import com.example.data.model.SchoolCatalog
import com.example.data.model.SchoolSettings
import com.example.data.model.StudentMark
import com.example.data.model.StudentParentLink
import com.example.data.model.StudentPrivate
import com.example.data.model.StudentRemark
import com.example.data.model.SubjectItem
import com.example.data.model.SubjectScoreEntry
import com.example.data.model.UploadedMedia
import com.example.data.model.UserAccount
import com.example.data.model.VerificationCode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ExamAndAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (auth.currentUser != null) {
            handleFirestoreError(firestoreError ?: error, op, path)
        }
        throw error
    }

    fun observeSchoolSettings(): Flow<SchoolSettings> =
        db.collection("school_settings").document("main")
            .snapshots()
            .map { snap ->
                snap.toObject(SchoolSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: SchoolSettings()
            }
            .logFirestoreErrors(OperationType.GET, "school_settings/main")

    fun observeSubjects(): Flow<List<SubjectItem>> =
        db.collection("subjects")
            .snapshots()
            .map { snap ->
                snap.toObjects(SubjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.subjectName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "subjects")

    fun observeClassSubjects(classId: String? = null): Flow<List<ClassSubject>> {
        val query = if (classId.isNullOrBlank()) {
            db.collection("class_subjects")
        } else {
            db.collection("class_subjects").whereEqualTo("classId", classId)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ClassSubject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.subjectName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "class_subjects")
    }

    fun observeExaminations(isAdmin: Boolean): Flow<List<Examination>> {
        val query = if (isAdmin) {
            db.collection("examinations")
        } else {
            db.collection("examinations").whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(Examination::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.examDate }
            }
            .logFirestoreErrors(OperationType.LIST, "examinations")
    }

    fun observeMarksForExam(examId: String): Flow<List<StudentMark>> =
        db.collection("student_marks")
            .whereEqualTo("examId", examId)
            .snapshots()
            .map { snap ->
                snap.toObjects(StudentMark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.rollNumber }
            }
            .logFirestoreErrors(OperationType.LIST, "student_marks")

    fun observeRemarksForExam(examId: String): Flow<List<StudentRemark>> =
        db.collection("student_remarks")
            .whereEqualTo("examId", examId)
            .snapshots()
            .map { snap ->
                snap.toObjects(StudentRemark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "student_remarks")

    fun observePublishedResults(classId: String? = null, studentId: String? = null): Flow<List<PublishedResult>> {
        val base = db.collection("published_results")
        val query = when {
            !studentId.isNullOrBlank() -> base.whereEqualTo("studentId", studentId)
            !classId.isNullOrBlank() -> base.whereEqualTo("classId", classId)
            else -> base
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(PublishedResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.examDate }
            }
            .logFirestoreErrors(OperationType.LIST, "published_results")
    }

    fun observeAllUsers(): Flow<List<UserAccount>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.fullName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "users")

    fun observeAllLinks(): Flow<List<StudentParentLink>> =
        db.collection("student_parent_links")
            .snapshots()
            .map { snap ->
                snap.toObjects(StudentParentLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "student_parent_links")

    fun observeVerificationCodes(): Flow<List<VerificationCode>> =
        db.collection("verification_codes")
            .snapshots()
            .map { snap ->
                snap.toObjects(VerificationCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "verification_codes")

    fun observeUploadedMedia(): Flow<List<UploadedMedia>> =
        db.collection("uploaded_media")
            .snapshots()
            .map { snap ->
                snap.toObjects(UploadedMedia::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "uploaded_media")

    fun observeActivityLogs(): Flow<List<ActivityLog>> =
        db.collection("activity_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "activity_logs")

    fun observeAcademicSessions(): Flow<List<AcademicSession>> =
        db.collection("academic_sessions")
            .snapshots()
            .map { snap ->
                snap.toObjects(AcademicSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "academic_sessions")

    // --- SUBJECTS ---
    suspend fun saveSubject(subject: SubjectItem): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = subject.id.ifBlank { "sub_${UUID.randomUUID().toString().take(10)}" }
        return try {
            require(subject.subjectName.isNotBlank()) { "Subject name is required." }
            require(subject.defaultMaxMarks > 0) { "Max marks must be positive." }
            require(subject.defaultPassingMarks in 0..subject.defaultMaxMarks) { "Passing marks cannot exceed max marks." }
            val ref = db.collection("subjects").document(docId)
            val existing = ref.get().await().toObject(SubjectItem::class.java)
            ref.set(
                mapOf(
                    "subjectName" to subject.subjectName.trim(),
                    "subjectCode" to subject.subjectCode.trim().uppercase().ifBlank { docId.uppercase() },
                    "defaultMaxMarks" to subject.defaultMaxMarks,
                    "defaultPassingMarks" to subject.defaultPassingMarks,
                    "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "subjects/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("subjects").document(subjectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "subjects/$subjectId")
            Result.failure(e)
        }
    }

    suspend fun assignClassSubject(
        classId: String,
        className: String,
        subject: SubjectItem,
        maxMarks: Long,
        passingMarks: Long
    ): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = "${classId}_${subject.id}"
        return try {
            require(maxMarks > 0) { "Max marks must be positive." }
            require(passingMarks in 0..maxMarks) { "Passing marks cannot exceed max marks." }
            val ref = db.collection("class_subjects").document(docId)
            val existing = ref.get().await().toObject(ClassSubject::class.java)
            ref.set(
                mapOf(
                    "classId" to classId,
                    "className" to className,
                    "subjectId" to subject.id,
                    "subjectName" to subject.subjectName,
                    "maxMarks" to maxMarks,
                    "passingMarks" to passingMarks,
                    "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "class_subjects/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteClassSubject(id: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("class_subjects").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "class_subjects/$id")
            Result.failure(e)
        }
    }

    // --- EXAMINATIONS & MARKS ---
    suspend fun saveExamination(exam: Examination, subjects: List<ExamSubjectConfig>): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val examId = exam.id.ifBlank { "exam_${UUID.randomUUID().toString().take(12)}" }
        return try {
            require(exam.examName.trim().length >= 2) { "Examination name is required." }
            require(exam.classId.isNotBlank()) { "Class is required." }
            require(exam.examDate.isNotBlank()) { "Examination date is required." }
            require(subjects.isNotEmpty()) { "Select at least one subject for this examination." }
            val ref = db.collection("examinations").document(examId)
            val existing = ref.get().await().toObject(Examination::class.java)
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "examName" to exam.examName.trim(),
                    "classId" to exam.classId,
                    "className" to exam.className,
                    "examDate" to exam.examDate.trim(),
                    "academicSession" to exam.academicSession.trim().ifBlank { "2026-27" },
                    "description" to exam.description.trim(),
                    "subjectConfigs" to subjects.map { it.toMap() },
                    "published" to (existing?.published ?: exam.published),
                    "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("activity_logs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to (auth.currentUser?.email ?: "Super Admin"),
                    "actorRole" to "admin",
                    "action" to "SAVE_EXAMINATION",
                    "targetType" to "examination",
                    "targetId" to examId,
                    "details" to "${exam.examName} for ${exam.className}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(examId)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "examinations/$examId")
            Result.failure(e)
        }
    }

    suspend fun deleteExamination(examId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            batch.delete(db.collection("examinations").document(examId))
            val marks = db.collection("student_marks").whereEqualTo("examId", examId).get().await()
            marks.documents.forEach { batch.delete(it.reference) }
            val published = db.collection("published_results").whereEqualTo("examId", examId).get().await()
            published.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "examinations/$examId")
            Result.failure(e)
        }
    }

    suspend fun saveStudentMarksAndRemarks(
        exam: Examination,
        studentId: String,
        studentName: String,
        rollNumber: String,
        subjectObtainedMap: Map<String, Double>,
        teacherRemarks: String,
        improvementSuggestions: String,
        confidentialNotes: String,
        publishRemarks: Boolean
    ): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            for (cfg in exam.parsedSubjects) {
                val obtained = subjectObtainedMap[cfg.subjectId] ?: continue
                require(obtained >= 0.0 && obtained <= cfg.maxMarks) {
                    "Obtained marks ($obtained) for ${cfg.subjectName} cannot exceed max marks (${cfg.maxMarks})."
                }
                val pct = if (cfg.maxMarks > 0) (obtained / cfg.maxMarks) * 100.0 else 0.0
                val passed = obtained >= cfg.passingMarks
                val grade = SchoolCatalog.calculateGrade(pct)
                val markId = "${exam.id}_${studentId}_${cfg.subjectId}"
                val markRef = db.collection("student_marks").document(markId)
                val existing = markRef.get().await().toObject(StudentMark::class.java)
                batch.set(
                    markRef,
                    mapOf(
                        "examId" to exam.id,
                        "examName" to exam.examName,
                        "classId" to exam.classId,
                        "studentId" to studentId,
                        "studentName" to studentName,
                        "rollNumber" to rollNumber,
                        "subjectId" to cfg.subjectId,
                        "subjectName" to cfg.subjectName,
                        "maxMarks" to cfg.maxMarks,
                        "passingMarks" to cfg.passingMarks,
                        "obtainedMarks" to obtained,
                        "percentage" to pct,
                        "grade" to grade,
                        "passed" to passed,
                        "teacherRemarks" to teacherRemarks.trim(),
                        "improvementSuggestions" to improvementSuggestions.trim(),
                        "publishRemarks" to publishRemarks,
                        "examDate" to exam.examDate,
                        "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val remarkId = "${exam.id}_$studentId"
            val remarkRef = db.collection("student_remarks").document(remarkId)
            val existingRemark = remarkRef.get().await().toObject(StudentRemark::class.java)
            batch.set(
                remarkRef,
                mapOf(
                    "examId" to exam.id,
                    "studentId" to studentId,
                    "classId" to exam.classId,
                    "teacherRemarks" to teacherRemarks.trim(),
                    "improvementSuggestions" to improvementSuggestions.trim(),
                    "confidentialNotes" to confidentialNotes.trim(),
                    "publishable" to publishRemarks,
                    "createdAt" to (existingRemark?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "student_marks/${exam.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteStudentMark(markId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("student_marks").document(markId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "student_marks/$markId")
            Result.failure(e)
        }
    }

    suspend fun publishOrUnpublishExam(exam: Examination, publish: Boolean): Result<Int> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("examinations").document(exam.id),
                mapOf("published" to publish, "updatedAt" to FieldValue.serverTimestamp())
            )
            var count = 0
            if (publish) {
                val marks = db.collection("student_marks").whereEqualTo("examId", exam.id).get().await()
                    .toObjects(StudentMark::class.java)
                val remarksMap = db.collection("student_remarks").whereEqualTo("examId", exam.id).get().await()
                    .toObjects(StudentRemark::class.java)
                    .associateBy { it.studentId }
                val grouped = marks.groupBy { it.studentId }
                for ((studentId, studentMarks) in grouped) {
                    val first = studentMarks.first()
                    val totalMax = studentMarks.sumOf { it.maxMarks }
                    val totalObtained = studentMarks.sumOf { it.obtainedMarks }
                    if (totalMax <= 0.0) continue
                    val overallPct = (totalObtained / totalMax) * 100.0
                    val overallGrade = SchoolCatalog.calculateGrade(overallPct)
                    val allPassed = studentMarks.all { it.passed }
                    val remarkDoc = remarksMap[studentId]
                    val pubRemark = if (remarkDoc?.publishable == true) {
                        listOf(remarkDoc.teacherRemarks, remarkDoc.improvementSuggestions)
                            .filter { it.isNotBlank() }
                            .joinToString(" | ")
                    } else ""
                    val scores = studentMarks.map { m ->
                        SubjectScoreEntry(
                            subjectName = m.subjectName,
                            maxMarks = m.maxMarks,
                            passingMarks = m.passingMarks,
                            obtainedMarks = m.obtainedMarks,
                            percentage = m.percentage,
                            grade = m.grade,
                            passed = m.passed
                        ).toMap()
                    }
                    val resId = "${exam.id}_$studentId"
                    val resRef = db.collection("published_results").document(resId)
                    val existingPub = resRef.get().await().toObject(PublishedResult::class.java)
                    batch.set(
                        resRef,
                        mapOf(
                            "examId" to exam.id,
                            "examName" to exam.examName,
                            "examDate" to exam.examDate,
                            "academicSession" to exam.academicSession,
                            "classId" to exam.classId,
                            "className" to exam.className,
                            "studentId" to studentId,
                            "studentName" to first.studentName,
                            "rollNumber" to first.rollNumber,
                            "subjectScores" to scores,
                            "totalMaxMarks" to totalMax,
                            "totalObtainedMarks" to totalObtained,
                            "overallPercentage" to overallPct,
                            "grade" to overallGrade,
                            "passed" to allPassed,
                            "publishedRemark" to pubRemark,
                            "createdAt" to (existingPub?.createdAt ?: FieldValue.serverTimestamp()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    count++
                }
            } else {
                val published = db.collection("published_results").whereEqualTo("examId", exam.id).get().await()
                published.documents.forEach { batch.delete(it.reference) }
            }
            batch.set(
                db.collection("activity_logs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to (auth.currentUser?.email ?: "Super Admin"),
                    "actorRole" to "admin",
                    "action" to if (publish) "PUBLISH_RESULTS" else "UNPUBLISH_RESULTS",
                    "targetType" to "examination",
                    "targetId" to exam.id,
                    "details" to "${if (publish) "Published ($count results)" else "Unpublished"} ${exam.examName}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(count)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "published_results/${exam.id}")
            Result.failure(e)
        }
    }

    // --- VERIFICATION CODES, LINKS & USER MANAGEMENT ---
    suspend fun generateVerificationCodeForStudent(student: StudentPrivate, targetRole: String = "any"): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = SecurityCrypto.generateVerificationCode()
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("verification_codes").document(code),
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.studentName,
                    "classId" to student.classId,
                    "admissionNumber" to student.admissionNumber,
                    "rollNumber" to student.rollNumber,
                    "targetRole" to targetRole,
                    "used" to false,
                    "usedByUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("activity_logs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to (auth.currentUser?.email ?: "Super Admin"),
                    "actorRole" to "admin",
                    "action" to "GENERATE_LINK_CODE",
                    "targetType" to "verification_code",
                    "targetId" to code,
                    "details" to "Generated linking code $code for ${student.studentName}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "verification_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun adminDirectLinkUser(user: UserAccount, student: StudentPrivate): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val linkId = "${user.userId}_${student.id}"
            val updatedLinks = (user.linkedStudentIds + student.id).distinct()
            val batch = db.batch()
            batch.set(
                db.collection("student_parent_links").document(linkId),
                mapOf(
                    "userId" to user.userId,
                    "studentId" to student.id,
                    "studentName" to student.studentName,
                    "classId" to student.classId,
                    "className" to student.className,
                    "admissionNumber" to student.admissionNumber,
                    "rollNumber" to student.rollNumber,
                    "linkRole" to user.role,
                    "verificationCode" to "ADMIN_DIRECT",
                    "linkStatus" to "verified",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(user.userId),
                mapOf(
                    "verificationStatus" to "verified",
                    "linkedStudentIds" to updatedLinks,
                    "activeChildStudentId" to student.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (user.role == PortalRole.STUDENT.wire) {
                batch.update(db.collection("students").document(student.id), mapOf("authorizedStudentUid" to user.userId, "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(db.collection("fee_accounts").document(student.id), mapOf("authorizedStudentUid" to user.userId, "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.update(db.collection("students").document(student.id), mapOf("authorizedParentUids" to FieldValue.arrayUnion(user.userId), "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(db.collection("fee_accounts").document(student.id), mapOf("authorizedParentUids" to FieldValue.arrayUnion(user.userId), "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "student_parent_links")
            Result.failure(e)
        }
    }

    suspend fun revokeStudentParentLink(link: StudentParentLink): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("student_parent_links").document(link.id),
                mapOf("linkStatus" to "revoked", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("users").document(link.userId),
                mapOf(
                    "linkedStudentIds" to FieldValue.arrayRemove(link.studentId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (link.linkRole == PortalRole.STUDENT.wire) {
                batch.update(db.collection("students").document(link.studentId), mapOf("authorizedStudentUid" to "", "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(db.collection("fee_accounts").document(link.studentId), mapOf("authorizedStudentUid" to "", "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.update(db.collection("students").document(link.studentId), mapOf("authorizedParentUids" to FieldValue.arrayRemove(link.userId), "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(db.collection("fee_accounts").document(link.studentId), mapOf("authorizedParentUids" to FieldValue.arrayRemove(link.userId), "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "student_parent_links/${link.id}")
            Result.failure(e)
        }
    }

    suspend fun updateUserStatus(userId: String, newStatus: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(userId).update(
                mapOf("accountStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    // --- MEDIA, SETTINGS, SESSIONS & BACKUP ---
    suspend fun updateSchoolSettings(
        schoolName: String,
        shortName: String,
        address: String,
        activeSessionName: String,
        logoBase64: String? = null,
        splashBase64: String? = null,
        dashboardBannerBase64: String? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val ref = db.collection("school_settings").document("main")
            val existing = ref.get().await().toObject(SchoolSettings::class.java)
            val payload = mutableMapOf<String, Any?>(
                "schoolName" to schoolName.trim(),
                "shortName" to shortName.trim(),
                "address" to address.trim(),
                "activeSessionName" to activeSessionName.trim(),
                "logoBase64" to (logoBase64 ?: existing?.logoBase64)?.ifBlank { null },
                "splashBase64" to (splashBase64 ?: existing?.splashBase64)?.ifBlank { null },
                "dashboardBannerBase64" to (dashboardBannerBase64 ?: existing?.dashboardBannerBase64)?.ifBlank { null },
                "updatedByUid" to uid,
                "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            ref.set(payload.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "school_settings/main")
            Result.failure(e)
        }
    }

    suspend fun saveUploadedMedia(title: String, category: String, classId: String, imageBase64: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val mediaId = "med_${UUID.randomUUID().toString().take(12)}"
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("uploaded_media").document(mediaId),
                mapOf(
                    "title" to title.trim().ifBlank { "School Media" },
                    "category" to category,
                    "classId" to classId,
                    "imageBase64" to imageBase64,
                    "uploadedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            when (category) {
                "logo" -> batch.update(db.collection("school_settings").document("main"), mapOf("logoBase64" to imageBase64, "updatedAt" to FieldValue.serverTimestamp()))
                "splash" -> batch.update(db.collection("school_settings").document("main"), mapOf("splashBase64" to imageBase64, "updatedAt" to FieldValue.serverTimestamp()))
                "dashboard" -> batch.update(db.collection("school_settings").document("main"), mapOf("dashboardBannerBase64" to imageBase64, "updatedAt" to FieldValue.serverTimestamp()))
                "class_banner" -> if (classId.isNotBlank()) {
                    batch.update(db.collection("classes").document(classId), mapOf("bannerBase64" to imageBase64, "updatedAt" to FieldValue.serverTimestamp()))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "uploaded_media/$mediaId")
            Result.failure(e)
        }
    }

    suspend fun deleteUploadedMedia(mediaId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("uploaded_media").document(mediaId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "uploaded_media/$mediaId")
            Result.failure(e)
        }
    }

    suspend fun saveAcademicSession(sessionName: String, startDate: String, endDate: String, active: Boolean): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sessionName.trim().replace(Regex("[^a-zA-Z0-9]"), "_")
        return try {
            val ref = db.collection("academic_sessions").document(docId)
            val existing = ref.get().await().toObject(AcademicSession::class.java)
            ref.set(
                mapOf(
                    "sessionName" to sessionName.trim(),
                    "startDate" to startDate.trim(),
                    "endDate" to endDate.trim(),
                    "active" to active,
                    "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (active) {
                db.collection("school_settings").document("main")
                    .update(mapOf("activeSessionName" to sessionName.trim(), "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "academic_sessions/$docId")
            Result.failure(e)
        }
    }

    suspend fun exportBackupSnapshotJson(): Result<String> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val root = JSONObject()
            val collections = listOf("school_settings", "classes", "students", "students_public", "fee_accounts", "subjects", "examinations", "published_results", "academic_sessions")
            for (col in collections) {
                val snap = db.collection(col).get().await()
                val arr = JSONArray()
                for (doc in snap.documents) {
                    val obj = JSONObject()
                    obj.put("_id", doc.id)
                    doc.data?.forEach { (k, v) ->
                        if (k != "createdAt" && k != "updatedAt") {
                            obj.put(k, v)
                        }
                    }
                    arr.put(obj)
                }
                root.put(col, arr)
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "backup_export")
            Result.failure(e)
        }
    }
}
