package com.bacabareng.app.crash

import android.content.Intent
import android.os.Bundle
import androidx.core.view.WindowCompat
import com.bacabareng.presentation.crash.CrashScreen
import com.bacabareng.app.ui.base.activity.BaseActivity
import com.bacabareng.app.ui.main.MainActivity
import com.bacabareng.app.util.view.setComposeContent

class CrashActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        val exception = GlobalExceptionHandler.getThrowableFromIntent(intent)
        setComposeContent {
            CrashScreen(
                exception = exception,
                onRestartClick = {
                    finishAffinity()
                    startActivity(Intent(this@CrashActivity, MainActivity::class.java))
                },
            )
        }
    }
}
