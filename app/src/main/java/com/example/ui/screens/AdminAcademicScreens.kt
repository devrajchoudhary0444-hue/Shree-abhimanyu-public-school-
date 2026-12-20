package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Unpublished
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ClassSubject
import com.example.data.model.ExamSubjectConfig
import com.example.data.model.Examination
import com.example.data.model.SchoolCatalog
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StudentMark
import com.example.data.model.StudentPrivate
import com.example.data.model.SubjectItem
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import java.util.Locale

@Composable
fun ManageSubjectsScreen(
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    classSubjects: List<ClassSubject>,
    onBack: () -> Unit,
    onSaveSubject: (SubjectItem) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onAssignClassSubject: (classId: String, className: String, SubjectItem, maxMarks: Long, passingMarks: Long) -> Unit,
    onDeleteClassSubject: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var editing by remember { mutableStateOf<SubjectItem?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var selectedClassId by remember { mutableStateOf(classes.firstOrNull()?.id ?: SchoolCatalog.DEFAULT_CLASSES.first().id) }
    var assignMax by remember { mutableStateOf("100") }
    var assignPass by remember { mutableStateOf("33") }

    val classList = classes.ifEmpty {
        SchoolCatalog.DEFAULT_CLASSES.map { SchoolClass(id = it.id, name = it.name, sortOrder = it.sortOrder.toLong()) }
    }
    val selectedClassName = classList.firstOrNull { it.id == selectedClassId }?.name ?: "Class"

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showCreate = true },
                modifier = Modifier.testTag("add_subject_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Subject")
            }
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Text("Manage Subjects & Class Mapping", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            item {
                SectionCard(title = "All Subjects (${subjects.size})") {
                    if (subjects.isEmpty()) {
                        Text("No subjects added yet. Tap + to create subjects like Mathematics, Science, Hindi, English.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        subjects.forEach { sub ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sub.subjectName} (${sub.subjectCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Default Max: ${sub.defaultMaxMarks} • Pass: ${sub.defaultPassingMarks}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { editing = sub; showCreate = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit subject")
                                }
                                IconButton(onClick = { onDeleteSubject(sub.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete subject", tint = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Assign Subjects to Class") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(classList, key = { it.id }) { cls ->
                            FilterChip(selected = selectedClassId == cls.id, onClick = { selectedClassId = cls.id }, label = { Text(cls.name) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = assignMax, onValueChange = { assignMax = it }, label = { Text("Max Marks") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = assignPass, onValueChange = { assignPass = it }, label = { Text("Passing Marks") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    subjects.forEach { sub ->
                        val assigned = classSubjects.firstOrNull { it.classId == selectedClassId && it.subjectId == sub.id }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sub.subjectName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            if (assigned != null) {
                                Text("${assigned.maxMarks}/${assigned.passingMarks}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                IconButton(onClick = { onDeleteClassSubject(assigned.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Unassign", tint = CrimsonError)
                                }
                            } else {
                                OutlinedButton(onClick = {
                                    onAssignClassSubject(
                                        selectedClassId,
                                        selectedClassName,
                                        sub,
                                        assignMax.toLongOrNull() ?: sub.defaultMaxMarks,
                                        assignPass.toLongOrNull() ?: sub.defaultPassingMarks
                                    )
                                }) { Text("Assign") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf(editing?.subjectName ?: "") }
        var code by remember { mutableStateOf(editing?.subjectCode ?: "") }
        var maxM by remember { mutableStateOf((editing?.defaultMaxMarks ?: 100L).toString()) }
        var passM by remember { mutableStateOf((editing?.defaultPassingMarks ?: 33L).toString()) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(if (editing == null) "Add Subject" else "Edit Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name *") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Subject Code (e.g. MATH)") }, singleLine = true)
                    OutlinedTextField(value = maxM, onValueChange = { maxM = it }, label = { Text("Default Max Marks") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = passM, onValueChange = { passM = it }, label = { Text("Default Passing Marks") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSubject(
                            (editing ?: SubjectItem()).copy(
                                subjectName = name,
                                subjectCode = code,
                                defaultMaxMarks = maxM.toLongOrNull() ?: 100L,
                                defaultPassingMarks = passM.toLongOrNull() ?: 33L
                            )
                        )
                        showCreate = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { OutlinedButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ManageExamsAndMarksScreen(
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    classSubjects: List<ClassSubject>,
    students: List<StudentPrivate>,
    examinations: List<Examination>,
    selectedExamMarks: List<StudentMark>,
    onSelectExamForMarks: (String) -> Unit,
    onBack: () -> Unit,
    onSaveExam: (Examination, List<ExamSubjectConfig>) -> Unit,
    onDeleteExam: (String) -> Unit,
    onPublishExam: (Examination, Boolean) -> Unit,
    onSaveStudentMarks: (Examination, StudentPrivate, Map<String, Double>, String, String, String, Boolean) -> Unit,
    onDeleteMark: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showCreateExam by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<Examination?>(null) }
    var activeMarksExam by remember { mutableStateOf<Examination?>(null) }
    var marksEntryStudent by remember { mutableStateOf<StudentPrivate?>(null) }

    val classOptions = classes.ifEmpty {
        SchoolCatalog.DEFAULT_CLASSES.map { SchoolClass(id = it.id, name = it.name, sortOrder = it.sortOrder.toLong()) }
    }

    if (activeMarksExam != null) {
        val exam = examinations.firstOrNull { it.id == activeMarksExam!!.id } ?: activeMarksExam!!
        LaunchedEffect(exam.id) { onSelectExamForMarks(exam.id) }
        val classStudents = students.filter { it.classId == exam.classId }.sortedBy { it.rollNumber }

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { activeMarksExam = null }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${exam.examName} — Marks Entry", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${exam.className} • ${exam.examDate} • ${if (exam.published) "PUBLISHED" else "DRAFT"}", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = { onPublishExam(exam, !exam.published) }) {
                    Icon(if (exam.published) Icons.Default.Unpublished else Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (exam.published) "Unpublish" else "Publish")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (classStudents.isEmpty()) {
                EmptyStateBox("No students in ${exam.className}", "Add students to ${exam.className} first before entering marks.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(classStudents, key = { it.id }) { stu ->
                        val stuMarks = selectedExamMarks.filter { it.studentId == stu.id }
                        val totalObt = stuMarks.sumOf { it.obtainedMarks }
                        val totalMax = stuMarks.sumOf { it.maxMarks }
                        val pct = if (totalMax > 0) (totalObt / totalMax) * 100.0 else 0.0
                        Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${stu.studentName} (Roll ${stu.rollNumber})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (stuMarks.isEmpty()) {
                                            Text("Marks not entered yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            Text(
                                                String.format(Locale.US, "Total: %.1f / %.1f (%.1f%% • Grade %s)", totalObt, totalMax, pct, SchoolCatalog.calculateGrade(pct)),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EmeraldSuccess,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Button(onClick = { marksEntryStudent = stu }) {
                                        Text(if (stuMarks.isEmpty()) "Enter Marks" else "Edit Marks")
                                    }
                                }
                                if (stuMarks.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    stuMarks.forEach { m ->
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text("${m.subjectName}: ${m.obtainedMarks}/${m.maxMarks} (${m.grade})", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { onDeleteMark(m.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete mark", tint = CrimsonError, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        marksEntryStudent?.let { stu ->
            StudentMarksDialog(
                exam = exam,
                student = stu,
                existingMarks = selectedExamMarks.filter { it.studentId == stu.id },
                onDismiss = { marksEntryStudent = null },
                onSave = { obtainedMap, remarks, suggestions, confidential, publishable ->
                    onSaveStudentMarks(exam, stu, obtainedMap, remarks, suggestions, confidential, publishable)
                    marksEntryStudent = null
                }
            )
        }
        return
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingExam = null; showCreateExam = true },
                modifier = Modifier.testTag("add_exam_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Examination")
            }
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text("Examinations & Results (${examinations.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            if (examinations.isEmpty()) {
                EmptyStateBox("No examinations created", "Tap + to create Unit Test 1, Half Yearly, Annual, or any custom examination.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(examinations, key = { it.id }) { exam ->
                        Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exam.examName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${exam.className} • Date: ${exam.examDate} • ${exam.parsedSubjects.size} Subjects", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (exam.published) EmeraldContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (exam.published) "PUBLISHED" else "DRAFT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (exam.published) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { activeMarksExam = exam }, modifier = Modifier.weight(1f)) {
                                        Text("Marks Entry")
                                    }
                                    OutlinedButton(onClick = { onPublishExam(exam, !exam.published) }, modifier = Modifier.weight(1f)) {
                                        Text(if (exam.published) "Unpublish" else "Publish")
                                    }
                                    IconButton(onClick = { editingExam = exam; showCreateExam = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit exam")
                                    }
                                    IconButton(onClick = { onDeleteExam(exam.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete exam", tint = CrimsonError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateExam) {
        ExamEditorDialog(
            initial = editingExam,
            defaultSession = settings.activeSessionName,
            classes = classOptions,
            subjects = subjects,
            classSubjects = classSubjects,
            onDismiss = { showCreateExam = false },
            onSave = { exam, cfgs ->
                onSaveExam(exam, cfgs)
                showCreateExam = false
            }
        )
    }
}

@Composable
private fun ExamEditorDialog(
    initial: Examination?,
    defaultSession: String,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    classSubjects: List<ClassSubject>,
    onDismiss: () -> Unit,
    onSave: (Examination, List<ExamSubjectConfig>) -> Unit
) {
    var examName by remember { mutableStateOf(initial?.examName ?: "Unit Test 1") }
    var classId by remember { mutableStateOf(initial?.classId ?: classes.first().id) }
    var examDate by remember { mutableStateOf(initial?.examDate ?: "2026-12-20") }
    var session by remember { mutableStateOf(initial?.academicSession ?: defaultSession) }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var classMenu by remember { mutableStateOf(false) }

    val selectedClassName = classes.firstOrNull { it.id == classId }?.name ?: "Class"
    val availableSubjects = remember(classId, subjects, classSubjects) {
        val mapped = classSubjects.filter { it.classId == classId }
        if (mapped.isNotEmpty()) {
            mapped.map { ExamSubjectConfig(it.subjectId, it.subjectName, it.maxMarks.toDouble(), it.passingMarks.toDouble()) }
        } else if (subjects.isNotEmpty()) {
            subjects.map { ExamSubjectConfig(it.id, it.subjectName, it.defaultMaxMarks.toDouble(), it.defaultPassingMarks.toDouble()) }
        } else {
            listOf(
                ExamSubjectConfig("hindi", "Hindi", 100.0, 33.0),
                ExamSubjectConfig("english", "English", 100.0, 33.0),
                ExamSubjectConfig("math", "Mathematics", 100.0, 33.0),
                ExamSubjectConfig("science", "Science", 100.0, 33.0),
                ExamSubjectConfig("sst", "Social Studies", 100.0, 33.0)
            )
        }
    }

    val selectedMap = remember(initial, availableSubjects) {
        mutableStateMapOf<String, Boolean>().apply {
            val existingIds = initial?.parsedSubjects?.map { it.subjectId }?.toSet()
            availableSubjects.forEach { cfg ->
                put(cfg.subjectId, existingIds?.contains(cfg.subjectId) ?: true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Examination" else "Edit Examination") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SchoolCatalog.EXAM_TEMPLATES) { preset ->
                        FilterChip(selected = examName == preset, onClick = { examName = preset }, label = { Text(preset) })
                    }
                }
                OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Examination Name *") }, singleLine = true)
                Box {
                    OutlinedTextField(value = selectedClassName, onValueChange = {}, readOnly = true, label = { Text("Class *") }, modifier = Modifier.fillMaxWidth())
                    Box(Modifier.matchParentSize().clickable { classMenu = true })
                    DropdownMenu(expanded = classMenu, onDismissRequest = { classMenu = false }) {
                        classes.forEach { cls ->
                            DropdownMenuItem(text = { Text(cls.name) }, onClick = { classId = cls.id; classMenu = false })
                        }
                    }
                }
                OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Examination Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(value = session, onValueChange = { session = it }, label = { Text("Academic Session") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                Text("Select Subjects:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                availableSubjects.forEach { cfg ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = selectedMap[cfg.subjectId] == true,
                            onCheckedChange = { selectedMap[cfg.subjectId] = it }
                        )
                        Text("${cfg.subjectName} (Max ${cfg.maxMarks.toInt()} / Pass ${cfg.passingMarks.toInt()})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            val chosen = availableSubjects.filter { selectedMap[it.subjectId] == true }
            Button(
                onClick = {
                    onSave(
                        (initial ?: Examination()).copy(
                            examName = examName,
                            classId = classId,
                            className = selectedClassName,
                            examDate = examDate,
                            academicSession = session,
                            description = description
                        ),
                        chosen
                    )
                },
                enabled = examName.isNotBlank() && chosen.isNotEmpty()
            ) { Text("Save Exam") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun StudentMarksDialog(
    exam: Examination,
    student: StudentPrivate,
    existingMarks: List<StudentMark>,
    onDismiss: () -> Unit,
    onSave: (Map<String, Double>, String, String, String, Boolean) -> Unit
) {
    val existingMap = existingMarks.associateBy { it.subjectId }
    val inputs = remember(exam.id, student.id) {
        mutableStateMapOf<String, String>().apply {
            exam.parsedSubjects.forEach { cfg ->
                val prev = existingMap[cfg.subjectId]?.obtainedMarks
                put(cfg.subjectId, prev?.toString() ?: "")
            }
        }
    }
    var remarks by remember { mutableStateOf(existingMarks.firstOrNull()?.teacherRemarks ?: "") }
    var suggestions by remember { mutableStateOf(existingMarks.firstOrNull()?.improvementSuggestions ?: "") }
    var confidential by remember { mutableStateOf("") }
    var publishable by remember { mutableStateOf(existingMarks.firstOrNull()?.publishRemarks ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Marks — ${student.studentName} (Roll ${student.rollNumber})") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                exam.parsedSubjects.forEach { cfg ->
                    val valStr = inputs[cfg.subjectId] ?: ""
                    OutlinedTextField(
                        value = valStr,
                        onValueChange = { inputs[cfg.subjectId] = it; validationError = null },
                        label = { Text("${cfg.subjectName} (Max ${cfg.maxMarks.toInt()}, Pass ${cfg.passingMarks.toInt()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Teacher Remarks") })
                OutlinedTextField(value = suggestions, onValueChange = { suggestions = it }, label = { Text("Improvement Suggestions") })
                OutlinedTextField(value = confidential, onValueChange = { confidential = it }, label = { Text("Confidential Admin/Teacher Notes (Never Published)") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = publishable, onCheckedChange = { publishable = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Include remarks in published report card", style = MaterialTheme.typography.bodySmall)
                }
                if (validationError != null) {
                    Text(validationError!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = mutableMapOf<String, Double>()
                for (cfg in exam.parsedSubjects) {
                    val raw = inputs[cfg.subjectId]?.trim() ?: ""
                    if (raw.isNotEmpty()) {
                        val num = raw.toDoubleOrNull()
                        if (num == null || num < 0.0 || num > cfg.maxMarks) {
                            validationError = "${cfg.subjectName} marks must be between 0 and ${cfg.maxMarks.toInt()}."
                            return@Button
                        }
                        parsed[cfg.subjectId] = num
                    }
                }
                if (parsed.isEmpty()) {
                    validationError = "Enter marks for at least one subject."
                    return@Button
                }
                onSave(parsed, remarks, suggestions, confidential, publishable)
            }) { Text("Save Marks") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
