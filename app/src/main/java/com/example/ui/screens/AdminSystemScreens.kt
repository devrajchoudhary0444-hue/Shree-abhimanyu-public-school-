package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.ImageCodec
import com.example.data.model.AcademicSession
import com.example.data.model.ActivityLog
import com.example.data.model.SchoolCatalog
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StudentParentLink
import com.example.data.model.StudentPrivate
import com.example.data.model.UploadedMedia
import com.example.data.model.UserAccount
import com.example.data.model.VerificationCode
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess

@Composable
fun ManageClassesAdminScreen(
    classes: List<SchoolClass>,
    onBack: () -> Unit,
    onUploadClassBanner: (classId: String, className: String, base64: String) -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    var targetClass by remember { mutableStateOf<SchoolClass?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val cls = targetClass
        if (uri != null && cls != null) {
            ImageCodec.uriToCompressedBase64(context, uri, maxDimension = 480).onSuccess { b64 ->
                onUploadClassBanner(cls.id, cls.name, b64)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text("Manage Classes (14)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        items(classes, key = { it.id }) { cls ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cls.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Section ${cls.sectionDefault} • ${cls.studentCount} Students", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = {
                        targetClass = cls
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Class Image") }
                }
            }
        }
    }
}

@Composable
fun ManageLinksAndCodesScreen(
    students: List<StudentPrivate>,
    users: List<UserAccount>,
    links: List<StudentParentLink>,
    codes: List<VerificationCode>,
    onBack: () -> Unit,
    onGenerateCode: (StudentPrivate, String) -> Unit,
    onDirectLink: (UserAccount, StudentPrivate) -> Unit,
    onRevokeLink: (StudentParentLink) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedUser by remember { mutableStateOf(users.firstOrNull { it.role != "admin" }) }
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var userMenu by remember { mutableStateOf(false) }
    var studentMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text("Student-Parent Links & Codes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        item {
            SectionCard(title = "Direct Admin Linking") {
                if (users.isEmpty() || students.isEmpty()) {
                    Text("Requires at least one registered user and one student record.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Box {
                        OutlinedTextField(
                            value = selectedUser?.let { "${it.fullName} (${it.role})" } ?: "Select User",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Registered User") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(Modifier.matchParentSize().clickable { userMenu = true })
                        DropdownMenu(expanded = userMenu, onDismissRequest = { userMenu = false }) {
                            users.forEach { u ->
                                DropdownMenuItem(text = { Text("${u.fullName} (${u.mobileNumber})") }, onClick = { selectedUser = u; userMenu = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedTextField(
                            value = selectedStudent?.let { "${it.studentName} (${it.className})" } ?: "Select Student",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Student Record") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(Modifier.matchParentSize().clickable { studentMenu = true })
                        DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                            students.forEach { s ->
                                DropdownMenuItem(text = { Text("${s.studentName} - ${s.admissionNumber}") }, onClick = { selectedStudent = s; studentMenu = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { if (selectedUser != null && selectedStudent != null) onDirectLink(selectedUser!!, selectedStudent!!) },
                            enabled = selectedUser != null && selectedStudent != null,
                            modifier = Modifier.weight(1f)
                        ) { Text("Link Directly") }
                        OutlinedButton(
                            onClick = { if (selectedStudent != null) onGenerateCode(selectedStudent!!, "any") },
                            enabled = selectedStudent != null,
                            modifier = Modifier.weight(1f)
                        ) { Text("Generate Code") }
                    }
                }
            }
        }
        item {
            Text("One-Time Verification Codes (${codes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(codes, key = { it.id }) { vc ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${vc.id} • ${vc.studentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Adm: ${vc.admissionNumber} • Role: ${vc.targetRole}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = if (vc.used) "USED" else "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (vc.used) MaterialTheme.colorScheme.onSurfaceVariant else EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        item {
            Text("Active & Revoked Links (${links.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(links, key = { it.id }) { link ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${link.studentName} (${link.className})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Role: ${link.linkRole} • Status: ${link.linkStatus} • Code: ${link.verificationCode}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (link.linkStatus == "verified") {
                        OutlinedButton(onClick = { onRevokeLink(link) }) { Text("Revoke") }
                    }
                }
            }
        }
    }
}

@Composable
fun ManageUsersAdminScreen(
    users: List<UserAccount>,
    onBack: () -> Unit,
    onUpdateStatus: (userId: String, status: String) -> Unit
) {
    BackHandler(onBack = onBack)
    var search by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Registered Users (${users.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text("Search name, mobile, or email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        val filtered = users.filter {
            search.isBlank() || it.fullName.lowercase().contains(search.lowercase()) ||
                it.mobileNumber.contains(search) || it.emailAddress.lowercase().contains(search.lowercase())
        }
        if (filtered.isEmpty()) {
            EmptyStateBox("No registered users", "Registered Student and Parent accounts appear here.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { u ->
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${u.fullName} (${u.role.uppercase()})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Mobile: ${u.mobileNumber} • Email: ${u.emailAddress}", style = MaterialTheme.typography.bodySmall)
                            Text("Status: ${u.accountStatus} • Verification: ${u.verificationStatus} • Linked: ${u.linkedStudentIds.size}", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("active", "suspended", "deactivated").forEach { st ->
                                    FilterChip(
                                        selected = u.accountStatus == st,
                                        onClick = { onUpdateStatus(u.userId, st) },
                                        label = { Text(st) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolMediaAdminScreen(
    mediaList: List<UploadedMedia>,
    onBack: () -> Unit,
    onUploadMedia: (title: String, category: String, classId: String, base64: String) -> Unit,
    onDeleteMedia: (String) -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    var category by remember { mutableStateOf("logo") }
    var title by remember { mutableStateOf("School Official Asset") }
    var previewBase64 by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ImageCodec.uriToCompressedBase64(context, uri, maxDimension = 480).onSuccess { previewBase64 = it }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text("School Images & Branding", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        item {
            SectionCard(title = "Upload & Preview Image") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("logo", "splash", "dashboard", "gallery")) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.uppercase()) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Image Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Image")
                    }
                    Button(
                        onClick = {
                            previewBase64?.let {
                                onUploadMedia(title, category, "", it)
                                previewBase64 = null
                            }
                        },
                        enabled = previewBase64 != null,
                        modifier = Modifier.weight(1f)
                    ) { Text("Save & Apply") }
                }
                previewBase64?.let { b64 ->
                    val bmp = remember(b64) { ImageCodec.decodeBase64ToImageBitmap(b64) }
                    if (bmp != null) {
                        Spacer(Modifier.height(10.dp))
                        Image(bitmap = bmp, contentDescription = "Preview", modifier = Modifier.fillMaxWidth().height(160.dp), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
        items(mediaList, key = { it.id }) { m ->
            val bmp = remember(m.imageBase64) { ImageCodec.decodeBase64ToImageBitmap(m.imageBase64) }
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (bmp != null) {
                        Image(bitmap = bmp, contentDescription = m.title, modifier = Modifier.size(56.dp), contentScale = ContentScale.Crop)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Category: ${m.category}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteMedia(m.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete image", tint = CrimsonError)
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolSettingsAndSecurityScreen(
    mode: AdminModule,
    settings: SchoolSettings,
    sessions: List<AcademicSession>,
    logs: List<ActivityLog>,
    onBack: () -> Unit,
    onUpdateSettings: (String, String, String, String) -> Unit,
    onSaveSession: (String, String, String, Boolean) -> Unit,
    onChangeAdminPassword: (String, String) -> Unit,
    onAuthorizeAdmin: (String, String) -> Unit,
    onExportBackup: ((String) -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)
    var schoolName by remember(settings) { mutableStateOf(settings.schoolName) }
    var shortName by remember(settings) { mutableStateOf(settings.shortName) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var activeSession by remember(settings) { mutableStateOf(settings.activeSessionName) }

    var curPass by remember { mutableStateOf("") }
    var nextPass by remember { mutableStateOf("") }
    var extraUid by remember { mutableStateOf("") }
    var extraEmail by remember { mutableStateOf("") }
    var exportedJson by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text(mode.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        when (mode) {
            AdminModule.SETTINGS -> item {
                SectionCard(title = "School Identity & Active Session") {
                    OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("Full School Name") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = shortName, onValueChange = { shortName = it }, label = { Text("Short Name") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("School Address") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = activeSession, onValueChange = { activeSession = it }, label = { Text("Active Session") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { onUpdateSettings(schoolName, shortName, address, activeSession) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Save School Settings")
                    }
                }
            }
            AdminModule.SECURITY -> item {
                SectionCard(title = "Change Super Admin Password") {
                    OutlinedTextField(value = curPass, onValueChange = { curPass = it }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = nextPass, onValueChange = { nextPass = it }, label = { Text("New Password (min 8 chars)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { onChangeAdminPassword(curPass, nextPass); curPass = ""; nextPass = "" }, enabled = curPass.isNotBlank() && nextPass.length >= 8, modifier = Modifier.fillMaxWidth()) {
                        Text("Update Admin Password")
                    }
                }
                Spacer(Modifier.height(12.dp))
                SectionCard(title = "Authorize Secondary Admin UID (Owner Only)") {
                    OutlinedTextField(value = extraUid, onValueChange = { extraUid = it }, label = { Text("Firebase Auth UID") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = extraEmail, onValueChange = { extraEmail = it }, label = { Text("Admin Email") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { onAuthorizeAdmin(extraUid, extraEmail); extraUid = ""; extraEmail = "" }, enabled = extraUid.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        Text("Grant Admin Access")
                    }
                }
            }
            AdminModule.BACKUP -> item {
                SectionCard(title = "Database Backup & Snapshot") {
                    Text("Export a complete JSON snapshot of school settings, classes, students, fees, subjects, exams, and published results.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { onExportBackup { exportedJson = it } }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Backup JSON")
                    }
                    exportedJson?.let { json ->
                        Spacer(Modifier.height(10.dp))
                        Text(json.take(1600), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            AdminModule.LOGS -> {
                if (logs.isEmpty()) {
                    item { EmptyStateBox("No audit logs yet", "Immutable activity logs record student, fee, exam, and linking operations.") }
                } else {
                    items(logs, key = { it.id }) { log ->
                        Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(log.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(log.details, style = MaterialTheme.typography.bodySmall)
                                Text("Actor: ${log.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            AdminModule.FUTURE -> item {
                var newSessName by remember { mutableStateOf("2027-28") }
                SectionCard(title = "Academic Sessions (${sessions.size})") {
                    sessions.forEach { s ->
                        Text("• ${s.sessionName} (${s.startDate} to ${s.endDate}) ${if (s.active) "[ACTIVE]" else ""}", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newSessName, onValueChange = { newSessName = it }, label = { Text("New Session") }, modifier = Modifier.weight(1f))
                        Button(onClick = { onSaveSession(newSessName, "2027-04-01", "2028-03-31", true) }) { Text("Add") }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SectionCard(title = "Extensible School Architecture Modules") {
                    val futureItems = listOf(
                        Triple(Icons.Default.Checklist, "Attendance Management", "Daily class-wise attendance register schema ready"),
                        Triple(Icons.Default.Person, "Teacher Management", "Faculty directory and subject mapping extension"),
                        Triple(Icons.Default.MenuBook, "Homework Management", "Class-wise homework assignments module"),
                        Triple(Icons.Default.Campaign, "School Notices", "Circulars & announcement feed"),
                        Triple(Icons.Default.CalendarMonth, "Holiday Calendar", "Rajasthan academic calendar integration"),
                        Triple(Icons.Default.Badge, "Student ID Card Generation", "Printable QR/barcode ID card layout"),
                        Triple(Icons.Default.Notifications, "Parent Notifications", "Fee reminder & result publication alerts")
                    )
                    futureItems.forEach { (icon, name, desc) ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}
