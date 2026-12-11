package com.x88king.familylauncher

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * الواجهة الثانية (واجهة الوالدين): مختار
 * تتضمن: مواقيت الصلاة + شبكة برامج قابلة للترتيب بحرية + مؤقت السبات التلقائي + إعدادات PIN.
 */
class ParentActivity : AppCompatActivity() {

    private lateinit var tvClock: TextView
    private lateinit var tvHijriDate: TextView
    private lateinit var tvPrayerCity: TextView
    private lateinit var tvFajr: TextView
    private lateinit var tvDhuhr: TextView
    private lateinit var tvAsr: TextView
    private lateinit var tvMaghrib: TextView
    private lateinit var tvIsha: TextView
    private lateinit var tvSleepSummary: TextView

    private lateinit var btnReorderMode: Button
    private lateinit var btnSleepSettings: Button
    private lateinit var btnPrayerAndPin: Button
    private lateinit var btnBackToKids: Button
    private lateinit var rvApps: RecyclerView

    private lateinit var appAdapter: AppGridAdapter
    private var isReorderMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_parent)

        bindViews()
        setupAppsGrid()
        setupButtons()
        loadPrayerTimes()
        refreshSleepSummary()
        updateDigitalClock()
    }

    override fun onResume() {
        super.onResume()
        refreshSleepSummary()
    }

    private fun bindViews() {
        tvClock = findViewById(R.id.tvParentClock)
        tvHijriDate = findViewById(R.id.tvHijriDate)
        tvPrayerCity = findViewById(R.id.tvPrayerCity)
        tvFajr = findViewById(R.id.tvFajrTime)
        tvDhuhr = findViewById(R.id.tvDhuhrTime)
        tvAsr = findViewById(R.id.tvAsrTime)
        tvMaghrib = findViewById(R.id.tvMaghribTime)
        tvIsha = findViewById(R.id.tvIshaTime)
        tvSleepSummary = findViewById(R.id.tvSleepSummary)

        btnReorderMode = findViewById(R.id.btnReorderMode)
        btnSleepSettings = findViewById(R.id.btnSleepSettings)
        btnPrayerAndPin = findViewById(R.id.btnPrayerAndPin)
        btnBackToKids = findViewById(R.id.btnBackToKids)
        rvApps = findViewById(R.id.rvParentApps)
    }

    private fun setupAppsGrid() {
        val orderedApps = AppOrderStorage.loadOrderedInstalledApps(this)
        val gridLayoutManager = GridLayoutManager(this, 5)
        rvApps.layoutManager = gridLayoutManager

        appAdapter = AppGridAdapter(
            apps = orderedApps,
            onAppClick = { app ->
                if (isReorderMode) {
                    Toast.makeText(
                        this,
                        "استخدم أزرار اليمين واليسار في الريموت لتحريك ${app.label}",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val launchIntent = packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
                        ?: packageManager.getLaunchIntentForPackage(app.packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(launchIntent)
                    } else {
                        Toast.makeText(this, "تعذر تشغيل التطبيق", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onOrderChanged = { updatedList ->
                AppOrderStorage.saveOrder(this, updatedList)
            }
        )
        rvApps.adapter = appAdapter
    }

    private fun setupButtons() {
        btnReorderMode.setOnClickListener {
            isReorderMode = !isReorderMode
            appAdapter.setReorderMode(isReorderMode)
            btnReorderMode.text = if (isReorderMode) "حفظ الترتيب" else "ترتيب البرامج"
            Toast.makeText(
                this,
                if (isReorderMode)
                    "وضع الترتيب مفعل: قف على أي تطبيق واضغط يمين/يسار بالريموت لتحريكه"
                else
                    "تم حفظ ترتيب البرامج بنجاح",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnSleepSettings.setOnClickListener { showAutoSleepDialog() }
        btnPrayerAndPin.setOnClickListener { showPrayerAndPinDialog() }
        btnBackToKids.setOnClickListener { finish() }
    }

    private fun loadPrayerTimes() {
        val prefs = getSharedPreferences("launcher_prefs", MODE_PRIVATE)
        val city = prefs.getString("prayer_city", "Oran") ?: "Oran"
        val country = prefs.getString("prayer_country", "Algeria") ?: "Algeria"
        tvPrayerCity.text = "مواقيت الصلاة ($city - $country)"

        PrayerTimesHelper.fetchTodayTimings(this, city, country) { timings ->
            tvFajr.text = "الفجر ${timings.fajr}"
            tvDhuhr.text = "الظهر ${timings.dhuhr}"
            tvAsr.text = "العصر ${timings.asr}"
            tvMaghrib.text = "المغرب ${timings.maghrib}"
            tvIsha.text = "العشاء ${timings.isha}"
            if (timings.hijriDate.isNotBlank()) {
                tvHijriDate.text = timings.hijriDate
            }
        }
    }

    private fun refreshSleepSummary() {
        val enabled = SleepScheduler.isEnabled(this)
        val hour = SleepScheduler.getHour(this)
        val minute = SleepScheduler.getMinute(this)
        val serviceActive = SleepService.isServiceEnabled(this)

        val timeText = String.format(Locale.US, "%02d:%02d", hour, minute)
        tvSleepSummary.text = when {
            !enabled -> "السبات التلقائي: معطل"
            !serviceActive -> "السبات ($timeText) — يرجى تفعيل خدمة إمكانية الوصول!"
            else -> "السبات التلقائي مفعل يومياً الساعة $timeText"
        }
    }

    private fun showAutoSleepDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }

        val switchEnable = Switch(this).apply {
            text = "تفعيل مؤقت السبات التلقائي"
            isChecked = SleepScheduler.isEnabled(this@ParentActivity)
            textSize = 16f
        }

        val timePicker = TimePicker(this).apply {
            setIs24HourView(true)
            hour = SleepScheduler.getHour(this@ParentActivity)
            minute = SleepScheduler.getMinute(this@ParentActivity)
        }

        val btnAccessibility = Button(this).apply {
            text = if (SleepService.isServiceEnabled(this@ParentActivity))
                "خدمة السبات مفعلة ✓ (فتح الإعدادات)"
            else
                "تفعيل خدمة إمكانية الوصول (مطلوب للسبات)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnTestSleep = Button(this).apply {
            text = "اختبار السبات الآن"
            setOnClickListener {
                if (!SleepService.triggerSleepNow()) {
                    Toast.makeText(
                        this@ParentActivity,
                        "فعّل خدمة (السبات التلقائي - X88 King) من إعدادات إمكانية الوصول أولاً",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        container.addView(switchEnable)
        container.addView(timePicker)
        container.addView(btnAccessibility)
        container.addView(btnTestSleep)

        AlertDialog.Builder(this)
            .setTitle("إعدادات السبات التلقائي")
            .setView(container)
            .setPositiveButton("حفظ") { _, _ ->
                SleepScheduler.saveAndSchedule(
                    this,
                    switchEnable.isChecked,
                    timePicker.hour,
                    timePicker.minute
                )
                refreshSleepSummary()
                Toast.makeText(this, "تم حفظ مؤقت السبات", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showPrayerAndPinDialog() {
        val prefs = getSharedPreferences("launcher_prefs", MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 28, 48, 12)
        }

        val presets = listOf(
            Triple("وهران — الجزائر (افتراضي)", "Oran", "Algeria"),
            Triple("الجزائر العاصمة — الجزائر", "Algiers", "Algeria"),
            Triple("قسنطينة — الجزائر", "Constantine", "Algeria"),
            Triple("مكة المكرمة — السعودية", "Makkah", "Saudi Arabia"),
            Triple("الرياض — السعودية", "Riyadh", "Saudi Arabia"),
            Triple("القاهرة — مصر", "Cairo", "Egypt"),
            Triple("تونس — تونس", "Tunis", "Tunisia"),
            Triple("الدار البيضاء — المغرب", "Casablanca", "Morocco"),
            Triple("دبي — الإمارات", "Dubai", "United Arab Emirates"),
            Triple("باريس — فرنسا", "Paris", "France"),
            Triple("اختيار دولة/مدينة أخرى يدوياً", "", "")
        )

        val etCity = EditText(this).apply {
            hint = "المدينة بالإنجليزية (مثال: Oran أو Algiers)"
            setText(prefs.getString("prayer_city", "Oran"))
        }
        val etCountry = EditText(this).apply {
            hint = "الدولة بالإنجليزية (مثال: Algeria أو Egypt)"
            setText(prefs.getString("prayer_country", "Algeria"))
        }

        val spinnerPresets = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(
                this@ParentActivity,
                android.R.layout.simple_spinner_dropdown_item,
                presets.map { it.first }
            )
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                var firstInit = true
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    if (firstInit) {
                        firstInit = false
                        return
                    }
                    val (_, presetCity, presetCountry) = presets[position]
                    if (presetCity.isNotEmpty() && presetCountry.isNotEmpty()) {
                        etCity.setText(presetCity)
                        etCountry.setText(presetCountry)
                    }
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            }
        }

        val etNewPin = EditText(this).apply {
            hint = "تغيير الرقم السري (4 أرقام - اتركه فارغاً للإبقاء)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(spinnerPresets)
        layout.addView(etCity)
        layout.addView(etCountry)
        layout.addView(etNewPin)

        AlertDialog.Builder(this)
            .setTitle("إعدادات مختار: الصلاة والرمز السري")
            .setView(layout)
            .setPositiveButton("حفظ") { _, _ ->
                val editor = prefs.edit()
                    .putString("prayer_city", etCity.text.toString().ifBlank { "Oran" })
                    .putString("prayer_country", etCountry.text.toString().ifBlank { "Algeria" })

                val pinCandidate = etNewPin.text.toString().trim()
                if (pinCandidate.length == 4) {
                    editor.putString("parent_pin", pinCandidate)
                }
                editor.apply()
                loadPrayerTimes()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun updateDigitalClock() {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        tvClock.text = sdf.format(Date())
        tvClock.postDelayed({ if (!isFinishing) updateDigitalClock() }, 30_000)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // السماح بتبديل ترتيب العنصر المركز عليه عبر D-Pad اليمين واليسار عندما يكون وضع الترتيب مفعلاً
        if (isReorderMode && (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            val focusedChild = rvApps.focusedChild
            if (focusedChild != null) {
                val pos = rvApps.getChildAdapterPosition(focusedChild)
                if (pos != RecyclerView.NO_POSITION) {
                    val delta = if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) 1 else -1 // RTL
                    val newPos = appAdapter.moveItem(pos, delta)
                    if (newPos != pos) {
                        rvApps.post {
                            rvApps.findViewHolderForAdapterPosition(newPos)?.itemView?.requestFocus()
                        }
                        return true
                    }
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
