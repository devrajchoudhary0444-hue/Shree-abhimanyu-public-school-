package com.example

import android.content.Context
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app identity and firestore database config match school setup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val dbId = context.getString(R.string.firestore_database_id)
        assertEquals("Shree Abhimanyu School", appName)
        assertTrue("Expected provisioned named database ID", dbId.startsWith("ai-studio-android-"))
        assertNotNull(context.resources.getDrawable(R.drawable.school_logo, null))
    }

    @Test
    fun `file provider resolves pdf and backup export directories cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val pdfFile = File(pdfDir, "FeeReceipt_SAP1001.pdf").apply { writeText("pdf") }
        val pdfUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        assertTrue(pdfUri.toString().contains(".fileprovider/pdf_exports/FeeReceipt_SAP1001.pdf"))

        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val backupFile = File(backupDir, "school_backup.json").apply { writeText("{}") }
        val backupUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", backupFile)
        assertTrue(backupUri.toString().contains(".fileprovider/backup_exports/school_backup.json"))
    }
}
