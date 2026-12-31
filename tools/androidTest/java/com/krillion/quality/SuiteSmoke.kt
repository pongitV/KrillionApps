package com.krillion.quality

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import java.util.concurrent.TimeUnit

/** Teste independente de rede e de contas. Executar em emulador descartável. */
class SuiteSmoke : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val result = Bundle()
        val pkg = targetContext.packageName
        val activityName = "$pkg.MainActivity"
        try {
            val start = SystemClock.elapsedRealtime()
            val activity = startActivitySync(
                Intent(Intent.ACTION_MAIN).setClassName(pkg, activityName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
            checkVisible(activity)
            result.putLong("launchMs", SystemClock.elapsedRealtime() - start)
            val monitor = addMonitor(activityName, null, false)
            try {
                runOnMainSync { activity.recreate() }
                val restored = waitForMonitorWithTimeout(monitor, TimeUnit.SECONDS.toMillis(12))
                    ?: error("Activity did not return after recreation")
                check(restored !== activity)
                checkVisible(restored)
                runOnMainSync { restored.finish() }
            } finally {
                removeMonitor(monitor)
            }
            result.putString("suite", "PASS $pkg")
            finish(Activity.RESULT_OK, result)
        } catch (error: Throwable) {
            result.putString("suite", "FAIL $pkg: $error")
            finish(Activity.RESULT_CANCELED, result)
        }
    }

    private fun checkVisible(activity: Activity) {
        val deadline = SystemClock.elapsedRealtime() + 8_000
        while (SystemClock.elapsedRealtime() < deadline) {
            var visible = false
            runOnMainSync {
                val view = activity.window.decorView
                visible = !activity.isFinishing && !activity.isDestroyed &&
                    view.isShown && view.width > 0 && view.height > 0
            }
            if (visible) return
            SystemClock.sleep(50)
        }
        error("Activity has no visible content")
    }
}
