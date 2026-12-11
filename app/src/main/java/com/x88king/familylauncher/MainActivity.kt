package com.x88king.familylauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * الواجهة الأولى (واجهة الأطفال): إيمان وحياة
 * مصممة خصيصاً لجهاز X88 King بنظام Android 9.0 مع دعم كامل للتحكم عبر الريموت (D-Pad).
 */
class MainActivity : AppCompatActivity() {

    companion object {
        // الحزمة الرسمية لتطبيق YouTube Kids على Android TV
        const val YOUTUBE_KIDS_TV_PACKAGE = "com.google.android.youtube.tvkids"
        // الحزمة الاحتياطية في حال تم تثبيت نسخة التابلت/الهاتف على الصندوق
        const val YOUTUBE_KIDS_MOBILE_PACKAGE = "com.google.android.apps.youtube.kids"
    }

    private lateinit var btnYouTubeKids: FrameLayout
    private lateinit var btnFuturePlaceholder: FrameLayout
    private lateinit var btnOpenParentPortal: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        hideSystemUI()
        initViews()
        setupFocusAndClicks()

        // جدولة مؤقت السبات عند تشغيل اللانشر لأول مرة
        SleepScheduler.rescheduleIfEnabled(this)
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        // التركيز الافتراضي بالريموت يكون دائماً على أيقونة YouTube Kids
        btnYouTubeKids.requestFocus()
    }

    private fun initViews() {
        btnYouTubeKids = findViewById(R.id.cardYouTubeKids)
        btnFuturePlaceholder = findViewById(R.id.cardFuturePlaceholder)
        btnOpenParentPortal = findViewById(R.id.btnOpenParentPortal)
    }

    private fun setupFocusAndClicks() {
        // تأثير بصري واضح عند تنقل الريموت فوق أيقونة YouTube Kids
        btnYouTubeKids.setOnFocusChangeListener { view, hasFocus ->
            animateFocus(view, hasFocus, 1.07f)
        }

        btnYouTubeKids.setOnClickListener {
            launchYouTubeKids()
        }

        btnFuturePlaceholder.setOnFocusChangeListener { view, hasFocus ->
            animateFocus(view, hasFocus, 1.04f)
        }

        btnFuturePlaceholder.setOnClickListener {
            Toast.makeText(
                this,
                "مساحة مخصصة لإضافة تطبيقات تعليمية أو ترفيهية مستقبلاً",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnOpenParentPortal.setOnFocusChangeListener { view, hasFocus ->
            animateFocus(view, hasFocus, 1.12f)
        }

        btnOpenParentPortal.setOnClickListener {
            showPinDialogForParent()
        }
    }

    private fun launchYouTubeKids() {
        val pm = packageManager
        val intent = getLaunchIntentIfInstalled(pm, YOUTUBE_KIDS_TV_PACKAGE)
            ?: getLaunchIntentIfInstalled(pm, YOUTUBE_KIDS_MOBILE_PACKAGE)

        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else {
            Toast.makeText(
                this,
                "تطبيق YouTube Kids غير مثبت على الجهاز. افتح واجهة مختار لتثبيته من المتجر.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun getLaunchIntentIfInstalled(pm: PackageManager, pkg: String): Intent? {
        return try {
            pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
        } catch (_: Exception) {
            null
        }
    }

    private fun showPinDialogForParent() {
        PinDialog(this) {
            startActivity(Intent(this, ParentActivity::class.java))
        }.show()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // السماح بفتح شاشة الوالدين مباشرة عبر زر MENU أو INFO في ريموت X88 King
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_INFO) {
            showPinDialogForParent()
            return true
        }
        // منع زر الرجوع من إغلاق اللانشر
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun animateFocus(view: View, hasFocus: Boolean, scale: Float) {
        view.animate()
            .scaleX(if (hasFocus) scale else 1.0f)
            .scaleY(if (hasFocus) scale else 1.0f)
            .setDuration(160)
            .start()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }
}
