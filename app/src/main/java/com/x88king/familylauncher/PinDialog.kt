package com.x88king.familylauncher

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.Window
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

class PinDialog(
    context: Context,
    private val onSuccess: () -> Unit
) : Dialog(context) {

    private var enteredPin = ""
    private lateinit var tvPinDots: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_pin)

        tvPinDots = findViewById(R.id.tvPinDots)
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val savedPin = prefs.getString("parent_pin", "1558") ?: "1558"

        val digitIds = listOf(
            R.id.btnPin0 to "0", R.id.btnPin1 to "1", R.id.btnPin2 to "2",
            R.id.btnPin3 to "3", R.id.btnPin4 to "4", R.id.btnPin5 to "5",
            R.id.btnPin6 to "6", R.id.btnPin7 to "7", R.id.btnPin8 to "8",
            R.id.btnPin9 to "9"
        )

        digitIds.forEach { (id, digit) ->
            findViewById<Button>(id).setOnClickListener {
                if (enteredPin.length < 4) {
                    enteredPin += digit
                    refreshDots()
                    if (enteredPin.length == 4) {
                        if (enteredPin == savedPin) {
                            dismiss()
                            onSuccess()
                        } else {
                            Toast.makeText(context, "الرقم السري غير صحيح", Toast.LENGTH_SHORT).show()
                            enteredPin = ""
                            refreshDots()
                        }
                    }
                }
            }
        }

        findViewById<Button>(R.id.btnPinClear).setOnClickListener {
            enteredPin = ""
            refreshDots()
        }

        findViewById<Button>(R.id.btnPinCancel).setOnClickListener {
            dismiss()
        }

        // التركيز المبدئي على رقم 1 لسهولة التنقل بالريموت
        findViewById<Button>(R.id.btnPin1).requestFocus()
    }

    private fun refreshDots() {
        val filled = "● ".repeat(enteredPin.length)
        val empty = "○ ".repeat(4 - enteredPin.length)
        tvPinDots.text = (filled + empty).trim()
    }
}
