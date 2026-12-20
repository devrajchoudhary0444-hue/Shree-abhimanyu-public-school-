package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ImageCodec
import com.example.core.LocalAppStrings
import com.example.core.PdfGenerator
import com.example.data.model.FeeAccount
import com.example.data.model.PortalRole
import com.example.data.model.PublishedResult
import com.example.data.model.SchoolCatalog
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StudentPrivate
import com.example.data.model.StudentPublic
import com.example.data.model.UserAccount
import com.example.ui.components.ChildSwitcherBar
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionCard
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StudentPhotoAvatar
import com.example.ui.components.ThoughtBannerCard
import com.example.ui.components.VerificationGateCard
import com.example.ui.components.formatRupees
import com.example.ui.theme.AccentSwatch
import com.example.ui.theme.CoralRed
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MultiColorSwatches
import com.example.ui.theme.PastelGreen
import com.example.ui.theme.PastelPurple
import com.example.ui.theme.PastelRed
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SunnyYellow
import com.example.ui.viewmodel.UiState
import java.util.Locale

@Composable
fun ClassesHomeDashboard(
    settings: SchoolSettings,
    classesState: UiState<List<SchoolClass>>,
    publicStudentsState: UiState<List<StudentPublic>>,
    publishedResultsState: UiState<List<PublishedResult>>,
    activeRole: PortalRole,
    userAccount: UserAccount?,
    linkedStudents: List<StudentPrivate>,
    onSelectClass: (SchoolClass) -> Unit,
    onSwitchChild: (String) -> Unit,
    onOpenPrivateProfile: () -> Unit,
    onOpenFees: () -> Unit
) {
    val strings = LocalAppStrings.current
    val classes = when (classesState) {
        is UiState.Success -> classesState.data.ifEmpty {
            SchoolCatalog.DEFAULT_CLASSES.map { SchoolClass(id = it.id, name = it.name, sortOrder = it.sortOrder.toLong()) }
        }
        else -> SchoolCatalog.DEFAULT_CLASSES.map { SchoolClass(id = it.id, name = it.name, sortOrder = it.sortOrder.toLong()) }
    }
    val publicStudents = (publicStudentsState as? UiState.Success)?.data ?: emptyList()
    val publishedResults = (publishedResultsState as? UiState.Success)?.data ?: emptyList()
    val countByClass = remember(publicStudents) { publicStudents.groupingBy { it.classId }.eachCount() }
    val dashBanner = remember(settings.dashboardBannerBase64) {
        ImageCodec.decodeBase64ToImageBitmap(settings.dashboardBannerBase64)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (dashBanner != null) {
            item {
                Card(shape = MaterialTheme.shapes.medium) {
                    Image(
                        bitmap = dashBanner,
                        contentDescription = "School Campus Banner",
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        if (activeRole == PortalRole.PARENT && linkedStudents.isNotEmpty()) {
            item {
                ChildSwitcherBar(
                    children = linkedStudents,
                    activeChildId = userAccount?.activeChildStudentId?.ifBlank { linkedStudents.first().id } ?: linkedStudents.first().id,
                    onSelectChild = onSwitchChild
                )
            }
        }

        if (activeRole != PortalRole.ADMIN && linkedStudents.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Account Verification Pending", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Public class results are open. Verify with your School Linking Code to unlock private profile & fee receipts.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(onClick = onOpenPrivateProfile, modifier = Modifier.testTag("open_verify_button")) {
                            Text("Verify")
                        }
                    }
                }
            }
        } else if (activeRole != PortalRole.ADMIN && linkedStudents.isNotEmpty()) {
            val activeChild = linkedStudents.firstOrNull { it.id == userAccount?.activeChildStudentId } ?: linkedStudents.first()
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudentPhotoAvatar(photoBase64 = activeChild.photoBase64, studentName = activeChild.studentName)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(activeChild.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                "${activeChild.className} • Roll ${activeChild.rollNumber} • Adm ${activeChild.admissionNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onOpenFees, modifier = Modifier.testTag("quick_fees_button")) {
                            Text(strings.feesLabel)
                        }
                    }
                }
            }
        }

        item {
            ThoughtBannerCard(
                thought = strings.thoughtOne,
                attribution = "— ${strings.directorLabel}",
                accentColor = SunnyYellow,
                containerColor = PastelYellow
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    label = "Total Classes",
                    value = "${classes.size}",
                    icon = Icons.Default.Class,
                    accent = RoyalPurple,
                    containerColor = PastelPurple,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    label = "Students",
                    value = "${publicStudents.size}",
                    icon = Icons.Default.Groups,
                    accent = EmeraldGreen,
                    containerColor = PastelGreen,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    label = "Published Results",
                    value = "${publishedResults.size}",
                    icon = Icons.Default.Assessment,
                    accent = CoralRed,
                    containerColor = PastelRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = strings.classesTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = DeepPlum
            )
            Text(
                text = "Select a class to browse Student Directory or Published Marks & Results (Session ${settings.activeSessionName})",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 840.dp -> 4
                    maxWidth >= 560.dp -> 3
                    else -> 2
                }
                val indexedClasses = classes.mapIndexed { idx, cls -> idx to cls }
                val rows = indexedClasses.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { (idx, schoolClass) ->
                                val liveCount = countByClass[schoolClass.id] ?: schoolClass.studentCount.toInt()
                                val swatch = MultiColorSwatches[idx % MultiColorSwatches.size]
                                ClassGridCard(
                                    schoolClass = schoolClass,
                                    studentCount = liveCount,
                                    swatch = swatch,
                                    onClick = { onSelectClass(schoolClass) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            ThoughtBannerCard(
                thought = strings.thoughtTwo,
                attribution = "${strings.schoolShortName} • ${strings.directorLabel}",
                accentColor = EmeraldGreen,
                containerColor = PastelGreen
            )
        }
    }
}

@Composable
private fun ClassGridCard(
    schoolClass: SchoolClass,
    studentCount: Int,
    swatch: AccentSwatch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bannerBmp = remember(schoolClass.bannerBase64) { ImageCodec.decodeBase64ToImageBitmap(schoolClass.bannerBase64) }
    Card(
        modifier = modifier
            .testTag("class_card_${schoolClass.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, swatch.accent.copy(alpha = 0.28f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(swatch.container),
                contentAlignment = Alignment.CenterStart
            ) {
                if (bannerBmp != null) {
                    Image(
                        bitmap = bannerBmp,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.25f
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = schoolClass.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = swatch.darkInk,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = CircleShape,
                        color = swatch.accent.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = swatch.accent,
                            modifier = Modifier.padding(6.dp).size(18.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "$studentCount Students",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Students & Results →",
                    style = MaterialTheme.typography.labelMedium,
                    color = swatch.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ClassDetailScreen(
    schoolClass: SchoolClass,
    studentCount: Int,
    publishedCount: Int,
    onBack: () -> Unit,
    onOpenStudents: () -> Unit,
    onOpenResults: () -> Unit
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("class_detail_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepPlum)
            }
            Column {
                Text(schoolClass.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = DeepPlum)
                Text("$studentCount Enrolled Students • $publishedCount Published Results", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenStudents).testTag("class_students_option"),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.5.dp, RoyalPurple.copy(alpha = 0.35f))
        ) {
            Row(modifier = Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(14.dp), color = PastelPurple) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = RoyalPurple, modifier = Modifier.padding(14.dp).size(32.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.studentsLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DeepPlum)
                    Text("View ${schoolClass.name} student directory, search by name, roll number, or admission ID.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenResults).testTag("class_results_option"),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.5.dp, EmeraldGreen.copy(alpha = 0.4f))
        ) {
            Row(modifier = Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(14.dp), color = PastelGreen) {
                    Icon(Icons.Default.Assessment, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.padding(14.dp).size(32.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.marksResultsLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF065F46))
                    Text("Browse published examination marks, grades, report cards, and export official PDFs.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
            }
        }
    }
}

@Composable
fun ClassStudentDirectoryScreen(
    schoolClass: SchoolClass,
    publicStudents: List<StudentPublic>,
    authorizedPrivateMap: Map<String, StudentPrivate>,
    onBack: () -> Unit,
    onSelectStudent: (StudentPublic) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    BackHandler(onBack = onBack)

    val filtered = remember(publicStudents, schoolClass.id, query) {
        val q = query.trim().lowercase()
        publicStudents
            .filter { it.classId == schoolClass.id }
            .filter {
                q.isBlank() ||
                    it.studentName.lowercase().contains(q) ||
                    it.admissionNumber.lowercase().contains(q) ||
                    it.rollNumber.lowercase().contains(q)
            }
            .sortedBy { it.studentName.lowercase() }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("${schoolClass.name} — ${strings.studentsLabel}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${filtered.size} students shown", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text(strings.searchPlaceholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("directory_search_input")
        )
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            EmptyStateBox("No students found", "No student records match your search in ${schoolClass.name}.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { stu ->
                    val priv = authorizedPrivateMap[stu.id]
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onSelectStudent(stu) }.testTag("student_card_${stu.id}"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            StudentPhotoAvatar(photoBase64 = priv?.photoBase64, studentName = stu.studentName)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stu.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Roll: ${stu.rollNumber}  •  Adm: ${stu.admissionNumber}  •  Sec ${stu.section}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (priv != null) {
                                Icon(Icons.Default.Verified, contentDescription = "Authorized access", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentDetailProfileScreen(
    settings: SchoolSettings,
    publicStudent: StudentPublic,
    privateStudent: StudentPrivate?,
    feeAccount: FeeAccount?,
    publishedResults: List<PublishedResult>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val studentResults = remember(publishedResults, publicStudent.id) {
        publishedResults.filter { it.studentId == publicStudent.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Student Academic Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudentPhotoAvatar(photoBase64 = privateStudent?.photoBase64, studentName = publicStudent.studentName, size = 68.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(publicStudent.studentName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${publicStudent.className} (Section ${publicStudent.section})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Roll No: ${publicStudent.rollNumber}  •  Adm No: ${publicStudent.admissionNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (privateStudent != null) {
            item {
                SectionCard(title = "Verified Personal & Guardian Details") {
                    ProfileRow("Father's Name", privateStudent.fatherName)
                    ProfileRow("Mother's Name", privateStudent.motherName)
                    ProfileRow("Student Mobile", privateStudent.mobileNumber.ifBlank { "—" })
                    ProfileRow("Parent/Guardian Mobile", privateStudent.parentMobileNumber.ifBlank { "—" })
                    ProfileRow("Email Address", privateStudent.emailAddress.ifBlank { "—" })
                    ProfileRow("Date of Birth", privateStudent.dateOfBirth.ifBlank { "—" })
                    ProfileRow("Gender", privateStudent.gender)
                    ProfileRow("Admission Date", privateStudent.admissionDate.ifBlank { "—" })
                    ProfileRow("Residential Address", privateStudent.residentialAddress.ifBlank { "—" })
                    ProfileRow("Academic Status", privateStudent.academicStatus.uppercase(Locale.US))
                }
            }
            if (feeAccount != null) {
                item {
                    SectionCard(title = "Fee Summary") {
                        ProfileRow("Total Annual Fees", formatRupees(feeAccount.totalAnnualFees))
                        ProfileRow("Discount", formatRupees(feeAccount.discount))
                        ProfileRow("Total Paid", formatRupees(feeAccount.totalPaidFees))
                        ProfileRow("Pending Fees", formatRupees(feeAccount.pendingFees))
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Private contact, address, parent details, and fees are protected. Only published academic results are visible here.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Text("Published Examination Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (studentResults.isEmpty()) {
            item {
                EmptyStateBox("No published results yet", "Published examination marks for ${publicStudent.studentName} will appear here.")
            }
        } else {
            items(studentResults, key = { it.id }) { res ->
                PublishedResultCard(
                    result = res,
                    onDownloadPdf = {
                        PdfGenerator.generateReportCardPdf(context, settings, res)
                            .onSuccess { uri -> PdfGenerator.openOrSharePdf(context, uri, "Report Card - ${res.studentName}") }
                    }
                )
            }
        }
    }
}

@Composable
fun PublishedResultsBrowserScreen(
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    initialClassId: String?,
    resultsState: UiState<List<PublishedResult>>,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedClassId by remember(initialClassId) { mutableStateOf(initialClassId ?: "") }
    var search by remember { mutableStateOf("") }
    if (onBack != null) BackHandler(onBack = onBack)

    val classList = classes.ifEmpty {
        SchoolCatalog.DEFAULT_CLASSES.map { SchoolClass(id = it.id, name = it.name, sortOrder = it.sortOrder.toLong()) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
            Column {
                Text("Published Academic Results", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Official published examination marks across all classes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text("Search student, roll no, or exam name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("results_search_input")
        )
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                androidx.compose.material3.FilterChip(
                    selected = selectedClassId.isBlank(),
                    onClick = { selectedClassId = "" },
                    label = { Text("All Classes") }
                )
            }
            items(classList, key = { it.id }) { cls ->
                androidx.compose.material3.FilterChip(
                    selected = selectedClassId == cls.id,
                    onClick = { selectedClassId = cls.id },
                    label = { Text(cls.name) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        when (resultsState) {
            is UiState.Loading -> LoadingStateBox("Loading published results...")
            is UiState.Error -> EmptyStateBox("Could not load results", resultsState.message)
            is UiState.Success -> {
                val q = search.trim().lowercase()
                val itemsList = resultsState.data
                    .filter { selectedClassId.isBlank() || it.classId == selectedClassId }
                    .filter {
                        q.isBlank() ||
                            it.studentName.lowercase().contains(q) ||
                            it.rollNumber.lowercase().contains(q) ||
                            it.examName.lowercase().contains(q)
                    }
                if (itemsList.isEmpty()) {
                    EmptyStateBox("No published results found", "Results appear here once published by the School Admin.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(itemsList, key = { it.id }) { res ->
                            PublishedResultCard(
                                result = res,
                                onDownloadPdf = {
                                    PdfGenerator.generateReportCardPdf(context, settings, res)
                                        .onSuccess { uri -> PdfGenerator.openOrSharePdf(context, uri, "Report Card - ${res.studentName}") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PublishedResultCard(
    result: PublishedResult,
    onDownloadPdf: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(result.examName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("${result.studentName} • ${result.className} • Roll ${result.rollNumber}", style = MaterialTheme.typography.bodySmall)
                    Text("Date: ${result.examDate} • Session ${result.academicSession}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (result.passed) EmeraldContainer else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = if (result.passed) "PASS • ${result.grade}" else "FAIL • ${result.grade}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (result.passed) EmeraldSuccess else CrimsonError,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            result.parsedScores.forEach { score ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(score.subjectName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${score.obtainedMarks.toInt()} / ${score.maxMarks.toInt()} (${score.grade})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(Locale.US, "Total: %.0f / %.0f (%.1f%%)", result.totalObtainedMarks, result.totalMaxMarks, result.overallPercentage),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier.testTag("download_report_pdf_${result.id}")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Report PDF")
                }
            }
            if (result.publishedRemark.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Remarks: ${result.publishedRemark}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StudentParentPrivateHubScreen(
    settings: SchoolSettings,
    userAccount: UserAccount?,
    classes: List<SchoolClass>,
    linkedStudents: List<StudentPrivate>,
    feeAccounts: List<FeeAccount>,
    publishedResults: List<PublishedResult>,
    isSubmitting: Boolean,
    showFeesFirst: Boolean,
    onVerifyCode: (code: String, classId: String, admissionOrRoll: String) -> Unit,
    onSwitchChild: (String) -> Unit
) {
    val context = LocalContext.current
    val activeChild = linkedStudents.firstOrNull { it.id == userAccount?.activeChildStudentId }
        ?: linkedStudents.firstOrNull()
    val activeFee = feeAccounts.firstOrNull { it.studentId == activeChild?.id } ?: feeAccounts.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (userAccount?.parsedRole == PortalRole.PARENT && linkedStudents.isNotEmpty()) {
            item {
                ChildSwitcherBar(
                    children = linkedStudents,
                    activeChildId = activeChild?.id ?: "",
                    onSelectChild = onSwitchChild
                )
            }
        }

        if (activeChild == null) {
            item {
                VerificationGateCard(
                    classes = classes,
                    defaultClassId = userAccount?.requestedClassId ?: "",
                    defaultAdmissionOrRoll = userAccount?.requestedAdmissionOrRoll ?: "",
                    isSubmitting = isSubmitting,
                    onVerify = onVerifyCode
                )
            }
        } else {
            if (!showFeesFirst) {
                item {
                    SectionCard(title = "Verified Student Profile") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StudentPhotoAvatar(photoBase64 = activeChild.photoBase64, studentName = activeChild.studentName, size = 64.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(activeChild.studentName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("${activeChild.className} • Section ${activeChild.section}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Admission: ${activeChild.admissionNumber} • Roll: ${activeChild.rollNumber}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        ProfileRow("Father's Name", activeChild.fatherName)
                        ProfileRow("Mother's Name", activeChild.motherName)
                        ProfileRow("Student Mobile", activeChild.mobileNumber.ifBlank { "—" })
                        ProfileRow("Parent Mobile", activeChild.parentMobileNumber.ifBlank { "—" })
                        ProfileRow("Email", activeChild.emailAddress.ifBlank { "—" })
                        ProfileRow("Date of Birth", activeChild.dateOfBirth.ifBlank { "—" })
                        ProfileRow("Address", activeChild.residentialAddress.ifBlank { "—" })
                    }
                }
            }

            item {
                if (activeFee == null) {
                    EmptyStateBox("No fee ledger created", "Fee account details for ${activeChild.studentName} have not been initialized yet.", Icons.Default.Payments)
                } else {
                    SectionCard(title = "Private Fee Ledger — ${activeChild.studentName}") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatMetricCard("Total Fees", formatRupees(activeFee.totalAnnualFees - activeFee.discount), Icons.Default.Payments, modifier = Modifier.weight(1f))
                            StatMetricCard("Paid", formatRupees(activeFee.totalPaidFees), Icons.Default.Verified, accent = EmeraldSuccess, modifier = Modifier.weight(1f))
                            StatMetricCard("Pending", formatRupees(activeFee.pendingFees), Icons.Default.Lock, accent = CrimsonError, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        ProfileRow("Admission Fees", formatRupees(activeFee.admissionFees))
                        ProfileRow("Tuition Fees", formatRupees(activeFee.tuitionFees))
                        ProfileRow("Examination Fees", formatRupees(activeFee.examinationFees))
                        ProfileRow("Book Fees", formatRupees(activeFee.bookFees))
                        ProfileRow("Transport Fees", formatRupees(activeFee.transportFees))
                        ProfileRow("Other Charges", formatRupees(activeFee.otherCharges))
                        ProfileRow("Discount", formatRupees(activeFee.discount))
                        Spacer(Modifier.height(10.dp))
                        Text("Payment History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        if (activeFee.parsedTransactions.isEmpty()) {
                            Text("No fee payments recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            activeFee.parsedTransactions.forEach { tx ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${formatRupees(tx.amountPaid)} • ${tx.paymentMethod}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("Receipt: ${tx.receiptNumber} • Date: ${tx.paymentDate}", style = MaterialTheme.typography.bodySmall)
                                            if (tx.description.isNotBlank()) Text(tx.description, style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(onClick = {
                                            PdfGenerator.generateFeeReceiptPdf(context, settings, activeFee, tx)
                                                .onSuccess { uri -> PdfGenerator.openOrSharePdf(context, uri, "Fee Receipt ${tx.receiptNumber}") }
                                        }) {
                                            Icon(Icons.Default.Download, contentDescription = "Download receipt PDF", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (userAccount?.parsedRole == PortalRole.PARENT) {
                item {
                    VerificationGateCard(
                        classes = classes,
                        defaultClassId = "",
                        defaultAdmissionOrRoll = "",
                        isSubmitting = isSubmitting,
                        onVerify = onVerifyCode
                    )
                }
            }

            val childResults = publishedResults.filter { it.studentId == activeChild.id }
            if (childResults.isNotEmpty() && !showFeesFirst) {
                item {
                    Text("${activeChild.studentName}'s Examination History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(childResults, key = { it.id }) { res ->
                    PublishedResultCard(
                        result = res,
                        onDownloadPdf = {
                            PdfGenerator.generateReportCardPdf(context, settings, res)
                                .onSuccess { uri -> PdfGenerator.openOrSharePdf(context, uri, "Report Card - ${res.studentName}") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.45f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.55f))
    }
}
