package com.suhood.feature.focus

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.provider.Settings
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.random.Random

/**
 * Prayer-Pause style gate over a distracting app.
 * TYPE_ACCESSIBILITY_OVERLAY so it appears without relying on Activity start.
 * User must complete a mini-challenge (or has used 3/day) before continuing.
 */
object FocusChallengeOverlay {
    @Volatile private var root: View? = null
    @Volatile private var attachedWm: WindowManager? = null
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var suppressUntilMs: Long = 0L

    /**
     * True only while the overlay view is attached. Detached roots must not
     * block re-show (OEM can drop overlays after HOME / app switch).
     */
    fun isShowing(): Boolean {
        val v = root ?: return false
        return try {
            v.isAttachedToWindow
        } catch (_: Exception) {
            false
        }
    }

    fun isSuppressed(): Boolean = System.currentTimeMillis() < suppressUntilMs

    fun suppressBriefly(ms: Long = 2_000L) {
        suppressUntilMs = System.currentTimeMillis() + ms.coerceAtLeast(500L)
    }

    private fun clearIfDetached() {
        val v = root ?: return
        val attached = try {
            v.isAttachedToWindow
        } catch (_: Exception) {
            false
        }
        if (!attached) {
            root = null
            attachedWm = null
        }
    }

    fun hide(service: AccessibilityService) {
        handler.post {
            val v = root
            val wm = attachedWm ?: service.getSystemService(WindowManager::class.java)
            if (v != null && wm != null) {
                runCatching { wm.removeView(v) }
            }
            root = null
            attachedWm = null
        }
    }

    fun show(
        service: AccessibilityService,
        packageName: String,
        remainingChallenges: Int
    ) {
        handler.post {
            clearIfDetached()
            if (isShowing()) return@post
            val ctx = service
            val density = ctx.resources.displayMetrics.density
            fun dp(v: Int): Int = (v * density).toInt()

            val container = FrameLayout(ctx).apply {
                setBackgroundColor(Color.parseColor("#F008090B"))
                isClickable = true
                isFocusable = true
            }

            val scroll = ScrollView(ctx)
            val col = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(24), dp(48), dp(24), dp(32))
            }

            col.addView(TextView(ctx).apply {
                text = "Suhood"
                setTextColor(Color.parseColor("#C7CBD1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                letterSpacing = 0.15f
            })
            col.addView(TextView(ctx).apply {
                text = "Pause before you scroll"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }, lp(dp(12)))
            col.addView(TextView(ctx).apply {
                text = if (remainingChallenges > 0)
                    "Complete a short Islamic pause · $remainingChallenges of 3 left today"
                else
                    "You've used all 3 mindful pauses today"
                setTextColor(Color.parseColor("#9AA3AE"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
            }, lp(dp(8)))

            val kind = Random.nextInt(3)
            when {
                remainingChallenges <= 0 -> {
                    col.addView(card(ctx, density) {
                        it.addView(tv(ctx, "Come back tomorrow for more pauses, or return to home.", 15, "#B8BEC6"))
                        it.addView(btn(ctx, density, "Return home") {
                            hide(service)
                            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                        }, lp(dp(16)))
                    }, lp(dp(24)))
                }
                kind == 0 -> addTasbeeh(ctx, col, density, service)
                kind == 1 -> addDhikrQuiz(ctx, col, density, service)
                else -> addAyah(ctx, col, density, service)
            }

            col.addView(TextView(ctx).apply {
                text = "After you finish, you get a few minutes with the app."
                setTextColor(Color.parseColor("#6B7280"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
            }, lp(dp(20)))

            scroll.addView(col)
            container.addView(scroll, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            ).apply {
                flags = flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                flags = flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            }
            val wm = service.getSystemService(WindowManager::class.java) ?: return@post
            val added = runCatching {
                wm.addView(container, params)
                true
            }.getOrDefault(false)
            if (added) {
                root = container
                attachedWm = wm
            }
        }
    }


    /**
     * Display-over-apps fallback when AccessibilityService is not connected.
     * Same UI as [show], but TYPE_APPLICATION_OVERLAY.
     */
    fun showFromContext(context: android.content.Context, packageName: String, remainingChallenges: Int) {
        handler.post {
            val app = context.applicationContext
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(app)) {
                return@post
            }
            clearIfDetached()
            if (isShowing()) return@post
            val density = app.resources.displayMetrics.density
            fun dp(v: Int): Int = (v * density).toInt()

            val container = android.widget.FrameLayout(app).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#F008090B"))
                isClickable = true
                isFocusable = true
            }
            val scroll = android.widget.ScrollView(app)
            val col = android.widget.LinearLayout(app).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                setPadding(dp(24), dp(48), dp(24), dp(32))
            }
            col.addView(android.widget.TextView(app).apply {
                text = "Suhood"
                setTextColor(android.graphics.Color.parseColor("#C7CBD1"))
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = android.view.Gravity.CENTER
            })
            col.addView(android.widget.TextView(app).apply {
                text = "Pause before you scroll"
                setTextColor(android.graphics.Color.WHITE)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 26f)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                gravity = android.view.Gravity.CENTER
            }, lp(dp(12)))
            col.addView(android.widget.TextView(app).apply {
                text = if (remainingChallenges > 0)
                    "Complete a short Islamic pause · $remainingChallenges of 3 left today"
                else
                    "You've used all 3 mindful pauses today"
                setTextColor(android.graphics.Color.parseColor("#9AA3AE"))
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = android.view.Gravity.CENTER
            }, lp(dp(8)))
            col.addView(card(app, density) {
                it.addView(tv(app, "This app is limited right now.", 15, "#B8BEC6"))
                it.addView(btn(app, density, "Return home") {
                    hideFromContext(app)
                    runCatching {
                        app.startActivity(
                            Intent(Intent.ACTION_MAIN)
                                .addCategory(Intent.CATEGORY_HOME)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }, lp(dp(16)))
            }, lp(dp(24)))
            scroll.addView(col)
            container.addView(
                scroll,
                android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                android.graphics.PixelFormat.TRANSLUCENT
            ).apply {
                flags = flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                flags = flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            }
            val wm = app.getSystemService(WindowManager::class.java) ?: return@post
            val added = runCatching {
                wm.addView(container, params)
                true
            }.getOrDefault(false)
            if (added) {
                root = container
                attachedWm = wm
            }
        }
    }

    fun hideFromContext(context: android.content.Context) {
        handler.post {
            val v = root
            val wm = attachedWm
                ?: context.applicationContext.getSystemService(WindowManager::class.java)
            if (v != null && wm != null) {
                runCatching { wm.removeView(v) }
            }
            root = null
            attachedWm = null
        }
    }

    private fun completeAndDismiss(service: AccessibilityService) {
        suppressUntilMs = System.currentTimeMillis() + 2_000L
        FocusChallengeStore.get(service).recordChallengeCompleted()
        hide(service)
        // Allow the blocked app — short pass is active; do not HOME again
    }

    private fun addTasbeeh(
        ctx: android.content.Context,
        col: LinearLayout,
        density: Float,
        service: AccessibilityService
    ) {
        fun dp(v: Int): Int = dpx(density, v)
        val phrases = listOf("SubhanAllah", "Alhamdulillah", "Allahu Akbar")
        val target = phrases.random()
        val need = 33
        var count = 0
        val countTv = tv(ctx, "0 / $need", 36, "#9FE8C8").apply {
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        col.addView(card(ctx, density) {
            it.addView(tv(ctx, "Tasbeeh", 13, "#C7CBD1"))
            it.addView(tv(ctx, "Count $need — like classic dhikr", 14, "#9AA3AE"), lp(dp(4)))
            it.addView(tv(ctx, target, 28, "#FFFFFF").apply {
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }, lp(dp(12)))
            it.addView(countTv, lp(dp(8)))
            it.addView(btn(ctx, density, "Tap") {
                count++
                countTv.text = "$count / $need"
                if (count >= need) completeAndDismiss(service)
            }, lp(dp(16)))
        }, lp(dp(24)))
    }

    private fun addDhikrQuiz(
        ctx: android.content.Context,
        col: LinearLayout,
        density: Float,
        service: AccessibilityService
    ) {
        fun dp(v: Int): Int = dpx(density, v)
        val pairs = listOf(
            "Glory be to Allah" to "SubhanAllah",
            "Praise be to Allah" to "Alhamdulillah",
            "Allah is the Greatest" to "Allahu Akbar",
            "There is no god but Allah" to "La ilaha illallah"
        )
        val (meaning, answer) = pairs.random()
        val options = pairs.map { it.second }.shuffled()
        col.addView(card(ctx, density) {
            it.addView(tv(ctx, "Dhikr quiz", 13, "#C7CBD1"))
            it.addView(tv(ctx, "What is the Arabic for:", 14, "#9AA3AE"), lp(dp(8)))
            it.addView(tv(ctx, meaning, 18, "#FFFFFF").apply {
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }, lp(dp(8)))
            options.forEach { opt ->
                it.addView(btn(ctx, density, opt) {
                    if (opt == answer) completeAndDismiss(service)
                }, lp(dp(8)))
            }
        }, lp(dp(24)))
    }

    private fun addAyah(
        ctx: android.content.Context,
        col: LinearLayout,
        density: Float,
        service: AccessibilityService
    ) {
        fun dp(v: Int): Int = dpx(density, v)
        data class A(val ar: String, val en: String)
        val ayah = listOf(
            A("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah, the Most Gracious, the Most Merciful."),
            A("إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "You alone we worship, and You alone we ask for help."),
            A("قُلْ هُوَ اللَّهُ أَحَدٌ", "Say: He is Allah, the One.")
        ).random()
        col.addView(card(ctx, density) {
            it.addView(tv(ctx, "Quran · reflect", 13, "#C7CBD1"))
            it.addView(tv(ctx, ayah.ar, 24, "#FFFFFF").apply {
                gravity = Gravity.CENTER
                setLineSpacing(8f, 1f)
            }, lp(dp(12)))
            it.addView(tv(ctx, ayah.en, 15, "#B8BEC6").apply {
                gravity = Gravity.CENTER
            }, lp(dp(8)))
            it.addView(btn(ctx, density, "I reflected — Continue") {
                completeAndDismiss(service)
            }, lp(dp(16)))
        }, lp(dp(24)))
    }

    private fun dpx(density: Float, v: Int): Int = (v * density).toInt()

    private fun card(
        ctx: android.content.Context,
        density: Float,
        build: (LinearLayout) -> Unit
    ): LinearLayout {
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dpx(density, 20), dpx(density, 20), dpx(density, 20), dpx(density, 20))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#331A2228"))
                cornerRadius = dpx(density, 22).toFloat()
                setStroke(dpx(density, 1), Color.parseColor("#44FFFFFF"))
            }
            build(this)
        }
    }

    private fun btn(
        ctx: android.content.Context,
        density: Float,
        label: String,
        onClick: () -> Unit
    ): TextView {
        return TextView(ctx).apply {
            text = label
            setTextColor(Color.parseColor("#9FE8C8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dpx(density, 16), dpx(density, 14), dpx(density, 16), dpx(density, 14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A2E2A"))
                cornerRadius = dpx(density, 28).toFloat()
                setStroke(dpx(density, 1), Color.parseColor("#669FE8C8"))
            }
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            isEnabled = true
            elevation = dpx(density, 6).toFloat()
            setOnClickListener {
                suppressUntilMs = System.currentTimeMillis() + 2_000L
                onClick()
            }
        }
    }

    private fun tv(ctx: android.content.Context, text: String, sp: Int, color: String) =
        TextView(ctx).apply {
            this.text = text
            setTextColor(Color.parseColor(color))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp.toFloat())
            gravity = Gravity.CENTER
        }

    private fun lp(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = top }
}
