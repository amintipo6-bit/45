package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.XCloneDatabase
import com.example.data.model.CompatibilityTier
import com.example.data.model.EngineType
import com.example.data.presets.WebServiceCatalog
import com.example.data.repository.CloneRepository
import com.example.engine.CloneNotificationHelper
import com.example.engine.PinSecurity
import com.example.engine.ProfileManager
import com.example.engine.SlotRegistry
import com.example.engine.StorageInspector
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class XCloneRobolectricTest {

    @Test
    fun `app name matches X Clone Pro`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("X Clone Pro", context.getString(R.string.app_name))
    }

    @Test
    fun `slot registry parses isolated process names cleanly`() {
        assertEquals(1, SlotRegistry.slotNumberFromProcessName("com.aistudio.xclonepro.kqzmxv:clone_slot_1"))
        assertEquals(8, SlotRegistry.slotNumberFromProcessName("com.aistudio.xclonepro.kqzmxv:clone_slot_8"))
        assertNull(SlotRegistry.slotNumberFromProcessName("com.aistudio.xclonepro.kqzmxv"))
        assertNull(SlotRegistry.slotNumberFromProcessName("com.aistudio.xclonepro.kqzmxv:clone_slot_99"))
        assertEquals("xclone_slot_3", SlotRegistry.suffixForSlot(3))
    }

    @Test
    fun `pin security hashes and verifies without plaintext`() {
        val hash = PinSecurity.hashPin("4829")
        assertNotEquals("4829", hash)
        assertTrue(PinSecurity.verifyPin("4829", hash))
        assertFalse(PinSecurity.verifyPin("0000", hash))
    }

    @Test
    fun `compatibility catalog separates web-ready and restricted packages honestly`() {
        val (waTier, _, _) = WebServiceCatalog.evaluatePackage("com.whatsapp", "WhatsApp")
        assertEquals(CompatibilityTier.WEB_SANDBOX_AND_PROFILE, waTier)

        val (bankTier, _, _) = WebServiceCatalog.evaluatePackage("com.example.mybank", "MyBank Mobile")
        assertEquals(CompatibilityTier.RESTRICTED_PROTECTED, bankTier)

        val (utilTier, _, _) = WebServiceCatalog.evaluatePackage("com.example.notes", "Notes")
        assertEquals(CompatibilityTier.PROFILE_RECOMMENDED, utilTier)
    }

    @Test
    fun `storage inspector measures and wipes isolated clone directories without cross-talk`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dirA = SlotRegistry.cloneMetadataDir(context, "clone_a")
        val dirB = SlotRegistry.cloneMetadataDir(context, "clone_b")
        dirA.mkdirs()
        dirB.mkdirs()
        File(dirA, "data.bin").writeBytes(ByteArray(4096) { 1 })
        File(dirB, "data.bin").writeBytes(ByteArray(2048) { 2 })

        assertEquals(4096L, StorageInspector.directorySizeBytes(dirA))
        assertEquals(2048L, StorageInspector.directorySizeBytes(dirB))

        assertTrue(StorageInspector.wipeDirectory(dirA))
        assertFalse(dirA.exists())
        assertTrue(dirB.exists())
        assertEquals(2048L, StorageInspector.directorySizeBytes(dirB))
        StorageInspector.wipeDirectory(dirB)
    }

    @Test
    fun `repository creates isolates and deletes multiple clones of the same app`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = XCloneDatabase.getInstance(context)
        val notif = CloneNotificationHelper(context)
        val profile = ProfileManager(context, notif)
        val repo = CloneRepository(context, db.cloneDao(), db.cloneLogDao(), profile, notif)

        val c1 = repo.createClone(
            packageName = "org.telegram.messenger",
            sourceAppName = "Telegram",
            displayName = "Telegram Work",
            engineType = EngineType.WEB_SANDBOX,
            targetUrl = "https://web.telegram.org/k/",
            accentColorHex = 0xFF2AABEE,
            badgeSymbol = "T1",
            notificationsEnabled = true,
            desktopUserAgent = false,
            plainPin = "1234",
        ).getOrThrow()

        val c2 = repo.createClone(
            packageName = "org.telegram.messenger",
            sourceAppName = "Telegram",
            displayName = "Telegram Personal",
            engineType = EngineType.WEB_SANDBOX,
            targetUrl = "https://web.telegram.org/k/",
            accentColorHex = 0xFF00A878,
            badgeSymbol = "T2",
            notificationsEnabled = true,
            desktopUserAgent = false,
            plainPin = null,
        ).getOrThrow()

        assertNotEquals(c1.id, c2.id)
        assertNotEquals(c1.slotNumber, c2.slotNumber)
        assertNotEquals(
            CloneNotificationHelper.channelIdForClone(c1.id),
            CloneNotificationHelper.channelIdForClone(c2.id),
        )
        assertNotNull(db.cloneDao().getById(c1.id))
        assertNotNull(db.cloneDao().getById(c2.id))

        repo.deleteClone(c1)
        assertNull(db.cloneDao().getById(c1.id))
        assertNotNull(db.cloneDao().getById(c2.id))

        val selfTests = repo.runSelfTests()
        assertTrue(selfTests.size >= 5)
        assertTrue(selfTests.first { it.id == "dir_isolation" }.passed)
        assertTrue(selfTests.first { it.id == "db_persistence" }.passed)
        assertTrue(selfTests.first { it.id == "storage_meter" }.passed)

        repo.deleteClone(c2)
    }
}
