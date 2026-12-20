const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "devrajchoudhary0444@gmail.com";
const STUDENT_A_UID = "student_a_1";
const PARENT_A_UID = "parent_a_1";
const OTHER_UID = "other_user_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminCtx() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function unverifiedOwnerEmailCtx() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

test("Unauthenticated users are denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("classes").get());
  await assertFails(db.collection("students").get());
  await assertFails(db.collection("published_results").get());
  await assertFails(
    db.collection("users").doc("u1").set({
      userId: "u1",
      fullName: "Hacker",
    })
  );
});

test("Email spoofing with email_verified=false cannot act as Admin", async () => {
  const spoofDb = unverifiedOwnerEmailCtx();
  const ts = nowMinus();
  await assertFails(
    spoofDb.collection("classes").doc("lkg").set({
      name: "LKG",
      sortOrder: 1,
      sectionDefault: "A",
      studentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Normal user CREATE ID succeeds for student/parent and blocks admin role escalation", async () => {
  const db = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const ts = nowMinus();

  // Valid student registration
  await assertSucceeds(
    db.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      fullName: "Aarav Sharma",
      mobileNumber: "9876543210",
      emailAddress: "aarav@example.com",
      passwordHash: "hash_value_placeholder_123456",
      passwordSalt: "salt_123456",
      role: "student",
      accountStatus: "active",
      verificationStatus: "unverified",
      requestedClassId: "class_10",
      requestedAdmissionOrRoll: "ADM-101",
      linkedStudentIds: [],
      activeChildStudentId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Lookup creation
  await assertSucceeds(
    db.collection("user_lookups").doc("mobile_9876543210").set({
      ownerUid: STUDENT_A_UID,
      lookupType: "mobile",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Privilege escalation attempt blocked
  await assertFails(
    db.collection("users").doc(STUDENT_A_UID).update({
      role: "admin",
      updatedAt: nowMinus(500),
    })
  );

  // Direct admin registration blocked
  await assertFails(
    db.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      fullName: "Fake Admin",
      mobileNumber: "9111111111",
      emailAddress: "fake@example.com",
      passwordHash: "hash_value_placeholder_123456",
      passwordSalt: "salt_123456",
      role: "admin",
      accountStatus: "active",
      verificationStatus: "unverified",
      linkedStudentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Admin manages students, fees, exams, marks, and published results; PII and fees remain isolated", async () => {
  const admin = adminCtx();
  const ts = nowMinus(5000);

  // Admin creates student private & public records
  await assertSucceeds(
    admin.collection("students").doc("stu_1").set({
      studentName: "Aarav Sharma",
      fatherName: "Ramesh Sharma",
      motherName: "Sunita Sharma",
      mobileNumber: "9876543210",
      parentMobileNumber: "9876500001",
      emailAddress: "aarav@example.com",
      residentialAddress: "Didwana Road, Jayal",
      dateOfBirth: "2010-05-14",
      gender: "Male",
      classId: "class_10",
      className: "Class 10",
      section: "A",
      rollNumber: "101",
      admissionNumber: "ADM2026-101",
      admissionDate: "2026-04-01",
      academicStatus: "active",
      authorizedStudentUid: "",
      authorizedParentUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("students_public").doc("stu_1").set({
      classId: "class_10",
      className: "Class 10",
      section: "A",
      studentName: "Aarav Sharma",
      rollNumber: "101",
      admissionNumber: "ADM2026-101",
      academicStatus: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin creates fee account
  await assertSucceeds(
    admin.collection("fee_accounts").doc("stu_1").set({
      studentId: "stu_1",
      studentName: "Aarav Sharma",
      classId: "class_10",
      className: "Class 10",
      admissionNumber: "ADM2026-101",
      totalAnnualFees: 24000,
      admissionFees: 2000,
      tuitionFees: 16000,
      examinationFees: 1500,
      bookFees: 2500,
      transportFees: 2000,
      otherCharges: 0,
      discount: 1000,
      totalPaidFees: 10000,
      pendingFees: 13000,
      lastPaymentDate: "2026-07-10",
      transactions: [
        {
          receiptNumber: "RCPT-1001",
          amountPaid: 10000,
          paymentDate: "2026-07-10",
          paymentMethod: "UPI",
          transactionId: "UPI123456",
          description: "Term 1 Tuition",
        },
      ],
      authorizedStudentUid: "",
      authorizedParentUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin creates verification code for stu_1
  await assertSucceeds(
    admin.collection("verification_codes").doc("SAP-9X4K2M").set({
      studentId: "stu_1",
      studentName: "Aarav Sharma",
      classId: "class_10",
      admissionNumber: "ADM2026-101",
      rollNumber: "101",
      targetRole: "any",
      used: false,
      usedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin creates unpublished exam + marks + confidential remark
  await assertSucceeds(
    admin.collection("examinations").doc("exam_1").set({
      examName: "Unit Test 1",
      classId: "class_10",
      className: "Class 10",
      examDate: "2026-08-15",
      academicSession: "2026-27",
      description: "First unit assessment",
      subjectConfigs: [{ subjectId: "math", subjectName: "Mathematics", maxMarks: 100, passingMarks: 33 }],
      published: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("student_marks").doc("exam_1_stu_1_math").set({
      examId: "exam_1",
      examName: "Unit Test 1",
      classId: "class_10",
      studentId: "stu_1",
      studentName: "Aarav Sharma",
      rollNumber: "101",
      subjectId: "math",
      subjectName: "Mathematics",
      maxMarks: 100,
      passingMarks: 33,
      obtainedMarks: 92,
      percentage: 92,
      grade: "A+",
      passed: true,
      teacherRemarks: "Excellent problem solving",
      improvementSuggestions: "Practice geometry proofs",
      publishRemarks: true,
      examDate: "2026-08-15",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Another user CANNOT read private student PII, fees, unpublished exams, or working marks
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(otherDb.collection("students").doc("stu_1").get());
  await assertFails(otherDb.collection("fee_accounts").doc("stu_1").get());
  await assertFails(otherDb.collection("examinations").doc("exam_1").get());
  await assertFails(otherDb.collection("examinations").get()); // unfiltered fails
  await assertFails(otherDb.collection("student_marks").doc("exam_1_stu_1_math").get());
  await assertFails(otherDb.collection("verification_codes").get()); // cannot list codes

  // Other user CAN read public directory and published results
  await assertSucceeds(otherDb.collection("students_public").where("classId", "==", "class_10").get());

  // Admin publishes exam & result
  await assertSucceeds(
    admin.collection("examinations").doc("exam_1").update({
      published: true,
      updatedAt: nowMinus(1000),
    })
  );
  await assertSucceeds(
    admin.collection("published_results").doc("exam_1_stu_1").set({
      examId: "exam_1",
      examName: "Unit Test 1",
      examDate: "2026-08-15",
      academicSession: "2026-27",
      classId: "class_10",
      className: "Class 10",
      studentId: "stu_1",
      studentName: "Aarav Sharma",
      rollNumber: "101",
      subjectScores: [
        {
          subjectName: "Mathematics",
          maxMarks: 100,
          passingMarks: 33,
          obtainedMarks: 92,
          percentage: 92,
          grade: "A+",
          passed: true,
        },
      ],
      totalMaxMarks: 100,
      totalObtainedMarks: 92,
      overallPercentage: 92,
      grade: "A+",
      passed: true,
      publishedRemark: "Excellent problem solving",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Authenticated non-owner can query published exams & published results
  await assertSucceeds(otherDb.collection("examinations").where("published", "==", true).get());
  await assertSucceeds(otherDb.collection("published_results").where("studentId", "==", "stu_1").get());
});

test("Atomic verification code claim links Parent to child and unlocks child's private profile & fees only", async () => {
  const admin = adminCtx();
  const parentDb = testEnv.authenticatedContext(PARENT_A_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = nowMinus(5000);

  await assertSucceeds(
    admin.collection("students").doc("stu_1").set({
      studentName: "Aarav Sharma",
      fatherName: "Ramesh Sharma",
      motherName: "Sunita Sharma",
      mobileNumber: "9876543210",
      parentMobileNumber: "9876500001",
      classId: "class_10",
      className: "Class 10",
      section: "A",
      rollNumber: "101",
      admissionNumber: "ADM2026-101",
      academicStatus: "active",
      authorizedStudentUid: "",
      authorizedParentUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("fee_accounts").doc("stu_1").set({
      studentId: "stu_1",
      studentName: "Aarav Sharma",
      classId: "class_10",
      className: "Class 10",
      admissionNumber: "ADM2026-101",
      totalAnnualFees: 24000,
      admissionFees: 2000,
      tuitionFees: 16000,
      examinationFees: 1500,
      bookFees: 2500,
      transportFees: 2000,
      otherCharges: 0,
      discount: 0,
      totalPaidFees: 10000,
      pendingFees: 14000,
      transactions: [],
      authorizedStudentUid: "",
      authorizedParentUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("verification_codes").doc("SAP-PARENT1").set({
      studentId: "stu_1",
      studentName: "Aarav Sharma",
      classId: "class_10",
      admissionNumber: "ADM2026-101",
      rollNumber: "101",
      targetRole: "parent",
      used: false,
      usedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Parent creates user account
  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_A_UID).set({
      userId: PARENT_A_UID,
      fullName: "Ramesh Sharma",
      mobileNumber: "9876500001",
      emailAddress: "ramesh@example.com",
      passwordHash: "hash_parent_1234567890",
      passwordSalt: "salt_parent_123",
      role: "parent",
      accountStatus: "active",
      verificationStatus: "unverified",
      linkedStudentIds: [],
      activeChildStudentId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Before verification, parent cannot read student PII or fees
  await assertFails(parentDb.collection("students").doc("stu_1").get());
  await assertFails(parentDb.collection("fee_accounts").doc("stu_1").get());

  // Atomic batch claim using valid unused code
  const batch = parentDb.batch();
  const claimTs = nowMinus(500);
  batch.update(parentDb.collection("verification_codes").doc("SAP-PARENT1"), {
    used: true,
    usedByUid: PARENT_A_UID,
    updatedAt: claimTs,
  });
  batch.set(parentDb.collection("student_parent_links").doc(`${PARENT_A_UID}_stu_1`), {
    userId: PARENT_A_UID,
    studentId: "stu_1",
    studentName: "Aarav Sharma",
    classId: "class_10",
    className: "Class 10",
    admissionNumber: "ADM2026-101",
    rollNumber: "101",
    linkRole: "parent",
    verificationCode: "SAP-PARENT1",
    linkStatus: "verified",
    createdAt: claimTs,
    updatedAt: claimTs,
  });
  batch.update(parentDb.collection("users").doc(PARENT_A_UID), {
    verificationStatus: "verified",
    linkedStudentIds: ["stu_1"],
    activeChildStudentId: "stu_1",
    updatedAt: claimTs,
  });
  batch.update(parentDb.collection("students").doc("stu_1"), {
    authorizedParentUids: [PARENT_A_UID],
    updatedAt: claimTs,
  });
  batch.update(parentDb.collection("fee_accounts").doc("stu_1"), {
    authorizedParentUids: [PARENT_A_UID],
    updatedAt: claimTs,
  });
  await assertSucceeds(batch.commit());

  // Now parent CAN read their linked child's private profile & fees
  await assertSucceeds(parentDb.collection("students").doc("stu_1").get());
  await assertSucceeds(
    parentDb.collection("students").where("authorizedParentUids", "array-contains", PARENT_A_UID).get()
  );
  await assertSucceeds(parentDb.collection("fee_accounts").doc("stu_1").get());

  // Non-existent verification code lookup (e.g. user typing Admission ID "SAPS009") succeeds cleanly with !exists
  const missingSnap = await assertSucceeds(otherDb.collection("verification_codes").doc("SAPS009").get());
  if (missingSnap.exists) {
    throw new Error("Expected SAPS009 not to exist");
  }

  // Other user STILL cannot read stu_1 private profile or fees, and cannot read SAP-PARENT1 used by someone else
  await assertFails(otherDb.collection("students").doc("stu_1").get());
  await assertFails(otherDb.collection("fee_accounts").doc("stu_1").get());
  await assertFails(otherDb.collection("verification_codes").doc("SAP-PARENT1").get());

  // Student atomic linking code claim also succeeds
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  await assertSucceeds(
    admin.collection("verification_codes").doc("SAP-STUDENT1").set({
      studentId: "stu_1",
      studentName: "Aarav Sharma",
      classId: "class_10",
      admissionNumber: "ADM2026-101",
      rollNumber: "101",
      targetRole: "student",
      used: false,
      usedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      fullName: "Aarav Sharma",
      mobileNumber: "9876543210",
      emailAddress: "aarav@example.com",
      passwordHash: "hash_student_1234567890",
      passwordSalt: "salt_stu_123",
      role: "student",
      accountStatus: "active",
      verificationStatus: "unverified",
      linkedStudentIds: [],
      activeChildStudentId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  const stuBatch = studentDb.batch();
  const stuTs = nowMinus(200);
  stuBatch.update(studentDb.collection("verification_codes").doc("SAP-STUDENT1"), {
    used: true,
    usedByUid: STUDENT_A_UID,
    updatedAt: stuTs,
  });
  stuBatch.set(studentDb.collection("student_parent_links").doc(`${STUDENT_A_UID}_stu_1`), {
    userId: STUDENT_A_UID,
    studentId: "stu_1",
    studentName: "Aarav Sharma",
    classId: "class_10",
    className: "Class 10",
    admissionNumber: "ADM2026-101",
    rollNumber: "101",
    linkRole: "student",
    verificationCode: "SAP-STUDENT1",
    linkStatus: "verified",
    createdAt: stuTs,
    updatedAt: stuTs,
  });
  stuBatch.update(studentDb.collection("users").doc(STUDENT_A_UID), {
    verificationStatus: "verified",
    linkedStudentIds: ["stu_1"],
    activeChildStudentId: "stu_1",
    updatedAt: stuTs,
  });
  stuBatch.update(studentDb.collection("students").doc("stu_1"), {
    authorizedStudentUid: STUDENT_A_UID,
    updatedAt: stuTs,
  });
  stuBatch.update(studentDb.collection("fee_accounts").doc("stu_1"), {
    authorizedStudentUid: STUDENT_A_UID,
    updatedAt: stuTs,
  });
  await assertSucceeds(stuBatch.commit());
  await assertSucceeds(studentDb.collection("students").doc("stu_1").get());
  await assertSucceeds(studentDb.collection("fee_accounts").doc("stu_1").get());
});

test("Audit logs cannot be modified or deleted and admin_accounts cannot be deleted", async () => {
  const admin = adminCtx();
  const ts = nowMinus(2000);
  await assertSucceeds(
    admin.collection("activity_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorName: "Super Admin",
      actorRole: "admin",
      action: "CREATE_STUDENT",
      targetType: "student",
      targetId: "stu_1",
      details: "Created student Aarav Sharma",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(admin.collection("activity_logs").doc("log_1").update({ details: "Tampered" }));
  await assertFails(admin.collection("activity_logs").doc("log_1").delete());

  await assertSucceeds(
    admin.collection("admin_accounts").doc("super_admin").set({
      loginId: "shree abhimanyu school jayal",
      passwordHash: "hash_admin_1234567890",
      passwordSalt: "salt_admin_123",
      ownerUid: ADMIN_UID,
      ownerEmail: ADMIN_EMAIL,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(admin.collection("admin_accounts").doc("super_admin").delete());

  // Any Google user with wrong proofHash cannot register as Admin
  const anyUserDb = testEnv
    .authenticatedContext("any_google_uid_1", {
      email: "anyuser@gmail.com",
      email_verified: true,
    })
    .firestore();
  await assertFails(
    anyUserDb.collection("admins").doc("any_google_uid_1").set({
      uid: "any_google_uid_1",
      email: "anyuser@gmail.com",
      proofHash: "wrong_password_hash_value",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Any Google user who verified Admin password (proofHash matches) CAN register and manage school classes
  await assertSucceeds(
    anyUserDb.collection("admins").doc("any_google_uid_1").set({
      uid: "any_google_uid_1",
      email: "anyuser@gmail.com",
      proofHash: "hash_admin_1234567890",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    anyUserDb.collection("classes").doc("class_1").set({
      name: "Class 1",
      sortOrder: 4,
      sectionDefault: "A",
      studentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alternative owner email spelling is also recognized as bootstrapped owner
  const altOwnerDb = testEnv
    .authenticatedContext("alt_owner_uid", {
      email: "devrajchowdhary044@gmail.com",
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    altOwnerDb.collection("classes").doc("class_2").set({
      name: "Class 2",
      sortOrder: 5,
      sectionDefault: "A",
      studentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

