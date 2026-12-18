package com.reposteraser.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Safety-first helper: interacts only with exact visible labels.
 * It never scrolls or guesses the next repost item.
 */
class RepostAccessibilityService : AccessibilityService() {
    companion object { @Volatile var enabled: Boolean = false }
    private val prefs by lazy { getSharedPreferences("daily_reposts", MODE_PRIVATE) }
    private var lastActionAt = 0L
    private var awaitingConfirmation = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!enabled || event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg != "com.zhiliaoapp.musically" && pkg != "com.ss.android.ugc.trill") return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        resetDayIfNeeded()
        val current = prefs.getInt("count", 0).coerceIn(0, 1000)
        if (current >= 1000) { enabled = false; return }
        val now = System.currentTimeMillis()
        if (now - lastActionAt < 1500) return
        val root = rootInActiveWindow ?: return

        val confirmationLabels = listOf("Remove", "Confirm", "إزالة", "تأكيد")
        val removeLabels = listOf("Remove repost", "Remove repost?", "إزالة إعادة النشر", "إزالة إعادة النشر؟", "إلغاء إعادة النشر")

        if (awaitingConfirmation) {
            val confirmation = findExact(root, confirmationLabels)
            if (confirmation != null && clickNodeOrParent(confirmation)) {
                val next = (prefs.getInt("count", 0) + 1).coerceAtMost(1000)
                prefs.edit().putInt("count", next).apply()
                awaitingConfirmation = false
                lastActionAt = now
                Toast.makeText(this, "ضغط تأكيد الإزالة: $next / 1000", Toast.LENGTH_SHORT).show()
                if (next >= 1000) enabled = false
            }
            return
        }

        val remove = findExact(root, removeLabels) ?: return
        if (clickNodeOrParent(remove)) {
            awaitingConfirmation = true
            lastActionAt = now
            Toast.makeText(this, "تم اختيار إزالة إعادة النشر؛ بانتظار التأكيد.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun resetDayIfNeeded() {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString("day", "") != day) prefs.edit().putString("day", day).putInt("count", 0).apply()
    }

    private fun findExact(node: AccessibilityNodeInfo, labels: List<String>): AccessibilityNodeInfo? {
        val text = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        if (labels.any { it.equals(text, true) || it.equals(desc, true) }) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findExact(child, labels)
            if (found != null) return found
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable) return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        val parent = node.parent
        return parent?.isClickable == true && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    override fun onInterrupt() { awaitingConfirmation = false }
}
