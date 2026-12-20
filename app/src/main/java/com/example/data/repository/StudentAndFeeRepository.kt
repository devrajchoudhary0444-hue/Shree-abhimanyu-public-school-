package com.example.data.repository

import com.example.core.OperationType
import com.example.core.SecurityCrypto
import com.example.core.handleFirestoreError
import com.example.data.model.FeeAccount
import com.example.data.model.FeeCategory
import com.example.data.model.FeeTransaction
import com.example.data.model.FeeTransactionEntry
import com.example.data.model.SchoolClass
import com.example.data.model.StudentPrivate
import com.example.data.model.StudentPublic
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
import java.util.UUID

class StudentAndFeeRepository(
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

    fun observeClasses(): Flow<List<SchoolClass>> =
        db.collection("classes")
            .snapshots()
            .map { snap ->
                snap.toObjects(SchoolClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "classes")

    fun observePublicStudents(classId: String? = null): Flow<List<StudentPublic>> {
        val query = if (classId.isNullOrBlank()) {
            db.collection("students_public")
        } else {
            db.collection("students_public").whereEqualTo("classId", classId)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(StudentPublic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.studentName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "students_public")
    }

    fun observeAllPrivateStudents(): Flow<List<StudentPrivate>> =
        db.collection("students")
            .snapshots()
            .map { snap ->
                snap.toObjects(StudentPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.studentName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "students")

    fun observeStudentOwnRecord(uid: String): Flow<List<StudentPrivate>> =
        db.collection("students")
            .whereEqualTo("authorizedStudentUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(StudentPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "students")

    fun observeParentChildrenRecords(uid: String): Flow<List<StudentPrivate>> =
        db.collection("students")
            .whereArrayContains("authorizedParentUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(StudentPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.studentName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "students")

    fun observeAllFeeAccounts(): Flow<List<FeeAccount>> =
        db.collection("fee_accounts")
            .snapshots()
            .map { snap ->
                snap.toObjects(FeeAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.studentName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "fee_accounts")

    fun observeStudentFeeAccounts(uid: String): Flow<List<FeeAccount>> =
        db.collection("fee_accounts")
            .whereEqualTo("authorizedStudentUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FeeAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "fee_accounts")

    fun observeParentFeeAccounts(uid: String): Flow<List<FeeAccount>> =
        db.collection("fee_accounts")
            .whereArrayContains("authorizedParentUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FeeAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "fee_accounts")

    fun observeAllFeeTransactions(): Flow<List<FeeTransaction>> =
        db.collection("fee_transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(FeeTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.paymentDate }
            }
            .logFirestoreErrors(OperationType.LIST, "fee_transactions")

    fun observeFeeCategories(): Flow<List<FeeCategory>> =
        db.collection("fee_categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(FeeCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "fee_categories")

    suspend fun saveStudent(student: StudentPrivate): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val isNew = student.id.isBlank()
        val studentId = if (isNew) "stu_${UUID.randomUUID().toString().take(12)}" else student.id
        return try {
            require(student.studentName.trim().length in 2..120) { "Student name must be 2 to 120 characters." }
            require(student.fatherName.trim().isNotEmpty()) { "Father's name is required." }
            require(student.motherName.trim().isNotEmpty()) { "Mother's name is required." }
            require(student.rollNumber.trim().isNotEmpty()) { "Roll number is required." }
            require(student.admissionNumber.trim().isNotEmpty()) { "Admission number is required." }
            require(student.classId.isNotBlank()) { "Class is required." }

            val existingPrivate = if (!isNew) {
                db.collection("students").document(studentId).get().await()
                    .toObject(StudentPrivate::class.java)
            } else null

            val batch = db.batch()
            val privateMap = mutableMapOf<String, Any?>(
                "studentName" to student.studentName.trim(),
                "fatherName" to student.fatherName.trim(),
                "motherName" to student.motherName.trim(),
                "mobileNumber" to SecurityCrypto.normalizeMobile(student.mobileNumber),
                "parentMobileNumber" to SecurityCrypto.normalizeMobile(student.parentMobileNumber),
                "emailAddress" to student.emailAddress.trim(),
                "residentialAddress" to student.residentialAddress.trim(),
                "dateOfBirth" to student.dateOfBirth.trim(),
                "gender" to student.gender.trim().ifBlank { "Male" },
                "classId" to student.classId,
                "className" to student.className,
                "section" to student.section.trim().ifBlank { "A" },
                "rollNumber" to student.rollNumber.trim(),
                "admissionNumber" to student.admissionNumber.trim(),
                "admissionDate" to student.admissionDate.trim(),
                "photoBase64" to student.photoBase64.ifBlank { null },
                "academicStatus" to student.academicStatus.ifBlank { "active" },
                "authorizedStudentUid" to (existingPrivate?.authorizedStudentUid ?: student.authorizedStudentUid),
                "authorizedParentUids" to (existingPrivate?.authorizedParentUids ?: student.authorizedParentUids),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew || existingPrivate?.createdAt == null) {
                privateMap["createdAt"] = FieldValue.serverTimestamp()
            } else {
                privateMap["createdAt"] = existingPrivate.createdAt
            }
            @Suppress("UNCHECKED_CAST")
            val cleanPrivate = privateMap.filterValues { it != null } as Map<String, Any>
            batch.set(db.collection("students").document(studentId), cleanPrivate)

            val publicMap = mutableMapOf<String, Any>(
                "classId" to student.classId,
                "className" to student.className,
                "section" to student.section.trim().ifBlank { "A" },
                "studentName" to student.studentName.trim(),
                "rollNumber" to student.rollNumber.trim(),
                "admissionNumber" to student.admissionNumber.trim(),
                "academicStatus" to student.academicStatus.ifBlank { "active" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            publicMap["createdAt"] = existingPrivate?.createdAt ?: FieldValue.serverTimestamp()
            batch.set(db.collection("students_public").document(studentId), publicMap)

            // Ensure fee account exists or syncs student metadata
            val feeRef = db.collection("fee_accounts").document(studentId)
            val feeSnap = feeRef.get().await()
            if (!feeSnap.exists()) {
                val catSnap = db.collection("fee_categories").document(student.classId).get().await()
                    .toObject(FeeCategory::class.java)
                val adm = catSnap?.admissionFees ?: 0.0
                val tui = catSnap?.tuitionFees ?: 0.0
                val exm = catSnap?.examinationFees ?: 0.0
                val bok = catSnap?.bookFees ?: 0.0
                val trn = catSnap?.transportFees ?: 0.0
                val oth = catSnap?.otherCharges ?: 0.0
                val tot = adm + tui + exm + bok + trn + oth
                batch.set(
                    feeRef,
                    mapOf(
                        "studentId" to studentId,
                        "studentName" to student.studentName.trim(),
                        "classId" to student.classId,
                        "className" to student.className,
                        "admissionNumber" to student.admissionNumber.trim(),
                        "totalAnnualFees" to tot,
                        "admissionFees" to adm,
                        "tuitionFees" to tui,
                        "examinationFees" to exm,
                        "bookFees" to bok,
                        "transportFees" to trn,
                        "otherCharges" to oth,
                        "discount" to 0.0,
                        "totalPaidFees" to 0.0,
                        "pendingFees" to tot,
                        "lastPaymentDate" to "",
                        "transactions" to emptyList<Map<String, Any>>(),
                        "authorizedStudentUid" to (existingPrivate?.authorizedStudentUid ?: ""),
                        "authorizedParentUids" to (existingPrivate?.authorizedParentUids ?: emptyList<String>()),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    feeRef,
                    mapOf(
                        "studentName" to student.studentName.trim(),
                        "classId" to student.classId,
                        "className" to student.className,
                        "admissionNumber" to student.admissionNumber.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (isNew) {
                batch.update(
                    db.collection("classes").document(student.classId),
                    mapOf(
                        "studentCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (existingPrivate != null && existingPrivate.classId != student.classId) {
                batch.update(
                    db.collection("classes").document(existingPrivate.classId),
                    mapOf(
                        "studentCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("classes").document(student.classId),
                    mapOf(
                        "studentCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("activity_logs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to (auth.currentUser?.email ?: "Super Admin"),
                    "actorRole" to "admin",
                    "action" to if (isNew) "CREATE_STUDENT" else "UPDATE_STUDENT",
                    "targetType" to "student",
                    "targetId" to studentId,
                    "details" to "${if (isNew) "Added" else "Updated"} ${student.studentName} (${student.className})",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(studentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "students/$studentId")
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(student: StudentPrivate): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            batch.delete(db.collection("students").document(student.id))
            batch.delete(db.collection("students_public").document(student.id))
            batch.delete(db.collection("fee_accounts").document(student.id))
            batch.update(
                db.collection("classes").document(student.classId),
                mapOf(
                    "studentCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("activity_logs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to (auth.currentUser?.email ?: "Super Admin"),
                    "actorRole" to "admin",
                    "action" to "DELETE_STUDENT",
                    "targetType" to "student",
                    "targetId" to student.id,
                    "details" to "Deleted student ${student.studentName} (${student.admissionNumber})",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "students/${student.id}")
            Result.failure(e)
        }
    }

    suspend fun saveFeeCategory(category: FeeCategory): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val total = category.admissionFees + category.tuitionFees + category.examinationFees +
                category.bookFees + category.transportFees + category.otherCharges
            val ref = db.collection("fee_categories").document(category.classId)
            val existing = ref.get().await().toObject(FeeCategory::class.java)
            ref.set(
                mapOf(
                    "classId" to category.classId,
                    "className" to category.className,
                    "academicSession" to category.academicSession,
                    "admissionFees" to category.admissionFees,
                    "tuitionFees" to category.tuitionFees,
                    "examinationFees" to category.examinationFees,
                    "bookFees" to category.bookFees,
                    "transportFees" to category.transportFees,
                    "otherCharges" to category.otherCharges,
                    "totalAnnualFees" to total,
                    "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "fee_categories/${category.classId}")
            Result.failure(e)
        }
    }

    suspend fun updateStudentFeeStructure(
        student: StudentPrivate,
        admissionFees: Double,
        tuitionFees: Double,
        examinationFees: Double,
        bookFees: Double,
        transportFees: Double,
        otherCharges: Double,
        discount: Double
    ): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val totalAnnual = admissionFees + tuitionFees + examinationFees + bookFees + transportFees + otherCharges
            val ref = db.collection("fee_accounts").document(student.id)
            val existing = ref.get().await().toObject(FeeAccount::class.java)
            val totalPaid = existing?.totalPaidFees ?: 0.0
            val pending = (totalAnnual - discount - totalPaid).coerceAtLeast(0.0)
            ref.set(
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.studentName,
                    "classId" to student.classId,
                    "className" to student.className,
                    "admissionNumber" to student.admissionNumber,
                    "totalAnnualFees" to totalAnnual,
                    "admissionFees" to admissionFees,
                    "tuitionFees" to tuitionFees,
                    "examinationFees" to examinationFees,
                    "bookFees" to bookFees,
                    "transportFees" to transportFees,
                    "otherCharges" to otherCharges,
                    "discount" to discount,
                    "totalPaidFees" to totalPaid,
                    "pendingFees" to pending,
                    "lastPaymentDate" to (existing?.lastPaymentDate ?: ""),
                    "transactions" to (existing?.transactions ?: emptyList()),
                    "authorizedStudentUid" to student.authorizedStudentUid,
                    "authorizedParentUids" to student.authorizedParentUids,
                    "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "fee_accounts/${student.id}")
            Result.failure(e)
        }
    }

    suspend fun recordFeeTransaction(
        student: StudentPrivate,
        amountPaid: Double,
        paymentDate: String,
        paymentMethod: String,
        transactionId: String,
        description: String
    ): Result<FeeTransactionEntry> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(amountPaid > 0.0) { "Payment amount must be greater than zero." }
            val feeRef = db.collection("fee_accounts").document(student.id)
            val existing = feeRef.get().await().toObject(FeeAccount::class.java)
            val txDocId = "tx_${UUID.randomUUID().toString().take(12)}"
            val receiptNo = "SAP-${System.currentTimeMillis().toString().takeLast(6)}"
            val cleanTxId = transactionId.trim().ifBlank { receiptNo }
            val entry = FeeTransactionEntry(
                receiptNumber = receiptNo,
                amountPaid = amountPaid,
                paymentDate = paymentDate.trim(),
                paymentMethod = paymentMethod.trim(),
                transactionId = cleanTxId,
                description = description.trim()
            )
            val currentList = existing?.transactions?.toMutableList() ?: mutableListOf()
            currentList.add(0, entry.toMap())
            val boundedList = currentList.take(100)
            val newPaid = (existing?.totalPaidFees ?: 0.0) + amountPaid
            val totalAnnual = existing?.totalAnnualFees ?: 0.0
            val discount = existing?.discount ?: 0.0
            val newPending = (totalAnnual - discount - newPaid).coerceAtLeast(0.0)

            val batch = db.batch()
            batch.set(
                feeRef,
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.studentName,
                    "classId" to student.classId,
                    "className" to student.className,
                    "admissionNumber" to student.admissionNumber,
                    "totalAnnualFees" to totalAnnual,
                    "admissionFees" to (existing?.admissionFees ?: 0.0),
                    "tuitionFees" to (existing?.tuitionFees ?: 0.0),
                    "examinationFees" to (existing?.examinationFees ?: 0.0),
                    "bookFees" to (existing?.bookFees ?: 0.0),
                    "transportFees" to (existing?.transportFees ?: 0.0),
                    "otherCharges" to (existing?.otherCharges ?: 0.0),
                    "discount" to discount,
                    "totalPaidFees" to newPaid,
                    "pendingFees" to newPending,
                    "lastPaymentDate" to paymentDate.trim(),
                    "transactions" to boundedList,
                    "authorizedStudentUid" to student.authorizedStudentUid,
                    "authorizedParentUids" to student.authorizedParentUids,
                    "createdAt" to (existing?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("fee_transactions").document(txDocId),
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.studentName,
                    "classId" to student.classId,
                    "className" to student.className,
                    "admissionNumber" to student.admissionNumber,
                    "amountPaid" to amountPaid,
                    "paymentDate" to paymentDate.trim(),
                    "paymentMethod" to paymentMethod.trim(),
                    "transactionId" to cleanTxId,
                    "description" to description.trim(),
                    "receiptNumber" to receiptNo,
                    "authorizedStudentUid" to student.authorizedStudentUid,
                    "authorizedParentUids" to student.authorizedParentUids,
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
                    "action" to "RECORD_FEE_PAYMENT",
                    "targetType" to "fee_account",
                    "targetId" to student.id,
                    "details" to "Recorded Rs. $amountPaid for ${student.studentName} ($receiptNo)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(entry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "fee_transactions")
            Result.failure(e)
        }
    }

    suspend fun editFeeTransaction(
        tx: FeeTransaction,
        newAmountPaid: Double,
        newPaymentDate: String,
        newPaymentMethod: String,
        newTransactionRef: String,
        newDescription: String
    ): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(newAmountPaid > 0.0) { "Amount must be greater than zero." }
            val feeRef = db.collection("fee_accounts").document(tx.studentId)
            val account = feeRef.get().await().toObject(FeeAccount::class.java)
                ?: return Result.failure(IllegalStateException("Fee account not found."))

            val cleanTxRef = newTransactionRef.trim().ifBlank { tx.receiptNumber }
            val updatedEntries = account.parsedTransactions.map { entry ->
                if (entry.receiptNumber == tx.receiptNumber) {
                    entry.copy(
                        amountPaid = newAmountPaid,
                        paymentDate = newPaymentDate.trim(),
                        paymentMethod = newPaymentMethod.trim(),
                        transactionId = cleanTxRef,
                        description = newDescription.trim()
                    )
                } else entry
            }
            val recalculatedPaid = updatedEntries.sumOf { it.amountPaid }
            val newPending = (account.totalAnnualFees - account.discount - recalculatedPaid).coerceAtLeast(0.0)

            val batch = db.batch()
            batch.update(
                db.collection("fee_transactions").document(tx.id),
                mapOf(
                    "amountPaid" to newAmountPaid,
                    "paymentDate" to newPaymentDate.trim(),
                    "paymentMethod" to newPaymentMethod.trim(),
                    "transactionId" to cleanTxRef,
                    "description" to newDescription.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                feeRef,
                mapOf(
                    "transactions" to updatedEntries.map { it.toMap() },
                    "totalPaidFees" to recalculatedPaid,
                    "pendingFees" to newPending,
                    "lastPaymentDate" to (updatedEntries.firstOrNull()?.paymentDate ?: newPaymentDate.trim()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "fee_transactions/${tx.id}")
            Result.failure(e)
        }
    }
}
