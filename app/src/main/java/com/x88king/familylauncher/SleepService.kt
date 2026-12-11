package com.x88king.familylauncher

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * خدمة السبات التلقائي المعتمدة على AccessibilityService.
 *
 * كيفية التفعيل على جهاز X88 King (Android 9.0):
 * 1. افتح الإعدادات (Settings) -> إمكانية الوصول (Accessibility).
 * 2. ابحث عن "خدمة السبات التلقائي - مختار" وقم بتفعيلها (ON).
 * 3. وافق على نافذة الصلاحية ليتمكن اللانشر من قفل الشاشة تلقائياً عند حلول الوقت.
 */
class SleepService : AccessibilityService() {

    companion object {
        private var serviceRef: WeakReference<SleepService>? = null

        fun triggerSleepNow(): Boolean {
            val service = serviceRef?.get() ?: return false
            return service.executeStandby()
        }

        fun isServiceEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, SleepService::class.java).flattenToString()
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                    return true
                }
            }
            return false
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // لا نحتاج لمراقبة محتوى الشاشة؛ الخدمة مخصصة فقط لتنفيذ أمر السبات.
    }

    override fun onInterrupt() {
        // لا يوجد إجراء مطلوب عند المقاطعة
    }

    override fun onDestroy() {
        serviceRef?.clear()
        serviceRef = null
        super.onDestroy()
    }

    /**
     * تنفيذ وضع السبات (Standby / Lock Screen) على Android 9.0 (API 28).
     */
    fun executeStandby(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // في Android 9.0 يقوم هذا الأمر بإطفاء الشاشة وإدخال الجهاز في وضع السبات مباشرة بدون Root
            val locked = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            if (!locked) {
                // خيار احتياطي لبعض رومات TV Box التي تعطل Lock Screen وتستجيب لقائمة الطاقة
                performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
            } else {
                true
            }
        } else {
            performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
        }
    }
}
