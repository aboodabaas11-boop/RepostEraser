package com.reposteraser.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var count: TextView
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private val prefs by lazy { getSharedPreferences("daily_reposts", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (22 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
        }
        root.addView(TextView(this).apply {
            text = "REPOST ERASER\nمنظّف إعادة النشر"; textSize = 25f; gravity = Gravity.CENTER
        })
        count = TextView(this).apply { textSize = 30f; gravity = Gravity.CENTER; setPadding(0, pad, 0, pad) }
        root.addView(count)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = DAILY_LIMIT }
        root.addView(progress, LinearLayout.LayoutParams(-1, (12 * resources.displayMetrics.density).toInt()))
        status = TextView(this).apply {
            textSize = 15f; gravity = Gravity.CENTER; setPadding(0, pad, 0, pad)
            text = "فعّل خدمة الوصول، ثم افتح تيك توك وانتقل إلى إعادات النشر."
        }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "1 — تفعيل خدمة الوصول"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "2 — بدء المساعدة وفتح تيك توك"
            setOnClickListener {
                RepostAccessibilityService.enabled = true
                status.text = "المساعدة مفعّلة. انتقل إلى صفحة إعادات النشر وافتح قائمة المقطع."
                val launch = packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")
                    ?: packageManager.getLaunchIntentForPackage("com.ss.android.ugc.trill")
                if (launch != null) startActivity(launch)
            }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "إيقاف مؤقت"
            setOnClickListener { RepostAccessibilityService.enabled = false; status.text = "متوقف مؤقتاً." }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "تصفير عدّاد اليوم"
            setOnClickListener {
                prefs.edit().putString("day", today()).putInt("count", 0).apply()
                refresh(); status.text = "تم تصفير عدّاد اليوم."
            }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(TextView(this).apply {
            text = "ملاحظة: العداد يسجل تأكيد الإزالة فقط عند ظهور رسالة التأكيد المطابقة. التطبيق لا يتصفح قائمة إعادات النشر تلقائياً؛ انتقل للمقطع التالي بنفسك. 1000 حد يومي، وليس ضماناً من تيك توك."
            textSize = 13f; setPadding(0, pad, 0, 0)
        })
        setContentView(root)
    }

    override fun onResume() { super.onResume(); refresh() }
    private fun today() = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    private fun refresh() {
        if (prefs.getString("day", "") != today()) prefs.edit().putString("day", today()).putInt("count", 0).apply()
        val n = prefs.getInt("count", 0)
        count.text = "$n / $DAILY_LIMIT\nإزالة اليوم"
        progress.progress = n
        if (n >= DAILY_LIMIT) { RepostAccessibilityService.enabled = false; status.text = "وصلت إلى الحد اليومي." }
    }
    companion object { const val DAILY_LIMIT = 1000 }
}
