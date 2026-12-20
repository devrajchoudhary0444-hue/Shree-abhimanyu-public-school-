package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ImageCodec
import com.example.core.LocalAppStrings
import com.example.core.PdfGenerator
import com.example.data.model.Examination
import com.example.data.model.FeeAccount
import com.example.data.model.FeeCategory
import com.example.data.model.FeeTransaction
import com.example.data.model.PublishedResult
import com.example.data.model.SchoolCatalog
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StudentPrivate
import com.example.data.model.UserAccount
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StudentPhotoAvatar
import com.example.ui.components.ThoughtBannerCard
import com.example.ui.components.formatRupees
import com.example.ui.theme.CoralRed
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MultiColorSwatches
import com.example.ui.theme.PastelGreen
import com.example.ui.theme.PastelPurple
import com.example.ui.theme.PastelRed
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SunnyYellow

enum class AdminModule(val title: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    CLASSES("Manage Classes", Icons.Default.Class),
    STUDENTS("Manage Students", Icons.Default.Groups),
    FEES("Manage Fees", Icons.Default.Payments),
    EXAMS("Manage Examinations", Icons.Default.Quiz),
    SUBJECTS("Manage Subjects", Icons.Default.Book),
    RESULTS("Manage Results", Icons.Default.Assessment),
    LINKS("Manage Student-Parent Links", Icons.Default.Link),
    USERS("Manage Registered Users", Icons.Default.ManageAccounts),
    IMAGES("School Images", Icons.Default.Image),
    SETTINGS("School Settings", Icons.Default.Settings),
    SECURITY("Admin Security", Icons.Default.Security),
    BACKUP("Backup and Restore", Icons.Default.Backup),
    LOGS("Activity Logs", Icons.Default.History),
    FUTURE("School Modules Hub", Icons.AutoMirrored.Filled.EventNote)
}

@Composable
fun AdminDashboardHub(
    classes: List<SchoolClass>,
    students: List<StudentPrivate>,
    feeAccounts: List<FeeAccount>,
    examinations: List<Examination>,
    publishedResults: List<PublishedResult>,
    users: List<UserAccount>,
    onOpenModule: (AdminModule) -> Unit
) {
    val strings = LocalAppStrings.current
    val totalNetFees = remember(feeAccounts) { feeAccounts.sumOf { (it.totalAnnualFees - it.discount).coerceAtLeast(0.0) } }
    val collectedFees = remember(feeAccounts) { feeAccounts.sumOf { it.totalPaidFees } }
    val pendingFees = remember(feeAccounts) { feeAccounts.sumOf { it.pendingFees } }
    val regStudents = users.count { it.role == "student" }
    val regParents = users.count { it.role == "parent" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(10.dp), color = PastelPurple) {
                    Icon(
                        Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = RoyalPurple,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Super Admin Control Center", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = DeepPlum)
                    Text(strings.directorLabel, style = MaterialTheme.typography.labelMedium, color = EmeraldGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricCard("Students", "${students.size}", Icons.Default.Groups, accent = RoyalPurple, containerColor = PastelPurple, modifier = Modifier.weight(1f))
                StatMetricCard("Classes", "${classes.size.coerceAtLeast(14)}", Icons.Default.Class, accent = EmeraldGreen, containerColor = PastelGreen, modifier = Modifier.weight(1f))
                StatMetricCard("Exams", "${examinations.size}", Icons.Default.Quiz, accent = SunnyYellow, containerColor = PastelYellow, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricCard("Total Fees", formatRupees(totalNetFees), Icons.Default.Payments, accent = RoyalPurple, containerColor = PastelPurple, modifier = Modifier.weight(1f))
                StatMetricCard("Collected", formatRupees(collectedFees), Icons.Default.Payments, accent = EmeraldGreen, containerColor = PastelGreen, modifier = Modifier.weight(1f))
                StatMetricCard("Pending", formatRupees(pendingFees), Icons.Default.Payments, accent = CoralRed, containerColor = PastelRed, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricCard("Published Results", "${publishedResults.size}", Icons.Default.Assessment, accent = SunnyYellow, containerColor = PastelYellow, modifier = Modifier.weight(1f))
                StatMetricCard("Reg. Students", "$regStudents", Icons.Default.ManageAccounts, accent = EmeraldGreen, containerColor = PastelGreen, modifier = Modifier.weight(1f))
                StatMetricCard("Reg. Parents", "$regParents", Icons.Default.ManageAccounts, accent = CoralRed, containerColor = PastelRed, modifier = Modifier.weight(1f))
            }
        }
        item {
            Text("Administrative Modules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DeepPlum)
        }
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth >= 600.dp) 3 else 2
                val indexedModules = AdminModule.entries
                    .filter { it != AdminModule.DASHBOARD }
                    .mapIndexed { idx, mod -> idx to mod }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    indexedModules.chunked(cols).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { (idx, mod) ->
                                val swatch = MultiColorSwatches[idx % MultiColorSwatches.size]
                                Card(
                                    modifier = Modifier.weight(1f).clickable { onOpenModule(mod) }.testTag("admin_mod_${mod.name}"),
                                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                                    border = BorderStroke(1.dp, swatch.accent.copy(alpha = 0.28f))
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = swatch.container
                                        ) {
                                            Icon(
                                                mod.icon,
                                                contentDescription = null,
                                                tint = swatch.accent,
                                                modifier = Modifier.padding(8.dp).size(20.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(mod.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = swatch.darkInk)
                                    }
                                }
                            }
                            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item {
            ThoughtBannerCard(
                thought = strings.thoughtOne,
                attribution = "— ${strings.directorLabel}",
                accentColor = RoyalPurple,
                containerColor = PastelPurple
            )
        }
    }
}

@Composable
fun ManageStudentsScreen(
    classes: List<SchoolClass>,
    students: List<StudentPrivate>,
    onBack: () -> Unit,
    onSaveStudent: (StudentPrivate) -> Unit,
    onDeleteStudent: (StudentPrivate) -> Unit,
    onGenerateCode: (StudentPrivate) -> Unit
) {
    BackHandler(onBack = onBack)
    var search by remember { mutableStateOf("") }
    var classFilter by remember { mutableStateOf("") }
    var editingStudent by remember { mutableStateOf<StudentPrivate?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val classOptions = classes.ifEmpty {
        SchoolCatalog.DEFAULT_CLASSES.map { SchoolClass(id = it.id, name = it.name, sortOrder = it.sortOrder.toLong()) }
    }

    val filtered = remember(students, search, classFilter) {
        val q = search.trim().lowercase()
        students.filter { classFilter.isBlank() || it.classId == classFilter }
            .filter {
                q.isBlank() || it.studentName.lowercase().contains(q) ||
                    it.admissionNumber.lowercase().contains(q) || it.rollNumber.lowercase().contains(q)
            }
            .sortedBy { it.studentName.lowercase() }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingStudent = null; showForm = true },
                modifier = Modifier.testTag("admin_add_student_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Student")
            }
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text("Manage Students (${students.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Search name, admission no, or roll no") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = classFilter.isBlank(), onClick = { classFilter = "" }, label = { Text("All") })
                }
                items(classOptions, key = { it.id }) { cls ->
                    FilterChip(selected = classFilter == cls.id, onClick = { classFilter = cls.id }, label = { Text(cls.name) })
                }
            }
            Spacer(Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                EmptyStateBox("No students yet", "Tap + to add a new student record.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { stu ->
                        Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StudentPhotoAvatar(photoBase64 = stu.photoBase64, studentName = stu.studentName)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stu.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${stu.className} (${stu.section}) • Roll ${stu.rollNumber} • Adm ${stu.admissionNumber}", style = MaterialTheme.typography.bodySmall)
                                        Text("Father: ${stu.fatherName} • Mobile: ${stu.parentMobileNumber.ifBlank { stu.mobileNumber }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingStudent = stu; showForm = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit student")
                                    }
                                    IconButton(onClick = { onDeleteStudent(stu) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete student", tint = CrimsonError)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onGenerateCode(stu) },
                                    modifier = Modifier.fillMaxWidth().testTag("gen_code_${stu.id}")
                                ) {
                                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Generate One-Time Verification Code")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        StudentEditorDialog(
            initial = editingStudent,
            classes = classOptions,
            onDismiss = { showForm = false },
            onSave = { student ->
                onSaveStudent(student)
                showForm = false
            }
        )
    }
}

@Composable
private fun StudentEditorDialog(
    initial: StudentPrivate?,
    classes: List<SchoolClass>,
    onDismiss: () -> Unit,
    onSave: (StudentPrivate) -> Unit
) {
    val context = LocalContext.current
    var studentName by remember { mutableStateOf(initial?.studentName ?: "") }
    var fatherName by remember { mutableStateOf(initial?.fatherName ?: "") }
    var motherName by remember { mutableStateOf(initial?.motherName ?: "") }
    var mobile by remember { mutableStateOf(initial?.mobileNumber ?: "") }
    var parentMobile by remember { mutableStateOf(initial?.parentMobileNumber ?: "") }
    var email by remember { mutableStateOf(initial?.emailAddress ?: "") }
    var address by remember { mutableStateOf(initial?.residentialAddress ?: "") }
    var dob by remember { mutableStateOf(initial?.dateOfBirth ?: "") }
    var gender by remember { mutableStateOf(initial?.gender ?: "Male") }
    var classId by remember { mutableStateOf(initial?.classId ?: classes.first().id) }
    var section by remember { mutableStateOf(initial?.section ?: "A") }
    var rollNumber by remember { mutableStateOf(initial?.rollNumber ?: "") }
    var admissionNumber by remember { mutableStateOf(initial?.admissionNumber ?: "") }
    var admissionDate by remember { mutableStateOf(initial?.admissionDate ?: "2026-04-01") }
    var status by remember { mutableStateOf(initial?.academicStatus ?: "active") }
    var photoBase64 by remember { mutableStateOf(initial?.photoBase64 ?: "") }
    var classMenu by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ImageCodec.uriToCompressedBase64(context, uri, maxDimension = 300).onSuccess { photoBase64 = it }
        }
    }
    val selectedClassName = classes.firstOrNull { it.id == classId }?.name ?: "Class"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Student" else "Edit Student") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudentPhotoAvatar(photoBase64 = photoBase64.ifBlank { null }, studentName = studentName.ifBlank { "S" })
                    Spacer(Modifier.width(10.dp))
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(if (photoBase64.isBlank()) "Upload Photo" else "Change Photo")
                    }
                }
                OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Full Name *") }, singleLine = true)
                OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father's Name *") }, singleLine = true)
                OutlinedTextField(value = motherName, onValueChange = { motherName = it }, label = { Text("Mother's Name *") }, singleLine = true)
                Box {
                    OutlinedTextField(value = selectedClassName, onValueChange = {}, readOnly = true, label = { Text("Class *") }, modifier = Modifier.fillMaxWidth())
                    Box(Modifier.matchParentSize().clickable { classMenu = true })
                    DropdownMenu(expanded = classMenu, onDismissRequest = { classMenu = false }) {
                        classes.forEach { cls ->
                            DropdownMenuItem(text = { Text(cls.name) }, onClick = { classId = cls.id; classMenu = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rollNumber, onValueChange = { rollNumber = it }, label = { Text("Roll No *") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = admissionNumber, onValueChange = { admissionNumber = it }, label = { Text("Admission Number *") }, singleLine = true)
                OutlinedTextField(value = admissionDate, onValueChange = { admissionDate = it }, label = { Text("Admission Date") }, singleLine = true)
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Student Mobile") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                OutlinedTextField(value = parentMobile, onValueChange = { parentMobile = it }, label = { Text("Parent/Guardian Mobile") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, singleLine = true)
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Male", "Female", "Other").forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                    }
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Residential Address") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("active", "inactive", "transferred").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (initial ?: StudentPrivate()).copy(
                            studentName = studentName,
                            fatherName = fatherName,
                            motherName = motherName,
                            mobileNumber = mobile,
                            parentMobileNumber = parentMobile,
                            emailAddress = email,
                            residentialAddress = address,
                            dateOfBirth = dob,
                            gender = gender,
                            classId = classId,
                            className = selectedClassName,
                            section = section,
                            rollNumber = rollNumber,
                            admissionNumber = admissionNumber,
                            admissionDate = admissionDate,
                            photoBase64 = photoBase64,
                            academicStatus = status
                        )
                    )
                },
                enabled = studentName.isNotBlank() && fatherName.isNotBlank() && motherName.isNotBlank() && rollNumber.isNotBlank() && admissionNumber.isNotBlank()
            ) { Text("Save Student") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ManageFeesScreen(
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    students: List<StudentPrivate>,
    feeAccounts: List<FeeAccount>,
    feeTransactions: List<FeeTransaction>,
    feeCategories: List<FeeCategory>,
    onBack: () -> Unit,
    onSaveCategory: (FeeCategory) -> Unit,
    onUpdateFeeStructure: (StudentPrivate, Double, Double, Double, Double, Double, Double, Double) -> Unit,
    onRecordPayment: (StudentPrivate, Double, String, String, String, String) -> Unit,
    onEditTransaction: (FeeTransaction, Double, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    var search by remember { mutableStateOf("") }
    var paymentStudent by remember { mutableStateOf<StudentPrivate?>(null) }
    var structureStudent by remember { mutableStateOf<StudentPrivate?>(null) }
    var editingTx by remember { mutableStateOf<FeeTransaction?>(null) }
    var showClassTemplates by remember { mutableStateOf(false) }

    val feeMap = remember(feeAccounts) { feeAccounts.associateBy { it.studentId } }
    val totalCollected = feeAccounts.sumOf { it.totalPaidFees }
    val totalPending = feeAccounts.sumOf { it.pendingFees }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Text("Fee Management", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { showClassTemplates = !showClassTemplates }) {
                    Text(if (showClassTemplates) "Student Ledgers" else "Class Fee Setup")
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricCard("Collected Fees", formatRupees(totalCollected), Icons.Default.Payments, accent = EmeraldGreen, containerColor = PastelGreen, modifier = Modifier.weight(1f))
                StatMetricCard("Pending Fees", formatRupees(totalPending), Icons.Default.Payments, accent = CoralRed, containerColor = PastelRed, modifier = Modifier.weight(1f))
            }
        }
        if (showClassTemplates) {
            item {
                ClassFeeTemplateSection(classes = classes, categories = feeCategories, session = settings.activeSessionName, onSave = onSaveCategory)
            }
        } else {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search student or admission number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val filtered = students.filter {
                search.isBlank() || it.studentName.lowercase().contains(search.lowercase()) ||
                    it.admissionNumber.lowercase().contains(search.lowercase())
            }
            items(filtered, key = { it.id }) { stu ->
                val acc = feeMap[stu.id]
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${stu.studentName} (${stu.className})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Adm: ${stu.admissionNumber} • Net: ${formatRupees((acc?.totalAnnualFees ?: 0.0) - (acc?.discount ?: 0.0))} • Paid: ${formatRupees(acc?.totalPaidFees ?: 0.0)} • Pending: ${formatRupees(acc?.pendingFees ?: 0.0)}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { paymentStudent = stu }, modifier = Modifier.weight(1f)) {
                                Text("Add Payment")
                            }
                            OutlinedButton(onClick = { structureStudent = stu }, modifier = Modifier.weight(1f)) {
                                Text("Fee Breakdown")
                            }
                        }
                    }
                }
            }

            if (feeTransactions.isNotEmpty()) {
                item {
                    Text("Recent Fee Transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(feeTransactions.take(20), key = { it.id }) { tx ->
                    val acc = feeMap[tx.studentId]
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tx.studentName} • ${formatRupees(tx.amountPaid)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${tx.receiptNumber} • ${tx.paymentMethod} • ${tx.paymentDate}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { editingTx = tx }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit transaction")
                            }
                            if (acc != null) {
                                IconButton(onClick = {
                                    val entry = acc.parsedTransactions.firstOrNull { it.receiptNumber == tx.receiptNumber }
                                        ?: com.example.data.model.FeeTransactionEntry(tx.receiptNumber, tx.amountPaid, tx.paymentDate, tx.paymentMethod, tx.transactionId, tx.description)
                                    PdfGenerator.generateFeeReceiptPdf(context, settings, acc, entry)
                                        .onSuccess { uri -> PdfGenerator.openOrSharePdf(context, uri, "Fee Receipt ${tx.receiptNumber}") }
                                }) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = "Receipt PDF")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    paymentStudent?.let { stu ->
        RecordPaymentDialog(
            student = stu,
            onDismiss = { paymentStudent = null },
            onSubmit = { amt, date, method, txId, desc ->
                onRecordPayment(stu, amt, date, method, txId, desc)
                paymentStudent = null
            }
        )
    }

    structureStudent?.let { stu ->
        FeeStructureDialog(
            student = stu,
            existing = feeMap[stu.id],
            onDismiss = { structureStudent = null },
            onSubmit = { adm, tui, exm, bok, trn, oth, disc ->
                onUpdateFeeStructure(stu, adm, tui, exm, bok, trn, oth, disc)
                structureStudent = null
            }
        )
    }

    editingTx?.let { tx ->
        EditTransactionDialog(
            tx = tx,
            onDismiss = { editingTx = null },
            onSubmit = { amt, date, method, ref, desc ->
                onEditTransaction(tx, amt, date, method, ref, desc)
                editingTx = null
            }
        )
    }
}

@Composable
private fun ClassFeeTemplateSection(
    classes: List<SchoolClass>,
    categories: List<FeeCategory>,
    session: String,
    onSave: (FeeCategory) -> Unit
) {
    val catMap = categories.associateBy { it.classId }
    val classList = classes.ifEmpty {
        SchoolCatalog.DEFAULT_CLASSES.map { SchoolClass(id = it.id, name = it.name, sortOrder = it.sortOrder.toLong()) }
    }
    var selectedCls by remember { mutableStateOf(classList.first()) }
    val existing = catMap[selectedCls.id]
    var admission by remember(selectedCls.id, existing) { mutableStateOf((existing?.admissionFees ?: 2000.0).toString()) }
    var tuition by remember(selectedCls.id, existing) { mutableStateOf((existing?.tuitionFees ?: 14000.0).toString()) }
    var exam by remember(selectedCls.id, existing) { mutableStateOf((existing?.examinationFees ?: 1500.0).toString()) }
    var books by remember(selectedCls.id, existing) { mutableStateOf((existing?.bookFees ?: 2000.0).toString()) }
    var transport by remember(selectedCls.id, existing) { mutableStateOf((existing?.transportFees ?: 0.0).toString()) }
    var other by remember(selectedCls.id, existing) { mutableStateOf((existing?.otherCharges ?: 0.0).toString()) }

    SectionCard(title = "Class Fee Template ($session)") {
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(classList, key = { it.id }) { cls ->
                FilterChip(selected = selectedCls.id == cls.id, onClick = { selectedCls = cls }, label = { Text(cls.name) })
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = admission, onValueChange = { admission = it }, label = { Text("Admission Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = tuition, onValueChange = { tuition = it }, label = { Text("Tuition Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = exam, onValueChange = { exam = it }, label = { Text("Examination Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = books, onValueChange = { books = it }, label = { Text("Book Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = transport, onValueChange = { transport = it }, label = { Text("Transport Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = other, onValueChange = { other = it }, label = { Text("Other Charges") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                onSave(
                    FeeCategory(
                        classId = selectedCls.id,
                        className = selectedCls.name,
                        academicSession = session,
                        admissionFees = admission.toDoubleOrNull() ?: 0.0,
                        tuitionFees = tuition.toDoubleOrNull() ?: 0.0,
                        examinationFees = exam.toDoubleOrNull() ?: 0.0,
                        bookFees = books.toDoubleOrNull() ?: 0.0,
                        transportFees = transport.toDoubleOrNull() ?: 0.0,
                        otherCharges = other.toDoubleOrNull() ?: 0.0
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save ${selectedCls.name} Fee Structure") }
    }
}

@Composable
private fun RecordPaymentDialog(
    student: StudentPrivate,
    onDismiss: () -> Unit,
    onSubmit: (Double, String, String, String, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("2026-12-17") }
    var method by remember { mutableStateOf("UPI") }
    var txId by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("Tuition Fee Installment") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Fee Payment — ${student.studentName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount Paid (Rs.) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Payment Date (YYYY-MM-DD)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchoolCatalog.PAYMENT_METHODS.take(3).forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(value = txId, onValueChange = { txId = it }, label = { Text("Transaction ID (auto if blank)") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Payment Description") }, singleLine = true)
            }
        },
        confirmButton = {
            val amt = amount.toDoubleOrNull() ?: 0.0
            Button(onClick = { onSubmit(amt, date, method, txId, desc) }, enabled = amt > 0.0) { Text("Save & Issue Receipt") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FeeStructureDialog(
    student: StudentPrivate,
    existing: FeeAccount?,
    onDismiss: () -> Unit,
    onSubmit: (Double, Double, Double, Double, Double, Double, Double) -> Unit
) {
    var admission by remember { mutableStateOf((existing?.admissionFees ?: 0.0).toString()) }
    var tuition by remember { mutableStateOf((existing?.tuitionFees ?: 0.0).toString()) }
    var exam by remember { mutableStateOf((existing?.examinationFees ?: 0.0).toString()) }
    var books by remember { mutableStateOf((existing?.bookFees ?: 0.0).toString()) }
    var transport by remember { mutableStateOf((existing?.transportFees ?: 0.0).toString()) }
    var other by remember { mutableStateOf((existing?.otherCharges ?: 0.0).toString()) }
    var discount by remember { mutableStateOf((existing?.discount ?: 0.0).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fee Breakdown — ${student.studentName}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = admission, onValueChange = { admission = it }, label = { Text("Admission Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = tuition, onValueChange = { tuition = it }, label = { Text("Tuition Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = exam, onValueChange = { exam = it }, label = { Text("Examination Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = books, onValueChange = { books = it }, label = { Text("Book Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = transport, onValueChange = { transport = it }, label = { Text("Transport Fees") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = other, onValueChange = { other = it }, label = { Text("Other Charges") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(
                    admission.toDoubleOrNull() ?: 0.0,
                    tuition.toDoubleOrNull() ?: 0.0,
                    exam.toDoubleOrNull() ?: 0.0,
                    books.toDoubleOrNull() ?: 0.0,
                    transport.toDoubleOrNull() ?: 0.0,
                    other.toDoubleOrNull() ?: 0.0,
                    discount.toDoubleOrNull() ?: 0.0
                )
            }) { Text("Update Fee Structure") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditTransactionDialog(
    tx: FeeTransaction,
    onDismiss: () -> Unit,
    onSubmit: (Double, String, String, String, String) -> Unit
) {
    var amount by remember { mutableStateOf(tx.amountPaid.toString()) }
    var date by remember { mutableStateOf(tx.paymentDate) }
    var method by remember { mutableStateOf(tx.paymentMethod) }
    var ref by remember { mutableStateOf(tx.transactionId) }
    var desc by remember { mutableStateOf(tx.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Transaction ${tx.receiptNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount Paid") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Payment Date") })
                OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Payment Method") })
                OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Transaction Ref") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
            }
        },
        confirmButton = {
            val amt = amount.toDoubleOrNull() ?: 0.0
            Button(onClick = { onSubmit(amt, date, method, ref, desc) }, enabled = amt > 0.0) { Text("Save") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
