package com.example.debit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class PrivacyAndBackupRulesTest {

    private fun resolveAppMainFile(relativeFromMain: String): File {
        val fromAppWorkingDir = File("src/main/$relativeFromMain")
        if (fromAppWorkingDir.exists()) return fromAppWorkingDir
        val fromRootWorkingDir = File("app/src/main/$relativeFromMain")
        assertTrue("Expected file to exist: $relativeFromMain", fromRootWorkingDir.exists())
        return fromRootWorkingDir
    }

    private fun parseXml(file: File): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        return factory.newDocumentBuilder().parse(file)
    }

    private fun Element.childElements(tagName: String): List<Element> {
        val list = mutableListOf<Element>()
        val nodes = getElementsByTagName(tagName)
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            if (node is Element && node.parentNode == this) {
                list.add(node)
            }
        }
        return list
    }

    @Test
    fun androidManifest_doesNotDeclareInternetPermission_andReferencesBackupRuleFiles() {
        val doc = parseXml(resolveAppMainFile("AndroidManifest.xml"))
        val permissions = doc.getElementsByTagName("uses-permission")
        val declaredPermissions = mutableListOf<String>()
        for (i in 0 until permissions.length) {
            val el = permissions.item(i) as? Element ?: continue
            val name = el.getAttributeNS("http://schemas.android.com/apk/res/android", "name")
                .ifBlank { el.getAttribute("android:name") }
            declaredPermissions.add(name)
        }
        assertFalse(
            "INTERNET permission must NOT be declared",
            declaredPermissions.any { it.contains("INTERNET", ignoreCase = true) }
        )

        val appEl = doc.getElementsByTagName("application").item(0) as Element
        val fullBackup = appEl.getAttributeNS("http://schemas.android.com/apk/res/android", "fullBackupContent")
            .ifBlank { appEl.getAttribute("android:fullBackupContent") }
        val dataExtraction = appEl.getAttributeNS("http://schemas.android.com/apk/res/android", "dataExtractionRules")
            .ifBlank { appEl.getAttribute("android:dataExtractionRules") }

        assertEquals("@xml/backup_rules", fullBackup)
        assertEquals("@xml/data_extraction_rules", dataExtraction)
    }

    @Test
    fun dataExtractionRules_android12Plus_excludesDatabaseSharedPrefAndFileFromCloud_andKeepsDeviceTransfer() {
        val doc = parseXml(resolveAppMainFile("res/xml/data_extraction_rules.xml"))
        val root = doc.documentElement
        assertEquals("data-extraction-rules", root.tagName)

        val cloudBackup = root.childElements("cloud-backup").single()
        assertTrue(
            "cloud-backup must not contain <include> elements",
            cloudBackup.childElements("include").isEmpty()
        )
        val cloudExcludes = cloudBackup.childElements("exclude").associate {
            it.getAttribute("domain") to it.getAttribute("path")
        }
        assertEquals(".", cloudExcludes["database"])
        assertEquals(".", cloudExcludes["sharedpref"])
        assertEquals(".", cloudExcludes["file"]) // covers files/auto_backups

        val deviceTransfer = root.childElements("device-transfer").single()
        assertTrue(
            "device-transfer must not exclude core user data",
            deviceTransfer.childElements("exclude").isEmpty()
        )
        val d2dIncludes = deviceTransfer.childElements("include").associate {
            it.getAttribute("domain") to it.getAttribute("path")
        }
        assertEquals(".", d2dIncludes["database"])
        assertEquals(".", d2dIncludes["sharedpref"])
        assertEquals(".", d2dIncludes["file"])
    }

    @Test
    fun backupRules_android11AndBelow_excludesCloudBackup_andPreservesApi28PlusD2DTransfer() {
        // API 24-27 fallback (res/xml/backup_rules.xml): no unsupported requireFlags, excludes sensitive domains
        val legacyDoc = parseXml(resolveAppMainFile("res/xml/backup_rules.xml"))
        val legacyRoot = legacyDoc.documentElement
        assertEquals("full-backup-content", legacyRoot.tagName)
        assertTrue(legacyRoot.childElements("include").isEmpty())
        val legacyExcludes = legacyRoot.childElements("exclude").associate {
            it.getAttribute("domain") to it.getAttribute("path")
        }
        assertEquals(".", legacyExcludes["database"])
        assertEquals(".", legacyExcludes["sharedpref"])
        assertEquals(".", legacyExcludes["file"])

        // API 28-30 (res/xml-v28/backup_rules.xml): D2D-only includes for database, sharedpref, and file
        val v28Doc = parseXml(resolveAppMainFile("res/xml-v28/backup_rules.xml"))
        val v28Root = v28Doc.documentElement
        assertEquals("full-backup-content", v28Root.tagName)
        val v28Includes = v28Root.childElements("include")
        assertEquals(3, v28Includes.size)
        for (inc in v28Includes) {
            assertEquals(
                "Every <include> in xml-v28/backup_rules.xml must require deviceToDeviceTransfer",
                "deviceToDeviceTransfer",
                inc.getAttribute("requireFlags")
            )
            assertEquals(".", inc.getAttribute("path"))
        }
        val v28Domains = v28Includes.map { it.getAttribute("domain") }.toSet()
        assertEquals(setOf("database", "sharedpref", "file"), v28Domains)
    }

    @Test
    fun paymentNotificationListenerService_doesNotLogNotificationTextMerchantOrAmount() {
        val serviceSource = resolveAppMainFile("java/com/example/debit/service/PaymentNotificationListenerService.kt")
            .readText(Charsets.UTF_8)

        assertFalse("Must not import android.util.Log", serviceSource.contains("import android.util.Log"))
        assertFalse("Must not invoke Log.*", Regex("""\bLog\.(?:v|d|i|w|e|wtf)\s*\(""").containsMatchIn(serviceSource))
        assertFalse("Must not print to stdout", Regex("""\bprintln\s*\(""").containsMatchIn(serviceSource))
    }
}
