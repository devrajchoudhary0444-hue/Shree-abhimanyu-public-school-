package com.example.core

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage { EN, HI }

@Immutable
data class SchoolStrings(
    val schoolFullName: String,
    val schoolShortName: String,
    val schoolAddress: String,
    val directorLabel: String,
    val thoughtOne: String,
    val thoughtTwo: String,
    val loginIdTab: String,
    val createIdTab: String,
    val adminLoginTab: String,
    val continueWithGoogle: String,
    val classesTitle: String,
    val studentsLabel: String,
    val marksResultsLabel: String,
    val dashboardLabel: String,
    val feesLabel: String,
    val resultsLabel: String,
    val profileLabel: String,
    val adminPanelLabel: String,
    val logoutLabel: String,
    val verifyAccessTitle: String,
    val switchChildLabel: String,
    val downloadPdfLabel: String,
    val publishedResultsLabel: String,
    val pendingFeesLabel: String,
    val totalPaidLabel: String,
    val totalFeesLabel: String,
    val searchPlaceholder: String,
    val languageLabel: String
)

val EnglishStrings = SchoolStrings(
    schoolFullName = "SHREE ABHIMANYU PUBLIC SENIOR SECONDARY SCHOOL",
    schoolShortName = "Shree Abhimanyu School",
    schoolAddress = "DIDWANA ROAD, JAYAL, RAJASTHAN",
    directorLabel = "Director: Ravi Kulhari",
    thoughtOne = "\"Education is the passport to the future, for tomorrow belongs to those who prepare for it today.\"",
    thoughtTwo = "\"Discipline, curiosity, and hard work turn everyday learning into lifelong excellence.\"",
    loginIdTab = "LOGIN ID",
    createIdTab = "CREATE ID",
    adminLoginTab = "ADMIN",
    continueWithGoogle = "Continue with Google",
    classesTitle = "School Classes",
    studentsLabel = "STUDENTS",
    marksResultsLabel = "MARKS / RESULTS",
    dashboardLabel = "Dashboard",
    feesLabel = "Fees",
    resultsLabel = "Results",
    profileLabel = "Profile",
    adminPanelLabel = "Admin Control",
    logoutLabel = "Logout",
    verifyAccessTitle = "Verify Student / Parent Link",
    switchChildLabel = "Switch Child",
    downloadPdfLabel = "Download PDF",
    publishedResultsLabel = "Published Results",
    pendingFeesLabel = "Pending Fees",
    totalPaidLabel = "Total Paid",
    totalFeesLabel = "Total Net Fees",
    searchPlaceholder = "Search by name, admission no, or roll no",
    languageLabel = "EN"
)

val HindiStrings = SchoolStrings(
    schoolFullName = "श्री अभिमन्यु पब्लिक सीनियर सेकेंडरी स्कूल",
    schoolShortName = "श्री अभिमन्यु स्कूल",
    schoolAddress = "डीडवाना रोड, जायल, राजस्थान",
    directorLabel = "निदेशक: रवि कुलहरी",
    thoughtOne = "\"शिक्षा भविष्य का पासपोर्ट है, क्योंकि आने वाला कल उन्हीं का होता है जो आज इसकी तैयारी करते हैं।\"",
    thoughtTwo = "\"अनुशासन, जिज्ञासा और परिश्रम ही सामान्य अध्ययन को जीवनभर की उत्कृष्टता में बदलते हैं।\"",
    loginIdTab = "लॉगिन आईडी",
    createIdTab = "आईडी बनाएं",
    adminLoginTab = "एडमिन",
    continueWithGoogle = "Google से जारी रखें",
    classesTitle = "विद्यालय कक्षाएं",
    studentsLabel = "विद्यार्थी",
    marksResultsLabel = "अंक / परीक्षा परिणाम",
    dashboardLabel = "डैशबोर्ड",
    feesLabel = "शुल्क विवरण",
    resultsLabel = "परिणाम",
    profileLabel = "प्रोफ़ाइल",
    adminPanelLabel = "प्रशासन पैनल",
    logoutLabel = "लॉगआउट",
    verifyAccessTitle = "विद्यार्थी / अभिभावक सत्यापन",
    switchChildLabel = "बच्चा बदलें",
    downloadPdfLabel = "PDF डाउनलोड करें",
    publishedResultsLabel = "घोषित परिणाम",
    pendingFeesLabel = "बकाया शुल्क",
    totalPaidLabel = "जमा शुल्क",
    totalFeesLabel = "कुल देय शुल्क",
    searchPlaceholder = "नाम, प्रवेश संख्या या रोल नंबर से खोजें",
    languageLabel = "हिंदी"
)

val LocalAppStrings = compositionLocalOf { EnglishStrings }
