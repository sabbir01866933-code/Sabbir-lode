package com.example.driverloader

import android.animation.ObjectAnimator
import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.animation.CycleInterpolator
import android.widget.*
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val script = "6.12.ko.sh"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLock()
    }

    private fun screen() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(60, 60, 60, 60)
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#3A1C71"), Color.parseColor("#D76D77"), Color.parseColor("#FFAF7B"))
        )
    }

    private fun label(t: String, size: Float) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        setPadding(0, 24, 0, 24)
    }

    private fun rounded(color: String) = GradientDrawable().apply {
        setColor(Color.parseColor(color))
        cornerRadius = 40f
    }

    private fun button(t: String, color: String) = Button(this).apply {
        text = t
        textSize = 18f
        setTextColor(Color.WHITE)
        background = rounded(color)
    }

    private fun showLock() {
        val root = screen()
        val lock = label("🔒", 80f)
        val pass = EditText(this).apply {
            hint = "পাসওয়ার্ড দিন"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            background = rounded("#FFFFFF")
            setPadding(30, 36, 30, 36)
        }
        val open = button("আনলক করুন", "#6A11CB")
        open.setOnClickListener {
            if (pass.text.toString() == "123") {
                open.isEnabled = false
                lock.text = "🔓"
                lock.animate().scaleX(1.6f).scaleY(1.6f).rotation(360f).setDuration(700)
                    .withEndAction {
                        root.animate().alpha(0f).setDuration(300).withEndAction { showHome() }
                    }
            } else {
                pass.error = "ভুল পাসওয়ার্ড"
                ObjectAnimator.ofFloat(lock, View.TRANSLATION_X, 0f, 30f).apply {
                    duration = 400
                    interpolator = CycleInterpolator(4f)
                }.start()
            }
        }
        root.addView(lock)
        root.addView(label("ড্রাইভার লোডার", 26f))
        root.addView(pass, LinearLayout.LayoutParams(-1, -2))
        root.addView(open, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 30 })
        setContentView(root)
    }

    private fun showHome() {
        val root = screen()
        val kernel = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf(script))
            background = rounded("#FFFFFF")
        }
        val result = label("লোড বাটনে ক্লিক করুন", 14f).apply {
            background = rounded("#99000000")
            setPadding(30, 30, 30, 30)
            setTextIsSelectable(true)
        }
        val load = button("লোড", "#1FAA59")
        load.setOnClickListener {
            load.isEnabled = false
            result.text = "লোড হচ্ছে..."
            thread {
                val message = loadDriver()
                runOnUiThread {
                    result.text = message
                    load.isEnabled = true
                }
            }
        }
        root.addView(label("নির্বাচিত কার্নাল", 20f))
        root.addView(kernel, LinearLayout.LayoutParams(-1, 140))
        root.addView(load, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 50 })
        root.addView(result, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 40 })
        setContentView(root)
    }

    // Success is shown only when the script really exits with code 0
    private fun loadDriver(): String = try {
        val file = File(filesDir, script)
        assets.open(script).use { input -> file.outputStream().use { input.copyTo(it) } }
        val log = File(cacheDir, "load.log")
        val process = ProcessBuilder("su", "-c", "sh '${file.absolutePath}'")
            .redirectErrorStream(true)
            .redirectOutput(log)
            .start()
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroy()
            "❌ এরর: সময় শেষ (৬০ সেকেন্ড)"
        } else if (process.exitValue() == 0) {
            "✅ ড্রাইভার লোড সাকসেসফুল\n${log.readText()}"
        } else {
            "❌ এরর (কোড ${process.exitValue()})\n${log.readText()}"
        }
    } catch (e: Exception) {
        "❌ এরর: ${e.message}"
    }
}
