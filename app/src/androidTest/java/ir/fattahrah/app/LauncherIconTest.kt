package ir.fattahrah.app

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherIconTest {
    @Test
    fun manifestUsesFattahRahAdaptiveIcons() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )

        assertEquals(R.mipmap.fattahrah_launcher, info.icon)

        // ApplicationInfo does not expose the manifest's roundIcon attribute on all SDK stubs.
        // Verify that the dedicated round launcher resource is packaged and resolvable.
        val roundIconId = context.resources.getIdentifier(
            "fattahrah_launcher_round",
            "mipmap",
            context.packageName
        )
        assertNotEquals(0, roundIconId)
    }
}
