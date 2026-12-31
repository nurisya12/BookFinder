package com.example.bookfinder
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.SharedPreferences
import android.widget.*
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.OnBackPressedCallback
import android.text.SpannableString
import android.text.Editable
import android.text.TextWatcher
import android.text.style.ImageSpan
import androidx.core.graphics.withTranslation
import androidx.core.graphics.withScale
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : AppCompatActivity() {

    private val ink = "#421B2C".toColorInt()
    private val rose = "#A52F5C".toColorInt()
    private val muted = "#806D75".toColorInt()
    private val bg = "#FFF5F8".toColorInt()
    private val pink = "#FADBE7".toColorInt()
    private val white = Color.WHITE

    data class Book(
        val title: String,
        val author: String,
        val year: Int,
        val rating: String,
        val genre: String,
        val color: String,
        val description: String = ""
    )

    private val books = mutableListOf(
        Book("Atomic Habits", "James Clear", 2018, "4.7", "Self-Help", "#E9CDA5", "Panduan membangun kebiasaan kecil yang memberikan perubahan besar."),
        Book("The Midnight Library", "Matt Haig", 2020, "4.6", "Fiksi", "#2D3A5E", "Nora menemukan perpustakaan misterius berisi berbagai kemungkinan kehidupan."),
        Book("Dune", "Frank Herbert", 1965, "4.8", "Fiksi", "#B5652F", "Kisah Paul Atreides di planet gurun Arrakis."),
        Book("Laskar Pelangi", "Andrea Hirata", 2005, "4.6", "Fiksi", "#BE456F", "Kisah persahabatan dan semangat belajar anak-anak Belitung."),
        Book("Bumi", "Tere Liye", 2014, "4.5", "Fiksi", "#326566"),
        Book("Harry Potter and the Philosopher's Stone", "J.K. Rowling", 1997, "4.7", "Fiksi", "#244A6A", "Harry Potter mengetahui bahwa dirinya seorang penyihir dan diterima di Hogwarts."),
        Book("Harry Potter and the Chamber of Secrets", "J.K. Rowling", 1998, "4.6", "Fiksi", "#275D50"),
        Book("Harry Potter and the Prisoner of Azkaban", "J.K. Rowling", 1999, "4.7", "Fiksi", "#4C3569"),
        Book("Harry Potter and the Goblet of Fire", "J.K. Rowling", 2000, "4.6", "Fiksi", "#70432F"),
        Book("Harry Potter and the Order of the Phoenix", "J.K. Rowling", 2003, "4.5", "Fiksi", "#283F72"),
        Book("Harry Potter and the Half-Blood Prince", "J.K. Rowling", 2005, "4.6", "Fiksi", "#31594F"),
        Book("Harry Potter and the Deathly Hallows", "J.K. Rowling", 2007, "4.8", "Fiksi", "#562C31"),
        Book("Pride and Prejudice", "Jane Austen", 1813, "4.5", "Romance", "#D3E1CF"),
        Book("Jane Eyre", "Charlotte Brontë", 1847, "4.4", "Romance", "#55394D"),
        Book("Persuasion", "Jane Austen", 1817, "4.3", "Romance", "#C5DFE9"),
        Book("Me Before You", "Jojo Moyes", 2012, "4.4", "Romance", "#B73349"),
        Book("Dilan 1990", "Pidi Baiq", 2014, "4.3", "Romance", "#3D608A"),
        Book("A Brief History of Time", "Stephen Hawking", 1988, "4.6", "Sains", "#19233F"),
        Book("Cosmos", "Carl Sagan", 1980, "4.7", "Sains", "#392C60"),
        Book("The Selfish Gene", "Richard Dawkins", 1976, "4.4", "Sains", "#22745F"),
        Book("On the Origin of Species", "Charles Darwin", 1859, "4.3", "Sains", "#D8CCAC"),
        Book("Astrophysics for People in a Hurry", "Neil deGrasse Tyson", 2017, "4.4", "Sains", "#125578")
    )

    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var prefs: SharedPreferences

    private lateinit var poppinsRegular: Typeface
    private lateinit var poppinsMedium: Typeface
    private lateinit var poppinsSemiBold: Typeface
    private lateinit var poppinsBold: Typeface

    private var page = "splash"
    private var tab = "Beranda"
    private var category = "Semua"
    private var query = ""
    private var sort = "Relevan"
    private var limit = 5
    private var selected: Book? = null
    private var detailOrigin = "Beranda"
    private var fontSize = 16f
    private var readPage = 1

    private val favorites = linkedSetOf<String>()
    private val history = linkedMapOf<String, Long>()

    private var remote = emptyList<Book>()
    private var requestId = 0
    private var isLoadingSearch = false


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (page == "splash") finish() else back()
                }
            }
        )

        prefs = getSharedPreferences("bookfinder", MODE_PRIVATE)

        loadPoppinsFont()

        favorites.addAll(
            prefs.getStringSet("favorites", emptySet()) ?: emptySet()
        )

        try {
            val a = JSONArray(prefs.getString("history", "[]"))

            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                history[o.getString("q")] = o.getLong("time")
            }
        } catch (_: Exception) {
        }

        splash()
    }

    private fun save() {
        prefs.edit {
            putStringSet("favorites", favorites.toSet())
        }

        val a = JSONArray()

        history.forEach { (q, t) ->
            a.put(
                JSONObject()
                    .put("q", q)
                    .put("time", t)
            )
        }

        prefs.edit {
            putString("history", a.toString())
        }
    }

    private fun d(n: Int) =
        (n * resources.displayMetrics.density + .5f).toInt()


    private fun loadPoppinsFont() {
        poppinsRegular = Typeface.createFromAsset(
            assets,
            "fonts/Poppins-Regular.ttf"
        )

        poppinsMedium = Typeface.createFromAsset(
            assets,
            "fonts/Poppins-Medium.ttf"
        )

        poppinsSemiBold = Typeface.createFromAsset(
            assets,
            "fonts/Poppins-SemiBold.ttf"
        )

        poppinsBold = Typeface.createFromAsset(
            assets,
            "fonts/Poppins-Bold.ttf"
        )
    }

    private fun color(s: String) = s.toColorInt()

    private fun shape(
        c: Int,
        radius: Int,
        stroke: Int? = null
    ): GradientDrawable =
        GradientDrawable().apply {
            setColor(c)
            cornerRadius = d(radius).toFloat()

            if (stroke != null) {
                setStroke(d(1), stroke)
            }
        }

    private class HeartDrawable(
        private val filled: Boolean,
        private val heartColor: Int,
        private val iconSize: Int
    ) : Drawable() {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = heartColor
            style = if (filled) Paint.Style.FILL else Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        private val path = Path().apply {
            moveTo(12f, 20f)
            cubicTo(10f, 18f, 3f, 13f, 3f, 8.5f)
            cubicTo(3f, 3f, 9f, 2f, 12f, 7f)
            cubicTo(15f, 2f, 21f, 3f, 21f, 8.5f)
            cubicTo(21f, 13f, 14f, 18f, 12f, 20f)
            close()
        }

        override fun getIntrinsicWidth() = iconSize

        override fun getIntrinsicHeight() = iconSize

        override fun draw(canvas: Canvas) {
            canvas.withTranslation(
                bounds.left.toFloat(),
                bounds.top.toFloat()
            ) {
                withScale(
                    bounds.width() / 24f,
                    bounds.height() / 24f,
                    0f,
                    0f
                ) {
                    drawPath(path, paint)
                }
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(
            colorFilter: android.graphics.ColorFilter?
        ) {
            paint.colorFilter = colorFilter
        }

        @Suppress("OVERRIDE_DEPRECATION")
        override fun getOpacity() =
            android.graphics.PixelFormat.TRANSLUCENT
    }

    private fun heartText(
        v: TextView,
        filled: Boolean,
        c: Int
    ) {
        val heart = HeartDrawable(filled, c, d(19))
        heart.setBounds(0, 0, d(19), d(19))

        val label = SpannableString("\uFFFC\u00A0${v.text}")

        label.setSpan(
            ImageSpan(heart),
            0,
            1,
            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        v.setCompoundDrawables(null, null, null, null)
        v.text = label
        v.gravity = Gravity.CENTER
        v.includeFontPadding = false
    }

    // Menu Navigasi

    private fun navigationIcon(
        type: String,
        iconColor: Int
    ): View {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val path = Path()

        return object : View(this@MainActivity) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                canvas.withScale(
                    width / 24f,
                    height / 24f,
                    0f,
                    0f
                ) {
                    when (type) {
                        "home" -> {
                            path.reset()
                            path.moveTo(3f, 11f)
                            path.lineTo(12f, 3f)
                            path.lineTo(21f, 11f)
                            path.moveTo(5f, 10f)
                            path.lineTo(5f, 21f)
                            path.lineTo(19f, 21f)
                            path.lineTo(19f, 10f)

                            canvas.drawPath(path, paint)

                            canvas.drawRoundRect(
                                9f,
                                14f,
                                15f,
                                21f,
                                1f,
                                1f,
                                paint
                            )
                        }

                        "search" -> {
                            canvas.drawCircle(
                                10f,
                                10f,
                                6.5f,
                                paint
                            )

                            canvas.drawLine(
                                15f,
                                15f,
                                21f,
                                21f,
                                paint
                            )
                        }

                        "library" -> {
                            path.reset()

                            path.moveTo(3f, 5f)
                            path.lineTo(6f, 5f)
                            path.lineTo(6f, 19f)
                            path.lineTo(3f, 19f)
                            path.close()

                            canvas.drawPath(path, paint)

                            path.reset()
                            path.moveTo(9f, 4f)
                            path.lineTo(13f, 4f)
                            path.lineTo(15f, 19f)
                            path.lineTo(11f, 19f)
                            path.close()

                            canvas.drawPath(path, paint)

                            path.reset()
                            path.moveTo(17f, 5f)
                            path.lineTo(20f, 5f)
                            path.lineTo(21f, 19f)
                            path.lineTo(18f, 19f)
                            path.close()

                            canvas.drawPath(path, paint)
                        }

                        "menu" -> {
                            canvas.drawLine(
                                4f, 6f, 20f, 6f, paint
                            )

                            canvas.drawLine(
                                4f, 12f, 20f, 12f, paint
                            )

                            canvas.drawLine(
                                4f, 18f, 20f, 18f, paint
                            )
                        }
                    }
                }
            }
        }
    }

    // Ikon kategori dan menu yang digambar menggunakan Canvas.
    private fun categoryIcon(type: String): View {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = rose
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val path = Path()

        return object : View(this) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                canvas.withScale(
                    width / 24f,
                    height / 24f,
                    0f,
                    0f
                ) {
                    when (type) {
                        // Ikon buku terbuka.
                        "book" -> {
                            path.reset()
                            path.moveTo(12f, 7f)
                            path.cubicTo(9f, 4f, 5f, 4f, 2f, 6f)
                            path.lineTo(2f, 20f)
                            path.cubicTo(5f, 18f, 9f, 18f, 12f, 21f)
                            path.cubicTo(15f, 18f, 19f, 18f, 22f, 20f)
                            path.lineTo(22f, 6f)
                            path.cubicTo(19f, 4f, 15f, 4f, 12f, 7f)
                            path.close()

                            canvas.drawPath(path, paint)
                            canvas.drawLine(12f, 7f, 12f, 21f, paint)
                        }

                        // Ikon bookmark.
                        "bookmark" -> {
                            path.reset()
                            path.moveTo(6f, 3f)
                            path.lineTo(18f, 3f)
                            path.lineTo(18f, 21f)
                            path.lineTo(12f, 17f)
                            path.lineTo(6f, 21f)
                            path.close()

                            canvas.drawPath(path, paint)
                        }

                        // Ikon pencarian.
                        "search" -> {
                            canvas.drawCircle(10.5f, 10.5f, 6.5f, paint)
                            canvas.drawLine(
                                15.5f,
                                15.5f,
                                21f,
                                21f,
                                paint
                            )
                        }

                        // Ikon hati.
                        "heart" -> {
                            path.reset()
                            path.moveTo(12f, 21f)
                            path.cubicTo(10f, 19f, 3f, 13f, 3f, 8f)
                            path.cubicTo(3f, 2f, 10f, 1f, 12f, 7f)
                            path.cubicTo(14f, 1f, 21f, 2f, 21f, 8f)
                            path.cubicTo(21f, 13f, 14f, 19f, 12f, 21f)
                            path.close()

                            canvas.drawPath(path, paint)
                        }

                        // Ikon labu eksperimen.
                        "flask" -> {
                            path.reset()
                            path.moveTo(9f, 3f)
                            path.lineTo(15f, 3f)
                            path.moveTo(10f, 3f)
                            path.lineTo(10f, 10f)
                            path.lineTo(4f, 20f)
                            path.quadTo(3f, 22f, 6f, 22f)
                            path.lineTo(18f, 22f)
                            path.quadTo(21f, 22f, 20f, 20f)
                            path.lineTo(14f, 10f)
                            path.lineTo(14f, 3f)

                            canvas.drawPath(path, paint)
                            canvas.drawLine(7f, 16f, 17f, 16f, paint)
                        }

                        // Ikon bintang.
                        "star" -> {
                            path.reset()

                            for (i in 0 until 10) {
                                val angle = Math.toRadians(
                                    -90.0 + i * 36.0
                                )

                                val radius =
                                    if (i % 2 == 0) 10.5f else 4.8f

                                val x = 12f +
                                        (cos(angle) * radius).toFloat()

                                val y = 12f +
                                        (sin(angle) * radius).toFloat()

                                if (i == 0) {
                                    path.moveTo(x, y)
                                } else {
                                    path.lineTo(x, y)
                                }
                            }

                            path.close()
                            canvas.drawPath(path, paint)
                        }
                    }
                }
            }
        }
    }

    private fun splashLogo(): View {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = rose
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val path = Path()

        return object : View(this@MainActivity) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                canvas.withScale(
                    width / 180f,
                    height / 140f,
                    0f,
                    0f
                ) {
                    // Buku bagian kiri.
                    path.reset()
                    path.moveTo(88f, 25f)
                    path.cubicTo(65f, 7f, 35f, 10f, 13f, 23f)
                    path.lineTo(13f, 104f)
                    path.cubicTo(40f, 92f, 66f, 91f, 88f, 108f)
                    canvas.drawPath(path, paint)

                    // Buku bagian kanan.
                    path.reset()
                    path.moveTo(88f, 25f)
                    path.cubicTo(110f, 7f, 140f, 10f, 163f, 23f)
                    path.lineTo(163f, 104f)
                    path.cubicTo(138f, 92f, 112f, 91f, 88f, 108f)
                    canvas.drawPath(path, paint)

                    // Garis tengah buku.
                    canvas.drawLine(
                        88f, 25f,
                        88f, 108f,
                        paint
                    )

                    // Garis halaman kiri.
                    canvas.drawArc(
                        27f, 38f, 70f, 55f,
                        190f, 145f,
                        false, paint
                    )

                    canvas.drawArc(
                        27f, 59f, 70f, 76f,
                        190f, 145f,
                        false, paint
                    )

                    // Kaca pembesar.
                    canvas.drawCircle(
                        123f,
                        69f,
                        29f,
                        paint
                    )

                    // Pegangan kaca pembesar.
                    canvas.drawLine(
                        144f, 91f,
                        170f, 117f,
                        paint
                    )

                    canvas.drawLine(
                        150f, 97f,
                        176f, 123f,
                        paint
                    )
                }
            }
        }
    }

    private fun col() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun pad(v: View, n: Int) {
        v.setPadding(d(n), d(n), d(n), d(n))
    }

    private fun txt(
        s: String,
        size: Float = 14f,
        c: Int = ink,
        bold: Boolean = false
    ): TextView =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(c)

            typeface = if (bold) {
                poppinsSemiBold
            } else {
                poppinsRegular
            }

            gravity = Gravity.CENTER_VERTICAL
        }

    private fun weight(p: LinearLayout, v: View) {
        p.addView(v, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun add(
        parent: LinearLayout,
        view: View,
        width: Int = -1,
        height: Int = -2,
        top: Int = 0,
        bottom: Int = 0
    ) {
        val params = LinearLayout.LayoutParams(
            if (width > 0) d(width) else width,
            if (height > 0) d(height) else height
        )

        params.topMargin = d(top)
        params.bottomMargin = d(bottom)

        parent.addView(view, params)
    }

    private fun arrowButton(): FrameLayout {

        val path = Path().apply {
            moveTo(-2f, -5f)
            lineTo(3f, 0f)
            lineTo(-2f, 5f)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            style = Paint.Style.STROKE
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        return FrameLayout(this).apply {
            background = shape(rose, 50)
            setPadding(0, 0, 0, 0)

            val arrow = object : View(this@MainActivity) {

                override fun onDraw(canvas: Canvas) {
                    super.onDraw(canvas)

                    val density = resources.displayMetrics.density

                    canvas.withTranslation(width / 2f, height / 2f) {
                        withScale(density, density, 0f, 0f) {
                            drawPath(path, paint)
                        }
                    }
                }
            }

            addView(
                arrow,
                FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)
            )
        }
    }

    private fun reset(name: String, nav: Boolean = true) {
        page = name

        root = col().apply {
            setBackgroundColor(bg)
            isFocusableInTouchMode = true
        }

        setContentView(root)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        body = col().apply {
            setPadding(d(18), d(0), d(18), d(18))
        }

        scroll.addView(body)

        if (nav) {
            navigation()
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, i ->

            val systemBars = i.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            val ime = i.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            val keyboardVisible = ime.bottom > 0

            // Padding root hanya mengikuti ukuran system bar.
            // Jangan tambahkan tinggi keyboard lagi.
            root.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            // Jarak atas tetap sama saat keyboard muncul.
            body.setPadding(
                d(18),
                d(0),
                d(18),
                d(18)
            )

            // Sembunyikan navigasi ketika keyboard terbuka.
            if (nav && root.childCount > 1) {
                root.getChildAt(1).visibility =
                    if (keyboardVisible) View.GONE else View.VISIBLE
            }

            i
        }

        ViewCompat.requestApplyInsets(root)
    }

    private fun navigation() {
        val bar = row().apply {
            background = shape(pink, 20)
            setPadding(
                d(4),
                d(4),
                d(4),
                d(4)
            )
            gravity = Gravity.CENTER
            clipToOutline = true
        }

        root.addView(
            bar,
            LinearLayout.LayoutParams(
                -1,
                d(64)
            )
        )

        val menus = listOf(
            Triple("Beranda", "home", "Beranda"),
            Triple("Cari", "search", "Cari"),
            Triple("Daftar Buku", "library", "Daftar Buku"),
            Triple("Lainnya", "menu", "Lainnya")
        )

        menus.forEach { (name, icon, destination) ->
            val active = tab == name
            val iconColor = if (active) rose else muted

            val item = col().apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true

                setOnClickListener {
                    tab = destination
                    openTab()
                }
            }

            val iconView = navigationIcon(
                icon,
                iconColor
            )

            add(
                item,
                iconView,
                24,
                24
            )

            val label = txt(
                name,
                10f,
                iconColor,
                active
            ).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                maxLines = 1
            }

            add(
                item,
                label,
                -1,
                16,
                2
            )

            bar.addView(
                item,
                LinearLayout.LayoutParams(
                    0,
                    -1,
                    1f
                )
            )
        }
    }

    private fun openTab() {
        when (tab) {
            "Beranda" -> home()
            "Cari" -> search()

            "Daftar Buku" -> {
                category = "Semua"
                listBooks()
            }

            else -> more()
        }
    }

    private fun heading(
        s: String,
        action: (() -> Unit)? = null,
        symbol: String = "‹"
    ) {
        val r = row()

        val back = txt(symbol, 26f).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false

            if (action != null) {
                setOnClickListener { action() }
            }
        }

        add(r, back, 36, 42)

        weight(
            r,
            txt(s, 17f, ink, true).apply {
                gravity = Gravity.CENTER
            }
        )

        add(r, View(this), 36, 42)
        add(body, r, -1, 48, 0, 10)
    }

    private fun button(
        s: String,
        filled: Boolean = true,
        action: () -> Unit
    ): TextView {

        val isHeart = s.startsWith("♡") || s.startsWith("♥")
        val label = if (isHeart) s.substring(1).trimStart() else s
        val c = if (filled) white else rose

        return txt(label, 14f, c, true).apply {
            gravity = Gravity.CENTER
            background = shape(
                if (filled) rose else white,
                24,
                rose
            )

            if (isHeart) {
                heartText(this, s.startsWith("♥"), c)
            }

            setOnClickListener { action() }
        }
    }

    private fun splash() {
        reset("splash", false)

        root.setBackgroundColor(
            color("#FFE7ED")
        )

        body.setBackgroundColor(
            color("#FFE7ED")
        )

        body.gravity = Gravity.CENTER_HORIZONTAL

        // Jarak bagian atas.
        body.addView(
            View(this),
            LinearLayout.LayoutParams(
                -1,
                0,
                1f
            )
        )

        // Logo buku dan kaca pembesar.
        add(
            body,
            splashLogo(),
            180,
            140
        )

        // Nama aplikasi.
        add(
            body,
            txt(
                "BookFinder",
                32f,
                color("#76213F"),
                true
            ).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
            },
            -1,
            46,
            16
        )

        // Tagline aplikasi.
        add(
            body,
            txt(
                "Find Your Next\nFavorite Book ♡",
                18f,
                color("#421B2C")
            ).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                setLineSpacing(
                    d(5).toFloat(),
                    1f
                )
            },
            -1,
            54,
            12
        )

        // Label Discover, Search, Read.
        add(
            body,
            txt(
                "Discover · Search · Read",
                12f,
                color("#421B2C"),
                true
            ).apply {
                gravity = Gravity.CENTER
                background = shape(
                    Color.WHITE,
                    30
                )
                includeFontPadding = false
            },
            190,
            42,
            16
        )

        // Jarak menuju tombol bawah.
        body.addView(
            View(this),
            LinearLayout.LayoutParams(
                -1,
                0,
                1.4f
            )
        )

        // Tombol Mulai Jelajahi.
        val exploreButton = row().apply {
            gravity = Gravity.CENTER
            background = shape(
                color("#A52F5C"),
                30
            )
            isClickable = true
            isFocusable = true

            setOnClickListener {
                tab = "Beranda"
                home()
            }
        }

        // Ikon buku terbuka berwarna putih.
        add(
            exploreButton,
            detailButtonIcon(
                Color.WHITE
            ),
            17,
            17
        )

        // Tulisan Mulai Jelajahi.
        add(
            exploreButton,
            txt(
                "Mulai Jelajahi",
                13f,
                Color.WHITE,
                true
            ).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                setPadding(
                    d(8),
                    0,
                    0,
                    0
                )
            },
            -2,
            32
        )

        // Menempatkan tombol di bagian bawah layar.
        add(
            body,
            exploreButton,
            -1,
            48,
            0,
            14
        )
    }

    private fun section(
        s: String,
        link: String? = null,
        action: (() -> Unit)? = null
    ) {
        val r = row()

        weight(r, txt(s, 16f, ink, true))

        if (link != null) {
            add(
                r,
                txt(link, 11f, rose, true).apply {
                    if (action != null) {
                        setOnClickListener { action() }
                    }
                }
            )
        }

        add(body, r, -1, 34, 12, 4)
    }

    private fun bookmarkIcon(action: () -> Unit): ImageView =
        ImageView(this).apply {
            setImageResource(R.drawable.ic_bookmark)
            setColorFilter(rose)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "Buku Tersimpan"
            setPadding(0, 0, 0, 0)
            setOnClickListener { action() }
        }

    private fun bookmarkDrawable(filled: Boolean): Drawable {
        val drawable = object : Drawable() {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rose
                style = if (filled) Paint.Style.FILL else Paint.Style.STROKE
                strokeWidth = 2f
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
            }

            private val path = Path().apply {
                moveTo(6f, 3f)
                lineTo(18f, 3f)
                lineTo(18f, 21f)
                lineTo(12f, 17f)
                lineTo(6f, 21f)
                close()
            }

            override fun draw(canvas: Canvas) {
                canvas.withTranslation(bounds.left.toFloat(), bounds.top.toFloat()) {
                    withScale(bounds.width() / 24f, bounds.height() / 24f, 0f, 0f) {
                        drawPath(path, paint)
                    }
                }
            }

            override fun setAlpha(alpha: Int) {
                paint.alpha = alpha
            }

            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
                paint.colorFilter = colorFilter
            }

            @Suppress("OVERRIDE_DEPRECATION")
            override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
        }

        return drawable
    }

    private fun home() {
        tab = "Beranda"
        reset("Beranda")

        val h = row()

        weight(h, txt("BookFinder", 24f, rose, true))
        add(h, bookmarkIcon { saved() }, 40, 42)
        add(body, h)

        val banner = row().apply {
            background = shape(pink, 18)
            pad(this, 16)
        }

        val t = col()

        add(t, txt("Hai, Pencinta Buku!", 16f, ink, true))
        add(t, txt("Temukan buku favoritmu di sini.", 13f), -1, -2, 5)

        weight(banner, t)
        add(banner, txt("📖", 42f), 60, 70)
        add(body, banner, -1, 100, 10, 12)

        add(
            body,
            button("⌕   Cari judul atau penulis...", false) {
                tab = "Cari"
                search()
            },
            -1,
            46,
            0,
            6
        )

        section("Rekomendasi untukmu", "Lihat Semua ›") {
            tab = "Daftar Buku"
            category = "Semua"
            listBooks()
        }

        val hs = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }

        val r = row()
        hs.addView(r)

        books.take(3).forEach { b ->

            val c = col().apply {
                setPadding(0, 0, d(8), 0)
                setOnClickListener { detail(b) }
            }

            add(c, cover(b, 100, 135), 100, 135)
            add(c, txt(b.title, 12f, ink, true), 100, 36, 4)
            add(c, txt(b.author, 10f, muted), 100, 20)
            add(c, txt("★ ${b.rating}", 11f, rose), 100, 20)

            add(r, c, 108, 215)
        }

        add(body, hs)

        section("Buku Populer", "Lihat Semua ›") {
            tab = "Daftar Buku"
            category = "Semua"
            listBooks()
        }

        books.drop(3).take(3).forEach {
            bookRow(it)
        }
    }

    private fun cover(b: Book, w: Int, h: Int): TextView =
        txt(
            b.title,
            if (w < 70) 9f else 15f,
            if (
                b.color in listOf(
                    "#E9CDA5",
                    "#D3E1CF",
                    "#C5DFE9",
                    "#D8CCAC"
                )
            ) ink else white,
            true
        ).apply {
            gravity = Gravity.CENTER
            background = shape(color(b.color), 8)
            pad(this, 5)
            maxLines = if (h < 100) 3 else 5
        }


    private fun bookRow(b: Book) {
        val r = row().apply {
            background = shape(white, 15)
            setPadding(d(9), d(9), d(9), d(9))
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener {
                detail(b)
            }
        }

        // Cover buku.
        add(r, cover(b, 54, 76), 54, 76)

        // Informasi buku.
        val info = col().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(10), 0, d(4), 0)
        }

        add(
            info,
            txt(b.title, 12f, ink, true).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            -1,
            20
        )

        add(
            info,
            txt(b.author, 11f, muted),
            -1,
            19,
            3
        )

        add(
            info,
            txt(b.year.toString(), 10f, muted),
            -1,
            16
        )

        add(
            info,
            txt("★ ${b.rating}", 11f, ink, true),
            -1,
            17
        )

        weight(r, info)

        // Tombol panah pink.
        add(r, arrowButton(), 28, 28)

        // Jarak antar kartu.
        add(body, r, -1, 96, 0, 8)
    }

    private fun chips(
        options: List<String>,
        active: String,
        action: (String) -> Unit
    ) {
        val sc = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }

        val r = row()
        sc.addView(r)

        options.forEach { s ->

            val v = button(s, s == active) {
                action(s)
            }

            r.addView(
                v,
                LinearLayout.LayoutParams(-2, d(36)).apply {
                    rightMargin = d(7)
                }
            )

            v.setPadding(d(13), 0, d(13), 0)
        }

        add(body, sc, -1, 42, 4, 8)
    }

    private fun search() {
        tab = "Cari"
        reset("Pencarian")

        // Header halaman pencarian.
        val header = row()

        add(
            header,
            txt("‹", 30f, ink).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                setOnClickListener {
                    home()
                }
            },
            36,
            44
        )

        weight(
            header,
            txt("Pencarian", 18f, ink, true).apply {
                gravity = Gravity.CENTER
            }
        )

        add(header, bookmarkIcon { saved() }, 36, 44)
        add(body, header, -1, 48, 0, 12)

        // Kotak pencarian.
        val searchRow = row()

        val searchBox = row().apply {
            background = shape(white, 28, pink)
            setPadding(d(10), 0, d(6), 0)
        }

        add(searchBox, txt("⌕", 25f, rose), 24, 40)

        val e = EditText(this).apply {
            hint = "Cari judul buku..."
            textSize = 14f
            setTextColor(ink)
            setHintTextColor(muted)
            typeface = poppinsRegular
            isSingleLine = true
            background = null
            setPadding(d(6), 0, 0, 0)
            imeOptions = 3

            // Mempertahankan kata kunci setelah halaman diperbarui.
            setText(query)
            setSelection(text.length)
        }

        weight(searchBox, e)
        weight(searchRow, searchBox)

        val go = {
            val q = e.text.toString().trim()

            if (q.isNotEmpty()) {
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(e.windowToken, 0)

                startSearch(q)
            }
        }

        val cariButton = button("Cari", true) {
            go()
        }

        searchRow.addView(
            cariButton,
            LinearLayout.LayoutParams(d(60), d(44)).apply {
                leftMargin = d(8)
            }
        )

        add(body, searchRow, -1, 48, 0, 10)

        e.setOnEditorActionListener { _, _, _ ->
            go()
            true
        }

// Menghilangkan hasil pencarian ketika kotak pencarian dikosongkan.
        e.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                if (s.isNullOrBlank() && query.isNotBlank()) {

                    // Mengosongkan kata kunci pencarian.
                    query = ""

                    // Menghapus hasil pencarian sebelumnya.
                    remote = emptyList()

                    // Menghentikan status loading.
                    isLoadingSearch = false

                    // Membatalkan respons pencarian sebelumnya.
                    requestId++

                    // Mengembalikan tampilan ke halaman pencarian awal.
                    search()
                }
            }

            override fun afterTextChanged(s: Editable?) {
            }
        })

        // Riwayat pencarian tepat di bawah kotak pencarian.
        val historyHeader = row()

        weight(
            historyHeader,
            txt("Riwayat Pencarian", 16f, ink, true)
        )

        val deleteIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_delete_history)
            setColorFilter(rose)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "Hapus Riwayat Pencarian"
            setPadding(d(6), d(6), d(6), d(6))

            setOnClickListener {
                if (history.isNotEmpty()) {
                    showClearHistoryDialog()
                }
            }
        }

        add(historyHeader, deleteIcon, 36, 36)
        add(body, historyHeader, -1, 36, 2, 4)

        // Menampilkan riwayat dalam bentuk chip seperti desain Figma.
        if (history.isEmpty()) {
            add(
                body,
                txt(
                    "Belum ada riwayat pencarian.",
                    11f,
                    muted
                ),
                -1,
                32,
                0,
                6
            )
        } else {
            val historyScroll = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
            }

            val historyRow = row()
            historyScroll.addView(historyRow)

            history.keys.toList().forEach { oldQuery ->
                val historyButton = button(
                    oldQuery,
                    false
                ) {
                    startSearch(oldQuery)
                }.apply {
                    textSize = 11f
                    setPadding(d(13), 0, d(13), 0)
                }

                historyRow.addView(
                    historyButton,
                    LinearLayout.LayoutParams(
                        -2,
                        d(36)
                    ).apply {
                        rightMargin = d(7)
                    }
                )
            }

            add(body, historyScroll, -1, 42, 0, 8)
        }

        // Hasil pencarian ditampilkan pada halaman yang sama.
        if (query.isNotBlank()) {
            section("Hasil Pencarian")

            add(
                body,
                txt(
                    "Menampilkan hasil untuk \"$query\"",
                    12f,
                    ink
                ).apply {
                    background = shape(pink, 14)
                    pad(this, 10)
                },
                -1,
                -2,
                2,
                6
            )

            chips(
                listOf("Relevan", "Terbaru", "Terlama"),
                sort
            ) {
                sort = it
                limit = 5
                search()
            }

            val local = books.filter {
                it.title.contains(query, true) ||
                        it.author.contains(query, true)
            }

            val merged = (local + remote).distinctBy {
                it.title.lowercase(Locale.ROOT)
            }

            val ordered = when (sort) {
                "Terbaru" -> merged.sortedByDescending { it.year }
                "Terlama" -> merged.sortedBy { it.year }
                else -> merged
            }

            if (isLoadingSearch && remote.isEmpty() && local.isEmpty()) {
                add(
                    body,
                    txt(
                        "Sedang mencari buku...",
                        13f,
                        muted
                    ),
                    -1,
                    50
                )
            } else if (ordered.isEmpty()) {
                add(
                    body,
                    txt(
                        "Buku tidak ditemukan. Periksa kata kunci atau koneksi internet.",
                        13f,
                        muted
                    ),
                    -1,
                    -2,
                    4,
                    8
                )
            } else {
                ordered.take(limit).forEach {
                    bookRow(it)
                }

                if (ordered.size > limit) {
                    add(
                        body,
                        button("Muat lebih banyak", false) {
                            limit += 5
                            search()
                        },
                        -1,
                        44,
                        6,
                        8
                    )
                }
            }
        }

        // Kategori.
        section("Kategori")

        val categoryRow = row()

        val categories = listOf(
            "Fiksi" to "book",
            "Romance" to "heart",
            "Sains" to "flask",
            "Self-Help" to "star"
        )

        categories.forEach { (name, icon) ->
            val item = col().apply {
                gravity = Gravity.CENTER

                setOnClickListener {
                    tab = "Daftar Buku"
                    category = name
                    listBooks()
                }
            }

            val iconBox = FrameLayout(this).apply {
                background = shape(pink, 16)

                addView(
                    categoryIcon(icon),
                    FrameLayout.LayoutParams(
                        d(30),
                        d(30),
                        Gravity.CENTER
                    )
                )
            }

            add(item, iconBox, 52, 52)

            add(
                item,
                txt(name, 11f, ink, true).apply {
                    gravity = Gravity.CENTER
                },
                -1,
                24,
                4
            )

            weight(categoryRow, item)
        }

        add(body, categoryRow, -1, 86, 0, 14)

        // Banner.
        val banner = row().apply {
            background = shape(pink, 18)
            setPadding(d(16), d(12), d(16), d(12))
            gravity = Gravity.CENTER
        }

        add(
            banner,
            txt("📖", 42f, rose).apply {
                gravity = Gravity.CENTER
            },
            70,
            65
        )

        add(
            banner,
            txt(
                "Good Books,\nGood Mood ♡",
                19f,
                ink,
                true
            ).apply {
                setPadding(d(12), 0, 0, 0)
            },
            -2,
            65
        )

        add(body, banner, -1, 108, 6, 0)
    }

    private fun startSearch(q: String) {
        query = q.trim()
        sort = "Relevan"
        limit = 5
        remote = emptyList()
        isLoadingSearch = true

        // Menghapus riwayat yang sama agar tidak ada duplikat.
        val existing = history.entries.toList()

        val normalizedQuery = query.lowercase(Locale.ROOT)

        history.clear()
        history[query] = System.currentTimeMillis()

        existing.forEach { (oldQuery, time) ->
            if (oldQuery.lowercase(Locale.ROOT) != normalizedQuery) {
                history[oldQuery] = time
            }
        }

        save()

        // Tetap berada di halaman Pencarian.
        search()

        val id = ++requestId

        Thread {
            try {
                val url = URL(
                    "https://openlibrary.org/search.json?q=" +
                            URLEncoder.encode(query, "UTF-8") +
                            "&limit=30&fields=title,author_name,first_publish_year,subject"
                )

                val conn = url.openConnection().apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                }

                val json = JSONObject(
                    conn.getInputStream()
                        .bufferedReader()
                        .use { it.readText() }
                )

                val docs = json.getJSONArray("docs")
                val found = mutableListOf<Book>()

                for (i in 0 until docs.length()) {
                    val o = docs.getJSONObject(i)
                    val title = o.optString("title")

                    if (title.isBlank()) continue

                    val author =
                        o.optJSONArray("author_name")?.optString(0)
                            ?: "Tidak diketahui"

                    found.add(
                        Book(
                            title,
                            author,
                            o.optInt("first_publish_year", 0),
                            "–",
                            "Fiksi",
                            "#455779"
                        )
                    )
                }

                runOnUiThread {
                    if (id == requestId) {
                        remote = found
                        isLoadingSearch = false

                        // Perbarui hasil di halaman Pencarian yang sama.
                        if (page == "Pencarian") {
                            search()
                        }
                    }
                }

            } catch (_: Exception) {
                runOnUiThread {
                    if (id == requestId) {
                        isLoadingSearch = false

                        if (page == "Pencarian") {
                            search()
                        }
                    }
                }
            }
        }.start()
    }

    private fun results() {
        reset("Hasil Pencarian")

        heading("Hasil Pencarian", { search() })

        add(
            body,
            txt("Menampilkan hasil untuk \"$query\"", 13f).apply {
                background = shape(pink, 14)
                pad(this, 10)
            }
        )

        chips(
            listOf("Relevan", "Terbaru", "Terlama"),
            sort
        ) {
            sort = it
            limit = 5
            results()
        }

        val local = books.filter {
            it.title.contains(query, true) ||
                    it.author.contains(query, true)
        }

        val merged = (local + remote).distinctBy {
            it.title.lowercase(Locale.ROOT)
        }

        val ordered = when (sort) {
            "Terbaru" -> merged.sortedByDescending { it.year }
            "Terlama" -> merged.sortedBy { it.year }
            else -> merged
        }

        if (ordered.isEmpty()) {
            add(
                body,
                txt(
                    "Buku tidak ditemukan. Periksa kata kunci atau koneksi internet.",
                    13f,
                    muted
                )
            )
        }

        ordered.take(limit).forEach {
            bookRow(it)
        }

        if (ordered.size > limit) {
            add(
                body,
                button("Muat lebih banyak", false) {
                    limit += 5
                    results()
                },
                -1,
                44,
                6
            )
        }
    }


    private fun listBooks() {
        tab = "Daftar Buku"
        reset("Daftar Buku")

        // Header daftar buku.
        val header = row()

        add(
            header,
            txt("‹", 30f, ink).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                setOnClickListener { search() }
            },
            36,
            44
        )

        weight(
            header,
            txt("Daftar Buku", 17f, ink, true).apply {
                gravity = Gravity.CENTER
            }
        )

        add(
            header,
            bookmarkIcon { saved() },
            36,
            44
        )

        add(body, header, -1, 48, 0, 4)

        // Kategori SAMA dengan halaman Pencarian.
        chips(
            listOf(
                "Semua",
                "Fiksi",
                "Romance",
                "Sains",
                "Self-Help"
            ),
            category
        ) {
            category = it
            listBooks()
        }

        // Menampilkan buku berdasarkan kategori terpilih.
        books.filter {
            category == "Semua" || it.genre == category
        }.forEach {
            bookRow(it)
        }
    }

    private fun detailInfoCard(
        title: String,
        value: String
    ): LinearLayout {
        return col().apply {
            background = shape(Color.WHITE, 12)
            gravity = Gravity.CENTER
            setPadding(d(5), d(9), d(5), d(9))

            add(
                this,
                txt(title, 10f, muted).apply {
                    gravity = Gravity.CENTER
                },
                -1,
                18
            )

            add(
                this,
                txt(value, 12f, ink, true).apply {
                    gravity = Gravity.CENTER
                    maxLines = 1
                },
                -1,
                22
            )
        }
    }



    private fun detailButtonIcon(
        iconColor: Int
    ): View {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val path = Path()

        return object : View(this@MainActivity) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                canvas.withScale(
                    width / 24f,
                    height / 24f,
                    0f,
                    0f
                ) {
                    path.reset()
                    path.moveTo(12f, 7f)
                    path.cubicTo(
                        9f, 4f,
                        5f, 4f,
                        2f, 6f
                    )
                    path.lineTo(2f, 20f)
                    path.cubicTo(
                        5f, 18f,
                        9f, 18f,
                        12f, 21f
                    )
                    path.cubicTo(
                        15f, 18f,
                        19f, 18f,
                        22f, 20f
                    )
                    path.lineTo(22f, 6f)
                    path.cubicTo(
                        19f, 4f,
                        15f, 4f,
                        12f, 7f
                    )
                    path.close()

                    canvas.drawPath(path, paint)

                    canvas.drawLine(
                        12f, 7f,
                        12f, 21f,
                        paint
                    )
                }
            }
        }
    }

    private fun detailActionButton(
        action: () -> Unit
    ): LinearLayout {
        val iconColor = white

        return row().apply {
            gravity = Gravity.CENTER

            background = shape(rose, 28)

            isClickable = true
            isFocusable = true

            setOnClickListener {
                action()
            }

            add(
                this,
                detailButtonIcon(
                    iconColor
                ),
                19,
                19
            )

            add(
                this,
                txt(
                    " Baca Sekarang",
                    13f,
                    iconColor,
                    true
                ).apply {
                    gravity = Gravity.CENTER
                },
                -2,
                30
            )
        }
    }

    private fun detail(b: Book) {

        if (page != "Detail" && page != "Baca") {
            detailOrigin = page
        }

        selected = b

        reset("Detail", false)

        // Header detail buku.
        val header = row().apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        add(
            header,
            txt("‹", 30f, ink).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                setOnClickListener {
                    back()
                }
            },
            36,
            44
        )

        weight(
            header,
            txt("Detail Buku", 17f, ink, true).apply {
                gravity = Gravity.CENTER
            }
        )

        add(
            header,
            bookmarkIcon {
                saved()
            },
            36,
            44
        )

        add(
            body,
            header,
            -1,
            48,
            0,
            16
        )

        // Bagian cover dan informasi utama buku.
        val bookHeader = row().apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        add(
            bookHeader,
            cover(b, 114, 165).apply {
                maxLines = 5
            },
            114,
            165
        )

        val bookInfo = col().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(13), 0, 0, 0)
        }

        add(
            bookInfo,
            txt(
                b.title,
                17f,
                ink,
                true
            ).apply {
                gravity = Gravity.CENTER_VERTICAL
                maxLines = 4
                setLineSpacing(d(2).toFloat(), 1f)
            },
            -1,
            -2
        )

        add(
            bookInfo,
            txt(
                b.author,
                13f,
                muted
            ),
            -1,
            -2,
            12
        )

        add(
            bookInfo,
            txt(
                "★ ${b.rating}",
                12f,
                rose,
                true
            ).apply {
                gravity = Gravity.CENTER
                background = shape(pink, 20)
                setPadding(d(11), d(5), d(11), d(5))
            },
            65,
            30,
            10
        )

        weight(
            bookHeader,
            bookInfo
        )

        add(
            body,
            bookHeader,
            -1,
            165,
            0,
            16
        )

        // Informasi buku: Terbit, Genre, dan Bahasa.
        val informationRow = row().apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        weight(
            informationRow,
            detailInfoCard(
                "Terbit",
                b.year.toString()
            )
        )

        add(
            informationRow,
            View(this),
            7,
            1
        )

        weight(
            informationRow,
            detailInfoCard(
                "Genre",
                b.genre
            )
        )

        add(
            informationRow,
            View(this),
            7,
            1
        )

        weight(
            informationRow,
            detailInfoCard(
                "Bahasa",
                if (b.title == "Laskar Pelangi" ||
                    b.title == "Bumi" ||
                    b.title == "Dilan 1990"
                ) {
                    "Indonesia"
                } else {
                    "Inggris"
                }
            )
        )

        add(
            body,
            informationRow,
            -1,
            60,
            0,
            20
        )

        // Bagian deskripsi buku.
        section("Deskripsi")

        add(
            body,
            txt(
                b.description.ifBlank {
                    "${b.title} adalah buku karya ${b.author}."
                },
                13f,
                ink
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                setLineSpacing(d(3).toFloat(), 1f)
            },
            -1,
            -2,
            2
        )



        // Panel tombol di bagian paling bawah layar.
        val bottomPanel = col().apply {
            background = shape(bg, 0)
            setPadding(
                d(18),
                d(8),
                d(18),
                d(18)
            )
        }

        // Tombol Simpan Buku atau Hapus dari Simpanan.
        val isSaved = favorites.contains(b.title)

        val saveButton = row().apply {
            gravity = Gravity.CENTER
            background = shape(white, 24, rose)
            setPadding(
                d(12),
                d(10),
                d(12),
                d(10)
            )

            val icon = ImageView(this@MainActivity).apply {
                setImageDrawable(bookmarkDrawable(isSaved))
                layoutParams = LinearLayout.LayoutParams(
                    d(22),
                    d(22)
                )
            }

            addView(icon)

            addView(
                txt(
                    if (isSaved) "Hapus dari Simpan Buku"
                    else "Simpan Buku",
                    14f,
                    rose,
                    true
                ).apply {
                    setPadding(d(8), 0, 0, 0)
                }
            )

            setOnClickListener {
                if (isSaved) {
                    favorites.remove(b.title)
                } else {
                    favorites.add(b.title)
                }

                save()
                detail(b)
            }
        }

        // Tombol Simpan Buku berada di atas tombol Baca Sekarang.
        add(
            bottomPanel,
            saveButton,
            -1,
            46,
            0,
            8
        )

        // Tombol Baca Sekarang berada tepat di bawah tombol Simpan Buku.
        add(
            bottomPanel,
            detailActionButton {
                readPage = 1
                reader(b)
            },
            -1,
            46
        )

        // Menempatkan kedua tombol di bagian bawah layar.
        root.addView(
            bottomPanel,
            LinearLayout.LayoutParams(
                -1,
                -2
            )
        )
    }

    private fun reader(b: Book) {
        reset("Baca", false)
        root.removeAllViews()

        val readerLayout = col().apply {
            setBackgroundColor(bg)
            setPadding(d(16), d(8), d(16), d(12))
        }

        root.addView(
            readerLayout,
            LinearLayout.LayoutParams(-1, -1)
        )

        val header = row().apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val closeButton = txt("×", 28f, ink).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            contentDescription = "Kembali ke detail buku"

            setOnClickListener {
                detail(b)
            }
        }

        add(header, closeButton, 40, 48)

        val bookInfo = col().apply {
            gravity = Gravity.CENTER
        }

        add(
            bookInfo,
            txt(b.title, 13f, ink, true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
            }
        )

        add(
            bookInfo,
            txt(b.author, 11f, muted).apply {
                gravity = Gravity.CENTER
            },
            -1,
            -2,
            2
        )

        weight(header, bookInfo)
        add(header, View(this), 40, 48)
        add(readerLayout, header, -1, 52, 0, 8)

        val panel = col().apply {
            background = shape(Color.WHITE, 18, color("#E9B7CA"))
            setPadding(d(16), d(20), d(16), d(16))
        }

        readerLayout.addView(
            panel,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        add(
            panel,
            txt("CHAPTER $readPage", 13f, rose, true).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
            },
            -1,
            22
        )

        val lineContainer = row().apply {
            gravity = Gravity.CENTER
        }

        val line = View(this).apply {
            background = shape(rose, 10)
        }

        add(lineContainer, line, 34, 3)
        add(panel, lineContainer, -1, 8, 2, 12)

        val readingText = when (readPage) {
            1 -> b.description.ifBlank {
                "${b.title}\n\nKarya ${b.author}."
            }

            else -> {
                "Pratinjau selesai. Baca buku lengkap melalui layanan perpustakaan yang menyediakan judul ini."
            }
        }

        val readingScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }

        val readingContent = txt(readingText, fontSize, ink).apply {
            gravity = Gravity.TOP or Gravity.START
            setLineSpacing(d(5).toFloat(), 1f)
            includeFontPadding = false
            setPadding(d(2), d(12), d(2), d(12))
        }

        readingScroll.addView(
            readingContent,
            FrameLayout.LayoutParams(-1, -2)
        )

        panel.addView(
            readingScroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        add(
            panel,
            txt("Halaman $readPage", 11f, muted).apply {
                gravity = Gravity.CENTER
            },
            -1,
            24,
            8
        )

        val navigationRow = row().apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val previousButton = button("‹ Sebelum", false) {
            if (readPage > 1) {
                readPage--
                reader(b)
            }
        }.apply {
            textSize = 12f

            if (readPage == 1) {
                alpha = 0.65f
                isEnabled = false
            }
        }

        add(navigationRow, previousButton, 96, 44)

        val fontControls = row().apply {
            gravity = Gravity.CENTER
        }

        val decreaseFont = txt("A−", 14f, ink, true).apply {
            gravity = Gravity.CENTER
            contentDescription = "Perkecil tulisan"

            setOnClickListener {
                if (fontSize > 12f) {
                    fontSize -= 2f
                    reader(b)
                }
            }
        }

        val separator = txt("/", 13f, ink, true).apply {
            gravity = Gravity.CENTER
        }

        val increaseFont = txt("A+", 14f, ink, true).apply {
            gravity = Gravity.CENTER
            contentDescription = "Perbesar tulisan"

            setOnClickListener {
                if (fontSize < 28f) {
                    fontSize += 2f
                    reader(b)
                }
            }
        }

        add(fontControls, decreaseFont, 28, 44)
        add(fontControls, separator, 12, 44)
        add(fontControls, increaseFont, 28, 44)

        weight(navigationRow, fontControls)

        val nextButton = button("Lanjut ›", true) {
            if (readPage < 2) {
                readPage++
                reader(b)
            }
        }.apply {
            textSize = 12f

            if (readPage >= 2) {
                alpha = 0.65f
                isEnabled = false
            }
        }

        add(navigationRow, nextButton, 90, 44)
        add(readerLayout, navigationRow, -1, 48, 12)
    }


    private fun more() {
        tab = "Lainnya"
        reset("Lainnya")

        val header = row()

        add(
            header,
            txt("‹", 30f, ink).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                setOnClickListener {
                    home()
                }
            },
            36,
            44
        )

        weight(
            header,
            txt("Lainnya", 17f, ink, true).apply {
                gravity = Gravity.CENTER
            }
        )

        add(body, header, -1, 48, 0, 4)

        val menus = listOf(
            "Buku Tersimpan" to "bookmark",
            "Riwayat Pencarian" to "search",
            "Tentang Aplikasi" to "book"
        )

        menus.forEach { (s, icon) ->
            val item = row().apply {
                background = shape(white, 16)
                setPadding(d(14), d(10), d(14), d(10))

                setOnClickListener {
                    when (icon) {
                        "bookmark" -> saved()
                        "search" -> historyPage()
                        "book" -> about()
                    }
                }
            }

            // Ikon tanpa kotak background.
            val iconView = FrameLayout(this).apply {
                addView(
                    categoryIcon(icon),
                    FrameLayout.LayoutParams(
                        d(24),
                        d(24),
                        Gravity.CENTER
                    )
                )
            }

            add(item, iconView, 30, 36)

            weight(
                item,
                txt(s, 14f, ink, true).apply {
                    setPadding(d(12), 0, 0, 0)
                }
            )

            add(
                item,
                txt("›", 24f, ink).apply {
                    gravity = Gravity.CENTER
                },
                24,
                36
            )

            add(body, item, -1, 64, 5, 5)
        }
    }


    private fun saved() {
        tab = "Lainnya"
        reset("Tersimpan")

        // Header halaman.
        heading("Tersimpan", { more() })

        // Mengambil seluruh buku yang sudah disimpan.
        val all = (books + remote)
            .distinctBy { it.title }
            .filter { it.title in favorites }

        // Jumlah buku favorit.
        add(
            body,
            txt(
                "${all.size} buku favoritmu",
                12f,
                muted
            ),
            -1,
            24,
            0,
            4
        )

        // Tampilan ketika belum ada buku tersimpan.
        if (all.isEmpty()) {
            val empty = col().apply {
                gravity = Gravity.CENTER
                setPadding(d(12), d(30), d(12), d(12))
            }

            add(
                empty,
                txt("♡", 48f, rose).apply {
                    gravity = Gravity.CENTER
                },
                -1,
                65
            )

            add(
                empty,
                txt(
                    "Belum Ada Buku Tersimpan",
                    15f,
                    ink,
                    true
                ).apply {
                    gravity = Gravity.CENTER
                },
                -1,
                30,
                8
            )

            add(
                empty,
                txt(
                    "Buku yang kamu simpan sebagai favorit akan muncul di sini.",
                    12f,
                    muted
                ).apply {
                    gravity = Gravity.CENTER
                },
                -1,
                -2,
                4
            )

            add(
                body,
                empty,
                -1,
                -2,
                12
            )

            return
        }

        // Grid buku dengan dua kolom.
        all.chunked(2).forEach { pair ->

            val gridRow = row().apply {
                gravity = Gravity.TOP
            }

            pair.forEach { book ->

                val item = col().apply {
                    setPadding(
                        d(3),
                        d(6),
                        d(3),
                        d(5)
                    )

                    gravity = Gravity.TOP

                    setOnClickListener {
                        detail(book)
                    }
                }

                // Cover buku berukuran besar.
                add(
                    item,
                    cover(book, 130, 184).apply {
                        gravity = Gravity.CENTER
                        maxLines = 4
                        setPadding(
                            d(8),
                            d(8),
                            d(8),
                            d(8)
                        )
                    },
                    -1,
                    184
                )

                // Judul buku.
                add(
                    item,
                    txt(
                        book.title,
                        11f,
                        ink,
                        true
                    ).apply {
                        maxLines = 2
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        gravity = Gravity.CENTER_VERTICAL
                    },
                    -1,
                    -2,
                    5
                )

                // Nama penulis.
                add(
                    item,
                    txt(
                        book.author,
                        10f,
                        muted
                    ).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    },
                    -1,
                    20,
                    2
                )

                // Setiap buku menggunakan setengah lebar layar.
                weight(gridRow, item)
            }

            // Menjaga ukuran kolom tetap seimbang
            // apabila jumlah buku ganjil.
            if (pair.size == 1) {
                weight(gridRow, View(this))
            }

            add(
                body,
                gridRow,
                -1,
                -2,
                0,
                4
            )
        }
    }


    private fun showClearHistoryDialog() {
        val dialog = android.app.Dialog(this)

        val panel = col().apply {
            background = shape(bg, 20)
            setPadding(d(20), d(18), d(20), d(16))
        }

        add(
            panel,
            txt(
                "Hapus Riwayat",
                18f,
                ink,
                true
            ),
            -1,
            30
        )

        add(
            panel,
            txt(
                "Apakah kamu yakin ingin menghapus semua riwayat pencarian?",
                13f,
                ink
            ).apply {
                gravity = Gravity.TOP
                setLineSpacing(d(3).toFloat(), 1f)
            },
            -1,
            -2,
            8,
            18
        )

        val buttonRow = row().apply {
            gravity = Gravity.END
        }

        val cancelButton = button(
            "Batal",
            false
        ) {
            dialog.dismiss()
        }.apply {
            textSize = 12f
            background = shape(bg, 22)
            setPadding(d(16), 0, d(16), 0)
        }

        val deleteButton = button(
            "Hapus",
            true
        ) {
            history.clear()
            save()
            dialog.dismiss()

            if (page == "Riwayat") {
                historyPage()
            } else {
                search()
            }
        }.apply {
            textSize = 12f
            setPadding(d(18), 0, d(18), 0)
        }

        add(buttonRow, cancelButton, -2, 40, 0, 0)
        add(buttonRow, deleteButton, -2, 40, 0, 0)

        add(panel, buttonRow, -1, 42)

        dialog.setContentView(panel)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)

        dialog.window?.apply {
            setBackgroundDrawableResource(
                android.R.color.transparent
            )

            setDimAmount(0.55f)

            setLayout(
                (resources.displayMetrics.widthPixels * 0.86f).toInt(),
                -2
            )
        }

        dialog.show()

        dialog.window?.apply {
            setBackgroundDrawableResource(
                android.R.color.transparent
            )

            setLayout(
                (resources.displayMetrics.widthPixels * 0.86f).toInt(),
                -2
            )
        }
    }

    private fun historyPage() {
        reset("Riwayat")
        heading("Riwayat Pencarian", { more() })

        section("${history.size} pencarian", "Hapus semua") {
            if (history.isNotEmpty()) {
                showClearHistoryDialog()
            }
        }

        history.toList().forEach { (q, t) ->

            val r = row().apply {
                background = shape(white, 14)
                pad(this, 10)
            }

            val c = col().apply {
                setOnClickListener {
                    startSearch(q)
                }
            }

            add(c, txt("◷  $q", 14f, ink, true))

            add(
                c,
                txt(
                    SimpleDateFormat(
                        "dd MMM, HH.mm",
                        Locale.getDefault()
                    ).format(Date(t)),
                    11f,
                    muted
                )
            )

            weight(r, c)

            add(
                r,
                txt("×", 24f, muted).apply {
                    gravity = Gravity.CENTER
                    includeFontPadding = false

                    setOnClickListener {
                        history.remove(q)
                        save()
                        historyPage()
                    }
                },
                32,
                40
            )

            add(body, r, -1, -2, 0, 8)
        }
    }



    private fun about() {
        reset("Tentang")

        // Header
        heading("Tentang Aplikasi", { more() })

        // Logo buku dan kaca pembesar

        val logo = object : View(this) {

            private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Path dibuat sekali, tidak berulang saat onDraw()
            private val leftPage = Path().apply {
                moveTo(18f, 17f)
                cubicTo(30f, 11f, 40f, 15f, 49f, 23f)
                lineTo(49f, 61f)
                cubicTo(39f, 53f, 29f, 51f, 18f, 57f)
                close()
            }

            private val rightPage = Path().apply {
                moveTo(51f, 23f)
                cubicTo(62f, 13f, 75f, 12f, 83f, 18f)
                lineTo(83f, 57f)
                cubicTo(72f, 51f, 61f, 53f, 51f, 61f)
                close()
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                // Menggunakan withScale
                canvas.withScale(
                    width / 100f,
                    height / 90f
                ) {

                    paint.color = rose
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 3f
                    paint.strokeCap = Paint.Cap.ROUND
                    paint.strokeJoin = Paint.Join.ROUND

                    // Halaman kiri
                    drawPath(leftPage, paint)

                    // Halaman kanan
                    drawPath(rightPage, paint)

                    // Garis tengah buku
                    drawLine(50f, 23f, 50f, 62f, paint)

                    // Garis halaman kiri
                    paint.strokeWidth = 1.8f
                    drawLine(25f, 29f, 39f, 29f, paint)
                    drawLine(25f, 38f, 39f, 38f, paint)

                    // Kaca pembesar
                    paint.strokeWidth = 3f
                    drawCircle(69f, 40f, 12f, paint)
                    drawLine(78f, 49f, 88f, 59f, paint)
                }
            }
        }


        val density = resources.displayMetrics.density

        val logoContainer = FrameLayout(this).apply {
            addView(
                logo,
                FrameLayout.LayoutParams(
                    (100 * density).toInt(),
                    (90 * density).toInt(),
                    Gravity.CENTER
                )
            )
        }

        add(
            body,
            logoContainer,
            -1,
            90,
            12
        )

        // Nama aplikasi
        add(
            body,
            txt("BookFinder", 23f, rose, true).apply {
                gravity = Gravity.CENTER
            },
            -1, -2, 2
        )

        // Versi aplikasi
        add(
            body,
            txt("Versi 1.0.0", 10f, muted).apply {
                gravity = Gravity.CENTER
            },
            -1, -2, 2
        )

        // Deskripsi aplikasi
        add(
            body,
            txt(
                "“BookFinder membantu kamu mencari buku,\n" +
                        "melihat detailnya, dan menyimpan buku favorit.”",
                12f,
                ink,
                true
            ).apply {
                gravity = Gravity.CENTER
                background = shape(white, 16)
                pad(this, 16)
            },
            -1, -2, 14, 4
        )

        // Fitur
        section("Fitur")

        val featureCard = txt(
            "•  Cari buku berdasarkan judul atau penulis\n" +
                    "•  Jelajahi daftar buku per kategori\n" +
                    "•  Lihat detail buku\n" +
                    "•  Simpan buku favorit",
            12f,
            ink
        ).apply {
            background = shape(white, 14)
            pad(this, 14)
        }

        add(body, featureCard, -1, -2, 4, 4)

        // Sumber Data
        section("Sumber Data")

        val sourceCard = col().apply {
            background = shape(pink, 14)
            pad(this, 12)

            addView(
                txt("Open Library API", 12f, ink, true)
            )

            addView(
                txt("openlibrary.org", 10f, muted)
            )
        }

        add(body, sourceCard, -1, -2, 4, 4)

        // Tim Pengembang
        section("Tim Pengembang")

        val teamCard = col().apply {
            background = shape(white, 14)
            pad(this, 12)
        }

        val members = listOf(
            "Riza" to "UI/UX dan Home",
            "Risya" to "API dan Search",
            "Jihan" to "Detail Buku",
        )

        members.forEachIndexed { index, member ->

            val memberRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val name = txt(member.first, 11f, ink, true).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    -2,
                    1f
                )
            }

            val role = txt(member.second, 10f, muted).apply {
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    -2,
                    2f
                )
            }

            memberRow.addView(name)
            memberRow.addView(role)

            teamCard.addView(memberRow)

            // Jarak antar anggota tim
            if (index != members.lastIndex) {
                teamCard.addView(
                    View(this),
                    LinearLayout.LayoutParams(
                        -1,
                        10
                    )
                )
            }
        }

        add(body, teamCard, -1, -2, 4, 8)

        // Footer
        add(
            body,
            txt("Good Books, Good Mood ♡", 10f, muted).apply {
                gravity = Gravity.CENTER
            },
            -1, -2, 12, 16
        )
    }

    private fun back() {
        when (page) {

            "Detail" -> when (detailOrigin) {
                "Pencarian" -> search()
                "Hasil Pencarian" -> results()
                "Daftar Buku" -> listBooks()
                "Tersimpan" -> saved()
                else -> home()
            }

            "Baca" -> selected?.let {
                detail(it)
            } ?: home()

            "Hasil Pencarian" -> search()

            "Daftar Buku" -> search()

            "Lainnya" -> home()

            "Tersimpan", "Riwayat", "Tentang" -> more()

            "splash" -> finish()

            else -> home()
        }
    }
}
