package ir.fattahrah.app

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherIconTest {
    @Test
    fun manifestUsesFattahRahAdaptiveIcons() {
        val info = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .targetContext.packageManager
            .getApplicationInfo("ir.fattahrah.app", PackageManager.GET_META_DATA)
        assertEquals(R.mipmap.fattahrah_launcher, info.icon)
        assertEquals(R.mipmap.fattahrah_launcher_round, info.roundIcon)
    }
}
