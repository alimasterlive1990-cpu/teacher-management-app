package com.teacher.management

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.Calendar
import java.util.Locale
import java.util.zip.ZipInputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

class MainActivity : Activity() {

    private lateinit var db: SchoolDatabase
    private lateinit var root: LinearLayout

    private var activeYear = "1405-1406"
    private var userRole = ""
    private var userName = ""

    private val navy = Color.rgb(13, 35, 67)
    private val blue = Color.rgb(27, 91, 157)
    private val pale = Color.rgb(242, 246, 252)
    private val white = Color.WHITE

    private val requestCsv = 501

    private val monthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر",
        "مرداد", "شهریور", "مهر", "آبان",
        "آذر", "دی", "بهمن", "اسفند"
    )

    private val tileColors = intArrayOf(
        Color.rgb(25,112,166),
        Color.rgb(0,137,123),
        Color.rgb(116,83,166),
        Color.rgb(218,128,42),
        Color.rgb(43,133,91),
        Color.rgb(190,75,91)
    )

    private var buttonIndex = 0

    private val prefs by lazy {
        getSharedPreferences("teacher", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = SchoolDatabase(this)
        db.correctLegacyYear()

        db.addYear("1405-1406")

        val saved = prefs.getString("active_year", null)

        activeYear = if (
            saved.isNullOrBlank() || saved == "1406-1405"
        ) {
            "1405-1406"
        } else {
            saved
        }

        prefs.edit().putString("active_year", activeYear).apply()

        if (prefs.getString("school_name", "").isNullOrBlank()) {
            schoolSetupPage()
        } else {
            loginPage()
        }
    }

    private fun shape(color: Int, radius: Int = 18): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }
    }

    private fun gradient(
        a: Int,
        b: Int,
        radius: Int = 20
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(a, b)
        ).apply {
            cornerRadius = radius.toFloat()
        }
    }

    private fun params(
        w: Int = -1,
        h: Int = -2,
        top: Int = 6,
        bottom: Int = 6
    ) = LinearLayout.LayoutParams(w, h).apply {
        setMargins(0, top, 0, bottom)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun setup(title: String) {
        buttonIndex = 0

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(pale)
        }

        val scroll = ScrollView(this)

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 24)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(14, 15, 14, 15)
            background = gradient(navy, blue, 18)
        }

        val backIcon = TextView(this).apply {
            text = "◆"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 0, 8, 0)
        }

        val heading = TextView(this).apply {
            text = title
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_RTL
        }

        top.addView(backIcon, LinearLayout.LayoutParams(32, -2))
        top.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))

        body.addView(top, params())

        scroll.addView(body)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(root)
        root.tag = body
    }

    private fun content(): LinearLayout {
        return root.tag as LinearLayout
    }

    private fun addText(
        text: String,
        size: Float = 16f,
        color: Int = Color.DKGRAY,
        bold: Boolean = false,
        center: Boolean = false
    ) {
        content().addView(
            TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(color)
                gravity = if (center) Gravity.CENTER else Gravity.RIGHT
                textDirection = View.TEXT_DIRECTION_RTL
                if (bold) typeface = Typeface.DEFAULT_BOLD
                setPadding(9, 8, 9, 8)
            },
            params()
        )
    }

    private fun addButton(text: String, action: () -> Unit) {
        val color = tileColors[buttonIndex++ % tileColors.size]

        val b = Button(this).apply {
            this.text = text
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            isAllCaps = false
            gravity = Gravity.CENTER
            minHeight = 56
            setPadding(12, 10, 12, 10)
            background = gradient(color, darken(color), 17)
            setOnClickListener { action() }
        }

        content().addView(b, params())
    }

    private fun darken(c: Int): Int {
        return Color.rgb(
            (Color.red(c) * 0.72).toInt(),
            (Color.green(c) * 0.72).toInt(),
            (Color.blue(c) * 0.72).toInt()
        )
    }

    private fun addPanel(
        title: String,
        subtitle: String,
        color: Int
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(15, 13, 15, 13)
            background = gradient(color, darken(color), 18)
        }

        box.addView(
            TextView(this).apply {
                text = title
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(white)
                gravity = Gravity.RIGHT
            }
        )

        box.addView(
            TextView(this).apply {
                text = subtitle
                textSize = 13f
                setTextColor(white)
                gravity = Gravity.RIGHT
                setPadding(0, 5, 0, 0)
            }
        )

        content().addView(box, params())
    }

    private fun field(
        hint: String,
        value: String = ""
    ): EditText {
        val e = EditText(this).apply {
            this.hint = hint
            setText(value)
            textSize = 16f
            setSingleLine(true)
            setTextColor(Color.BLACK)
            textDirection = View.TEXT_DIRECTION_RTL
            setPadding(12, 8, 12, 8)
            background = shape(white, 12)
        }

        content().addView(e, params())
        return e
    }

    private fun passwordField(hint: String): EditText {
        val e = EditText(this).apply {
            this.hint = hint
            textSize = 16f
            setSingleLine(true)
            setTextColor(Color.BLACK)
            inputType = 129
            setPadding(12, 8, 12, 8)
            background = shape(white, 12)
        }

        content().addView(e, params())
        return e
    }

    private fun dateField(
        hint: String,
        initial: String = ""
    ): EditText {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val e = EditText(this).apply {
            this.hint = hint
            setText(initial)
            textSize = 15f
            setSingleLine(true)
            textDirection = View.TEXT_DIRECTION_LTR
            setTextColor(Color.BLACK)
            background = shape(white, 12)
            setPadding(10, 8, 10, 8)
        }

        val b = Button(this).apply {
            text = "تقویم"
            isAllCaps = false
            setTextColor(white)
            background = shape(blue, 12)
            setOnClickListener {
                showJalaliCalendar(e)
            }
        }

        row.addView(e, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(b, LinearLayout.LayoutParams(-2, -2))

        content().addView(row, params())

        return e
    }

    private fun back(action: () -> Unit = { showDashboard() }) {
        addButton("بازگشت به صفحه اصلی") {
            action()
        }
    }

    private fun toast(s: String) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    }

    // ---------------- راه‌اندازی مدرسه ----------------

    private fun schoolSetupPage() {
        setup("راه‌اندازی اولیه مدرسه")

        addPanel(
            "به سامانه مدیریت مدرسه خوش آمدید",
            "اطلاعات مدرسه و رمز مدیر را ثبت کنید",
            blue
        )

        val schoolName = field("نام کامل مدرسه")

        val schoolType = Spinner(this)
        schoolType.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            arrayOf("دبستان", "دبیرستان", "هنرستان")
        )
        content().addView(schoolType, params())

        val gender = Spinner(this)
        gender.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            arrayOf("پسرانه", "دخترانه")
        )
        content().addView(gender, params())

        val pin = passwordField("رمز ورود مدیر")
        val pinAgain = passwordField("تکرار رمز مدیر")

        addButton("ثبت اطلاعات و راه‌اندازی مدرسه") {
            val name = schoolName.text.toString().trim()
            val p1 = pin.text.toString()
            val p2 = pinAgain.text.toString()

            if (name.isBlank()) {
                toast("نام مدرسه را وارد کنید")
                return@addButton
            }

            if (p1.length < 4) {
                toast("رمز مدیر باید حداقل ۴ رقم یا نویسه باشد")
                return@addButton
            }

            if (p1 != p2) {
                toast("رمزهای واردشده یکسان نیستند")
                return@addButton
            }

            prefs.edit()
                .putString("school_name", name)
                .putString("school_type", schoolType.selectedItem.toString())
                .putString("school_gender", gender.selectedItem.toString())
                .putString("admin_pin", p1)
                .putString("active_year", activeYear)
                .apply()

            toast("مدرسه با موفقیت راه‌اندازی شد")
            loginPage()
        }
    }

    // ---------------- ورود کاربران ----------------

    private fun loginPage() {
        setup("ورود به سامانه")

        addPanel(
            prefs.getString("school_name", "مدرسه") ?: "مدرسه",
            "لطفاً کد ورود خود را وارد کنید",
            blue
        )

        val code = passwordField("رمز مدیر یا کد اختصاصی معلم")

        addButton("ورود به سامانه") {
            val entered = code.text.toString().trim()

            if (entered.isBlank()) {
                toast("کد ورود را وارد کنید")
                return@addButton
            }

            val adminPin = prefs.getString("admin_pin", "") ?: ""

            if (entered == adminPin && adminPin.isNotBlank()) {
                userRole = "admin"
                userName = "مدیر مدرسه"
                showDashboard()
                return@addButton
            }

            val teacher = db.getTeacherByCode(entered)

            if (teacher != null) {
                userRole = "teacher"
                userName = teacher.first

                prefs.edit()
                    .putString("session_teacher", teacher.first)
                    .apply()

                showDashboard()
            } else {
                toast("کد ورود اشتباه است یا حساب غیرفعال شده است")
            }
        }

        addText(
            "ورود مدیر با رمز مدیر و ورود معلمان با کد اختصاصی انجام می‌شود.",
            13f,
            Color.DKGRAY
        )
    }

    private fun logout() {
        userRole = ""
        userName = ""
        prefs.edit().remove("session_teacher").apply()
        loginPage()
    }

    private fun exitApp() {
        AlertDialog.Builder(this)
            .setTitle("خروج از برنامه")
            .setMessage("آیا می‌خواهید از برنامه خارج شوید؟")
            .setPositiveButton("بله") { _, _ ->
                finish()
            }
            .setNegativeButton("خیر", null)
            .show()
    }

    // ---------------- صفحه اصلی ----------------

    private fun showDashboard() {
        setup("سامانه هوشمند مدارس")

        val body = content()

        val schoolName = prefs.getString("school_name", "مدرسه") ?: "مدرسه"
        val schoolType = prefs.getString("school_type", "") ?: ""
        val schoolGender = prefs.getString("school_gender", "") ?: ""

        val hero = FrameLayout(this).apply {
            background = gradient(navy, blue, 22)
        }

        val imageId = resources.getIdentifier(
            "school_photo",
            "drawable",
            packageName
        )

        if (imageId != 0) {
            hero.addView(
                ImageView(this).apply {
                    setImageResource(imageId)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    alpha = 0.88f
                },
                FrameLayout.LayoutParams(-1, 245)
            )
        } else {
            hero.addView(
                TextView(this).apply {
                    text = "یاد و خاطره دانش‌آموزان شهید میناب"
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setTextColor(white)
                },
                FrameLayout.LayoutParams(-1, 245)
            )
        }

        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            setPadding(12, 12, 12, 14)
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(
                    0xE6001835.toInt(),
                    0x00183050
                )
            )
        }

        overlay.addView(
            TextView(this).apply {
                text = "به یاد و افتخار دانش‌آموزان شهید میناب"
                textSize = 19f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(white)
            }
        )

        overlay.addView(
            TextView(this).apply {
                text = "مدرسه شجره طیبه میناب"
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(white)
            }
        )

        hero.addView(
            overlay,
            FrameLayout.LayoutParams(-1, -1)
        )

        body.addView(hero, params(-1, 245, 0, 10))

        val official = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 10, 10, 10)
            background = shape(white, 16)
        }

        official.addView(
            IranFlagView(this),
            LinearLayout.LayoutParams(78, 48)
        )

        official.addView(
            TextView(this).apply {
                text = "وزارت آموزش و پرورش\nاداره کل آموزش و پرورش استان بوشهر\nاداره آموزش و پرورش شهرستان گناوه"
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(navy)
                gravity = Gravity.CENTER
                textDirection = View.TEXT_DIRECTION_RTL
            },
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        body.addView(official, params())

        addText("سامانه هوشمند مدیریت مدارس", 23f, navy, true, true)
        addText(schoolName, 19f, blue, true, true)
        addText(
            "$schoolType - $schoolGender",
            14f,
            Color.DKGRAY,
            false,
            true
        )

        addText(
            "کاربر واردشده: $userName",
            15f,
            navy,
            true,
            true
        )

        val year = TextView(this).apply {
            text = "سال تحصیلی فعال\n$activeYear"
            textDirection = View.TEXT_DIRECTION_LTR
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(14, 16, 14, 16)
            background = gradient(
                Color.rgb(15, 92, 157),
                navy,
                20
            )
        }

        body.addView(year, params(-1, -2, 12, 12))

        addText("داشبورد آموزشی", 20f, navy, true, true)

        addPanel(
            "مدیریت و سازماندهی مدرسه",
            "ابزارهای اصلی اداره کلاس و مدرسه",
            Color.rgb(35, 91, 145)
        )

        addButton("📘 مدیریت سال تحصیلی") {
            yearPage()
        }

        if (userRole == "admin") {
            addButton("👨‍🏫 مدیریت معلمان و کد ورود") {
                teacherPage()
            }
        }

        addButton("🏫 کلاس‌ها و دانش‌آموزان") {
            studentPage()
        }

        addButton("📥 ورود گروهی دانش‌آموزان از فایل اکسل") {
            importPage()
        }

        addButton("🟢 حضور و غیاب روزانه") {
            attendancePage()
        }

        addButton("📋 سوابق حضور و غیاب") {
            attendanceHistoryPage()
        }

        addButton("📝 دفتر نمرات و ارزشیابی") {
            gradePage()
        }

        addButton("⭐ فعالیت‌های کلاسی") {
            activityPage()
        }

        addButton("📡 ارسال اطلاعات به مدیریت") {
            sendPage()
        }

        addButton("🔒 خروج از حساب کاربری") {
            logout()
        }

        addButton("⏻ خروج از برنامه") {
            exitApp()
        }

        val footer = TextView(this).apply {
            text = "مجری طرح: هنرستان آیت‌الله طالقانی شهرستان گناوه\nطراح و توسعه‌دهنده: مهندس علی پورمحمد"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(12, 18, 12, 18)
            background = gradient(navy, blue, 18)
        }

        body.addView(footer, params(-1, -2, 16, 8))

        val memorialImageId = resources.getIdentifier(
            "memorial_students",
            "drawable",
            packageName
        )

        if (memorialImageId != 0) {
            val memorialCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(8, 8, 8, 10)
                background = shape(white, 18)
            }

            memorialCard.addView(
                ImageView(this).apply {
                    setImageResource(memorialImageId)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    adjustViewBounds = false
                },
                LinearLayout.LayoutParams(-1, dp(145))
            )

            memorialCard.addView(
                TextView(this).apply {
                    text = "به یاد فرشتگان میناب\nدانش‌آموزان شهید مدرسه شجره طیبه\nکودکانی که رؤیاهایشان در کلاس درس شکوفه می‌داد؛ رفتند، اما لبخندها و آرزوهای پاکشان برای همیشه در قلب ایران زنده خواهد ماند.\nیادشان گرامی و راهشان جاودان"
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setTextColor(white)
                    setPadding(12, 12, 12, 12)
                    background = gradient(navy, blue, 14)
                },
                params(-1, -2, 6, 0)
            )

            body.addView(memorialCard, params(-1, -2, 10, 4))
        }
    }

    // ---------------- مدیریت سال تحصیلی ----------------

    private fun yearPage() {
        setup("مدیریت سال تحصیلی")

        addPanel("سال تحصیلی فعال", activeYear, blue)

        val years = db.getYears()

        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            years
        )

        content().addView(sp, params())

        addButton("فعال‌کردن سال انتخاب‌شده") {
            if (sp.selectedItem != null) {
                activeYear = sp.selectedItem.toString()

                prefs.edit()
                    .putString("active_year", activeYear)
                    .apply()

                showDashboard()
            }
        }

        addText("ایجاد سال تحصیلی جدید", 18f, navy, true)

        val start = field("سال شروع، مثال 1405")
        val end = field("سال پایان، مثال 1406")

        addButton("ایجاد و فعال‌سازی سال جدید") {
            val a = start.text.toString().trim().toIntOrNull()
            val b = end.text.toString().trim().toIntOrNull()

            if (a == null || b == null || b != a + 1) {
                toast("سال را به ترتیب وارد کنید؛ مانند 1405 و 1406")
            } else {
                activeYear = "$a-$b"
                db.addYear(activeYear)

                prefs.edit()
                    .putString("active_year", activeYear)
                    .apply()

                toast("سال تحصیلی ایجاد و فعال شد")
                showDashboard()
            }
        }

        back()
    }

    // ---------------- مدیریت معلمان ----------------

    private fun teacherPage() {
        if (userRole != "admin") {
            toast("فقط مدیر مدرسه به این بخش دسترسی دارد")
            showDashboard()
            return
        }

        setup("مدیریت معلمان")

        addPanel(
            "ساخت حساب اختصاصی معلم",
            "برای هر معلم یک کد ورود جداگانه تعریف کنید",
            blue
        )

        val name = field("نام و نام خانوادگی معلم")
        val subject = field("نام درس یا رشته")
        val code = field("کد ورود اختصاصی معلم")

        addButton("ثبت حساب معلم") {
            val n = name.text.toString().trim()
            val s = subject.text.toString().trim()
            val c = code.text.toString().trim()

            if (n.isBlank() || c.isBlank()) {
                toast("نام معلم و کد ورود را وارد کنید")
                return@addButton
            }

            if (c.length < 4) {
                toast("کد ورود باید حداقل ۴ نویسه باشد")
                return@addButton
            }

            if (db.addTeacher(n, s, c)) {
                toast("حساب معلم ساخته شد")
                name.text.clear()
                subject.text.clear()
                code.text.clear()
            } else {
                toast("این کد قبلاً استفاده شده است")
            }
        }

        addButton("مشاهده فهرست معلمان") {
            setup("فهرست معلمان")

            val teachers = db.getTeachers()

            if (teachers.isEmpty()) {
                addText("هنوز معلمی ثبت نشده است")
            } else {
                teachers.forEach { teacher ->
                    addPanel(
                        teacher.first,
                        "درس: ${teacher.second}\nکد ورود: ${teacher.third}",
                        blue
                    )

                    addButton("غیرفعال‌کردن حساب ${teacher.first}") {
                        db.disableTeacher(teacher.third)
                        toast("حساب معلم غیرفعال شد")
                        teacherPage()
                    }
                }
            }

            back { teacherPage() }
        }

        back()
    }

    // ---------------- دانش‌آموزان ----------------

    private fun studentPage() {
        setup("کلاس‌ها و دانش‌آموزان")

        addPanel("سال تحصیلی", activeYear, blue)

        val cls = field("نام کلاس")
        val name = field("نام و نام خانوادگی دانش‌آموز")
        val code = field("کد دانش‌آموزی")

        addButton("ثبت دانش‌آموز") {
            if (name.text.isBlank() || cls.text.isBlank()) {
                toast("نام دانش‌آموز و کلاس را وارد کنید")
            } else if (
                db.addStudent(
                    name.text.toString().trim(),
                    code.text.toString().trim(),
                    cls.text.toString().trim(),
                    activeYear
                )
            ) {
                toast("دانش‌آموز ثبت شد")
                name.text.clear()
                code.text.clear()
            } else {
                toast("این کد دانش‌آموزی تکراری است")
            }
        }

        addButton("مشاهده فهرست دانش‌آموزان") {
            setup("فهرست دانش‌آموزان")

            val list = db.getStudents(activeYear)

            if (list.isEmpty()) {
                addText("دانش‌آموزی ثبت نشده است")
            } else {
                list.forEach {
                    addPanel(it, "سال تحصیلی $activeYear", blue)
                }
            }

            back { studentPage() }
        }

        back()
    }

    // ---------------- ورود اکسل ----------------

    private fun importPage() {
        setup("ورود گروهی دانش‌آموزان از اکسل")

        addPanel(
            "قالب فایل اکسل",
            "فایل اصلی Excel با پسوند XLSX را انتخاب کنید.",
            blue
        )

        addText(
            "ترتیب سه ستون: نام و نام خانوادگی | کد دانش‌آموزی | نام کلاس"
        )

        addText(
            "اطلاعات در سال تحصیلی $activeYear ثبت می‌شوند.",
            14f,
            navy
        )

        addButton("انتخاب فایل اکسل XLSX") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            }

            startActivityForResult(i, requestCsv)
        }

        back()
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == requestCsv && resultCode == RESULT_OK) {
            data?.data?.let {
                importXlsx(it)
            }
        }
    }

    private fun importXlsx(uri: Uri) {
        try {
            val zip = ZipInputStream(
                contentResolver.openInputStream(uri)
                    ?: throw Exception("فایل باز نشد")
            )

            var sharedXml = ""
            var sheetXml = ""

            zip.use { z ->
                while (true) {
                    val entry = z.nextEntry ?: break

                    if (
                        entry.name == "xl/sharedStrings.xml" ||
                        entry.name == "xl/worksheets/sheet1.xml"
                    ) {
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)

                        while (true) {
                            val n = z.read(buffer)
                            if (n <= 0) break
                            out.write(buffer, 0, n)
                        }

                        val xml = String(
                            out.toByteArray(),
                            Charsets.UTF_8
                        )

                        if (entry.name.endsWith("sharedStrings.xml")) {
                            sharedXml = xml
                        } else {
                            sheetXml = xml
                        }
                    }

                    z.closeEntry()
                }
            }

            if (sheetXml.isBlank()) {
                throw Exception("برگه اول فایل اکسل پیدا نشد")
            }

            val shared = readXlsxSharedStrings(sharedXml)
            val rows = readXlsxRows(sheetXml, shared)

            var inserted = 0
            var duplicates = 0
            var skipped = 0

            rows.forEachIndexed { index, row ->
                val name = row[0].trim()
                val code = row[1].trim()
                val cls = row[2].trim()

                if (
                    index == 0 &&
                    (name.contains("نام") ||
                     code.contains("کد") ||
                     cls.contains("کلاس"))
                ) {
                    return@forEachIndexed
                }

                if (name.isBlank() || cls.isBlank()) {
                    skipped++
                    return@forEachIndexed
                }

                if (db.addStudent(name, code, cls, activeYear)) {
                    inserted++
                } else {
                    duplicates++
                }
            }

            toast(
                "ورود اکسل تمام شد\nثبت‌شده: $inserted نفر\nتکراری: $duplicates نفر\nردیف ناقص: $skipped نفر"
            )

        } catch (e: Exception) {
            toast("خواندن فایل اکسل ناموفق بود: ${e.message}")
        }
    }

    private fun readXlsxSharedStrings(xml: String): List<String> {
        if (xml.isBlank()) return emptyList()

        val result = mutableListOf<String>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()

        parser.setInput(StringReader(xml))

        var inItem = false
        var inText = false
        var value = StringBuilder()
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        inItem = true
                        value = StringBuilder()
                    }
                    "t" -> if (inItem) inText = true
                }

                XmlPullParser.TEXT,
                XmlPullParser.CDSECT -> {
                    if (inItem && inText) value.append(parser.text)
                }

                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inText = false
                    "si" -> {
                        result.add(value.toString())
                        inItem = false
                        inText = false
                    }
                }
            }

            event = parser.next()
        }

        return result
    }

    private fun readXlsxRows(
        xml: String,
        shared: List<String>
    ): List<List<String>> {
        val result = mutableListOf<List<String>>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()

        parser.setInput(StringReader(xml))

        var row: MutableMap<Int, String>? = null
        var cellIndex = 0
        var cellType = ""
        var inValue = false
        var inInlineText = false
        var value = StringBuilder()
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> row = mutableMapOf()

                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r") ?: "A1"

                        cellIndex = 0

                        for (ch in ref.takeWhile { it.isLetter() }) {
                            cellIndex = cellIndex * 26 +
                                (ch.uppercaseChar() - 'A' + 1)
                        }

                        cellIndex = (cellIndex - 1).coerceAtLeast(0)
                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        value = StringBuilder()
                    }

                    "v" -> inValue = true
                    "t" -> if (cellType == "inlineStr") {
                        inInlineText = true
                    }
                }

                XmlPullParser.TEXT,
                XmlPullParser.CDSECT -> {
                    if (inValue || inInlineText) {
                        value.append(parser.text)
                    }
                }

                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false

                    "c" -> {
                        val raw = value.toString()

                        val decoded = if (cellType == "s") {
                            shared.getOrNull(
                                raw.toIntOrNull() ?: -1
                            ).orEmpty()
                        } else {
                            raw
                        }

                        row?.set(cellIndex, decoded)
                    }

                    "row" -> {
                        val current = row ?: mutableMapOf()
                        result.add(
                            (0..2).map {
                                current[it].orEmpty()
                            }
                        )
                        row = null
                    }
                }
            }

            event = parser.next()
        }

        return result
    }

    // ---------------- حضور و غیاب ----------------

    private fun attendancePage() {
        setup("حضور و غیاب روزانه")

        addPanel("سال تحصیلی", activeYear, blue)

        val date = dateField(
            "تاریخ شمسی مانند 1405/09/13",
            todayJalali()
        )

        val classes = db.getClasses(activeYear)

        if (classes.isEmpty()) {
            addText("ابتدا دانش‌آموزان این سال را ثبت کنید")
        } else {
            val cls = Spinner(this)

            cls.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                classes
            )

            content().addView(cls, params())

            val rows = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            content().addView(rows)

            fun load() {
                rows.removeAllViews()

                if (cls.selectedItem == null) return

                db.getStudentsByClass(
                    activeYear,
                    cls.selectedItem.toString()
                ).forEach { st ->

                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(8, 5, 8, 5)
                        background = shape(white, 12)
                    }

                    row.addView(
                        TextView(this).apply {
                            text = st.first
                            textSize = 14f
                            setTextColor(navy)
                            gravity = Gravity.RIGHT
                        },
                        LinearLayout.LayoutParams(0, -2, 1f)
                    )

                    val status = Spinner(this)

                    status.adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_spinner_dropdown_item,
                        arrayOf("حاضر", "غایب", "تأخیر", "موجه")
                    )

                    row.addView(status)

                    row.tag = Pair(st.second, status)
                    rows.addView(row, params())
                }
            }

            cls.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {

                    override fun onNothingSelected(
                        parent: AdapterView<*>?
                    ) {}

                    override fun onItemSelected(
                        parent: AdapterView<*>?,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        load()
                    }
                }

            load()

            addButton("ذخیره حضور و غیاب این تاریخ") {
                val d = normalizeDate(date.text.toString())

                if (d == null) {
                    toast("تاریخ شمسی معتبر وارد کنید")
                } else {
                    for (i in 0 until rows.childCount) {
                        val r = rows.getChildAt(i)
                        val pair = r.tag as? Pair<*, *> ?: continue

                        db.saveAttendance(
                            pair.first.toString(),
                            d,
                            (pair.second as Spinner).selectedItem.toString(),
                            activeYear
                        )
                    }

                    toast("حضور و غیاب ذخیره شد")
                }
            }
        }

        back()
    }

    private fun attendanceHistoryPage() {
        setup("سوابق حضور و غیاب")

        val date = dateField("تاریخ شمسی؛ خالی = همه تاریخ‌ها")

        addButton("نمایش سوابق") {
            val v = date.text.toString().trim()

            val d = if (v.isBlank()) {
                null
            } else {
                normalizeDate(v)
            }

            if (v.isNotBlank() && d == null) {
                toast("تاریخ واردشده معتبر نیست")
                return@addButton
            }

            setup("نتایج حضور و غیاب")

            val records = db.getAttendance(activeYear, d)

            if (records.isEmpty()) {
                addText("سابقه‌ای پیدا نشد")
            } else {
                records.forEach {
                    addPanel(it, "سوابق سال $activeYear", blue)
                }
            }

            back { attendanceHistoryPage() }
        }

        back()
    }

    // ---------------- دفتر نمرات ----------------

    private fun gradePage() {
        setup("دفتر نمرات و ارزشیابی")

        addPanel(
            "دفاتر ارزشیابی",
            "دفتر موردنظر را انتخاب کنید",
            blue
        )

        addButton("📘 دفتر ارزشیابی مستمر نوبت اول") {
            assessmentBookPage("مستمر نوبت اول")
        }

        addButton("📗 دفتر ارزشیابی مستمر نوبت دوم") {
            assessmentBookPage("مستمر نوبت دوم")
        }

        addButton("دفتر نمرات عملی") {
            assessmentBookPage("عملی")
        }

        addButton("دفتر نمرات کتبی") {
            assessmentBookPage("کتبی")
        }

        addButton("دفتر نمرات نوبت اول") {
            assessmentBookPage("نوبت اول")
        }

        addButton("دفتر نمرات نوبت دوم") {
            assessmentBookPage("نوبت دوم")
        }

        addButton("مشاهده همه نمرات") {
            showGradeResults(null)
        }

        back()
    }

    private fun assessmentBookPage(typeName: String) {
        setup("دفتر $typeName")

        addPanel(
            "سال تحصیلی $activeYear",
            "ثبت و مشاهده نمرات: $typeName",
            blue
        )

        val students = db.getStudentPairs(activeYear)

        if (students.isEmpty()) {
            addText("ابتدا دانش‌آموز ثبت کنید")
            back { gradePage() }
            return
        }

        val st = Spinner(this)

        st.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            students.map { it.first }
        )

        content().addView(st, params())

        val score = field("نمره از ۰ تا ۲۰")

        val description = field("توضیحات نمره (اختیاری)")

        addButton("ذخیره نمره در دفتر $typeName") {
            val v = score.text.toString().toFloatOrNull()

            if (v == null || v < 0 || v > 20) {
                toast("نمره معتبر بین صفر تا بیست وارد کنید")
            } else {
                val selected = students.getOrNull(st.selectedItemPosition)

                if (selected == null) {
                    toast("دانش‌آموز را انتخاب کنید")
                } else {
                    db.saveGrade(
                        selected.second,
                        typeName,
                        v,
                        activeYear,
                        description.text.toString()
                    )

                    toast("نمره در دفتر $typeName ذخیره شد")

                    score.text.clear()
                    description.text.clear()
                }
            }
        }

        addButton("مشاهده نمرات این دفتر") {
            showGradeResults(typeName)
        }

        back { gradePage() }
    }

    private fun showGradeResults(typeName: String?) {
        setup(
            if (typeName == null) {
                "همه نمرات سال $activeYear"
            } else {
                "نمرات $typeName"
            }
        )

        val grades = db.getGrades(activeYear, typeName)

        if (grades.isEmpty()) {
            addText("هنوز نمره‌ای در این دفتر ثبت نشده است")
        } else {
            grades.forEach {
                addPanel(
                    it,
                    "سال تحصیلی $activeYear",
                    blue
                )
            }
        }

        back { gradePage() }
    }

    // ---------------- فعالیت‌های کلاسی ----------------

    private fun activityPage() {
        setup("فعالیت‌های کلاسی")

        val title = field("عنوان فعالیت یا تکلیف")
        val desc = field("توضیحات فعالیت")

        val date = dateField(
            "تاریخ شمسی",
            todayJalali()
        )

        addButton("ثبت فعالیت کلاسی") {
            val d = normalizeDate(date.text.toString())

            if (title.text.isBlank()) {
                toast("عنوان فعالیت را وارد کنید")
            } else if (d == null) {
                toast("تاریخ شمسی را درست وارد کنید")
            } else {
                db.saveActivity(
                    title.text.toString(),
                    desc.text.toString(),
                    d,
                    activeYear
                )

                toast("فعالیت ثبت شد")

                title.text.clear()
                desc.text.clear()
            }
        }

        addButton("مشاهده فعالیت‌های ثبت‌شده") {
            setup("فعالیت‌های $activeYear")

            val activities = db.getActivities(activeYear)

            if (activities.isEmpty()) {
                addText("فعالیتی ثبت نشده است")
            } else {
                activities.forEach {
                    addPanel(it, "فعالیت کلاسی", blue)
                }
            }

            back { activityPage() }
        }

        back()
    }

    private fun sendPage() {
        setup("ارسال اطلاعات به مدیریت")

        addPanel(
            "وضعیت ارتباط",
            "اطلاعات فعلاً در حافظه همین گوشی ذخیره می‌شوند. برای ارسال زنده اطلاعات به مدیریت، سرور و نسخه مدیریت باید جداگانه راه‌اندازی شوند.",
            Color.rgb(190, 112, 38)
        )

        back()
    }

    // ---------------- تقویم شمسی ----------------

    private fun showJalaliCalendar(target: EditText) {
        val current = normalizeDate(target.text.toString())
            ?: todayJalali()

        val p = current.split("/")

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 12, 18, 12)
        }

        layout.addView(
            TextView(this).apply {
                text = "انتخاب تاریخ شمسی"
                textSize = 19f
                gravity = Gravity.CENTER
                setTextColor(blue)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(8, 8, 8, 18)
            }
        )

        val yp = NumberPicker(this).apply {
            minValue = 1300
            maxValue = 1500
            value = p[0].toInt().coerceIn(1300, 1500)
            wrapSelectorWheel = false
        }

        val mp = NumberPicker(this).apply {
            minValue = 1
            maxValue = 12
            value = p[1].toInt()
            displayedValues = monthNames
            wrapSelectorWheel = false
        }

        val dp = NumberPicker(this).apply {
            minValue = 1
            maxValue = jalaliMonthLength(
                p[0].toInt(),
                p[1].toInt()
            )
            value = p[2].toInt().coerceAtMost(maxValue)
            wrapSelectorWheel = false
        }

        fun days() {
            val max = jalaliMonthLength(yp.value, mp.value)
            val old = dp.value
            dp.maxValue = max
            dp.value = old.coerceAtMost(max)
        }

        yp.setOnValueChangedListener { _, _, _ -> days() }
        mp.setOnValueChangedListener { _, _, _ -> days() }

        val picks = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun picker(label: String, n: NumberPicker) {
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }

            col.addView(
                TextView(this).apply {
                    text = label
                    gravity = Gravity.CENTER
                    setTextColor(Color.DKGRAY)
                }
            )

            col.addView(n)

            picks.addView(
                col,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
        }

        picker("سال", yp)
        picker("ماه", mp)
        picker("روز", dp)

        layout.addView(picks)

        AlertDialog.Builder(this)
            .setView(layout)
            .setPositiveButton("ثبت تاریخ") { _, _ ->
                target.setText(
                    "%04d/%02d/%02d".format(
                        Locale.US,
                        yp.value,
                        mp.value,
                        dp.value
                    )
                )
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun jalaliMonthLength(y: Int, m: Int): Int {
        return when (m) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isJalaliLeap(y)) 30 else 29
            else -> 30
        }
    }

    private fun isJalaliLeap(year: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756,
            818, 1111, 1181, 1210, 1635,
            2060, 2097, 2192, 2262, 2324,
            2394, 2456, 3178
        )

        if (year < breaks.first() || year >= breaks.last()) {
            return false
        }

        var jp = breaks[0]
        var jump = 0

        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp

            if (year < jm) break

            jp = jm
        }

        var n = year - jp

        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }

        var leap = ((n + 1) % 33 - 1) % 4

        if (leap == -1) leap = 4

        return leap == 0
    }

    private fun todayJalali(): String {
        val c = Calendar.getInstance()

        val j = gregorianToJalali(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )

        return "%04d/%02d/%02d".format(
            Locale.US,
            j[0],
            j[1],
            j[2]
        )
    }

    private fun normalizeDate(value: String): String? {
        val p = value.trim()
            .replace('-', '/')
            .replace('٫', '/')
            .split('/')

        if (p.size != 3) return null

        val y = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        val d = p[2].toIntOrNull() ?: return null

        if (
            y !in 1300..1500 ||
            m !in 1..12 ||
            d !in 1..jalaliMonthLength(y, m)
        ) {
            return null
        }

        return "%04d/%02d/%02d".format(
            Locale.US,
            y,
            m,
            d
        )
    }

    private fun gregorianToJalali(
        gy0: Int,
        gm: Int,
        gd: Int
    ): IntArray {
        val gdm = intArrayOf(
            0, 31,
            if (isGregorianLeap(gy0)) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )

        val gy = gy0 - 1600
        val gm0 = gm - 1
        val gd0 = gd - 1

        var g = 365 * gy +
            (gy + 3) / 4 -
            (gy + 99) / 100 +
            (gy + 399) / 400

        for (i in 0 until gm0) {
            g += gdm[i]
        }

        g += gd0

        var j = g - 79

        val np = j / 12053
        j %= 12053

        var jy = 979 + 33 * np + 4 * (j / 1461)

        j %= 1461

        if (j >= 366) {
            jy += (j - 1) / 365
            j = (j - 1) % 365
        }

        val jm: Int
        val jd: Int

        if (j < 186) {
            jm = 1 + j / 31
            jd = 1 + j % 31
        } else {
            jm = 7 + (j - 186) / 30
            jd = 1 + (j - 186) % 30
        }

        return intArrayOf(jy, jm, jd)
    }

    private fun isGregorianLeap(y: Int): Boolean {
        return y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (userRole.isNotBlank()) {
            AlertDialog.Builder(this)
                .setTitle("بازگشت")
                .setMessage("به صفحه اصلی برگردید؟")
                .setPositiveButton("بله") { _, _ ->
                    showDashboard()
                }
                .setNegativeButton("خیر", null)
                .show()
        } else {
            super.onBackPressed()
        }
    }
}

// ---------------- پرچم ایران ----------------

private class IranFlagView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(35, 150, 80)
        canvas.drawRect(0f, 0f, w, h / 3f, paint)

        paint.color = Color.WHITE
        canvas.drawRect(0f, h / 3f, w, 2f * h / 3f, paint)

        paint.color = Color.rgb(210, 35, 48)
        canvas.drawRect(0f, 2f * h / 3f, w, h, paint)

        paint.color = Color.rgb(205, 25, 45)
        paint.strokeWidth = 2.2f
        paint.style = Paint.Style.STROKE

        val cx = w / 2f
        val cy = h / 2f

        val path = Path()

        path.moveTo(cx, cy - 9f)
        path.lineTo(cx, cy + 10f)

        path.moveTo(cx - 7f, cy - 5f)
        path.quadTo(cx - 2f, cy - 11f, cx, cy - 5f)
        path.quadTo(cx + 2f, cy - 11f, cx + 7f, cy - 5f)

        path.moveTo(cx - 7f, cy + 3f)
        path.quadTo(cx, cy + 10f, cx + 7f, cy + 3f)

        canvas.drawPath(path, paint)

        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy - 8f, 2f, paint)
    }
}

// ---------------- پایگاه داده ----------------

class SchoolDatabase(context: Context) :
    SQLiteOpenHelper(context, "teacher_school.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE students(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "code TEXT," +
                "class_name TEXT NOT NULL," +
                "school_year TEXT NOT NULL," +
                "UNIQUE(code,school_year))"
        )

        db.execSQL(
            "CREATE TABLE attendance(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER," +
                "student_name TEXT," +
                "date TEXT," +
                "status TEXT," +
                "school_year TEXT)"
        )

        db.execSQL(
            "CREATE TABLE grades(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER," +
                "student_name TEXT," +
                "grade_type TEXT," +
                "score REAL," +
                "school_year TEXT," +
                "description TEXT DEFAULT '')"
        )

        db.execSQL(
            "CREATE TABLE activities(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT," +
                "description TEXT," +
                "date TEXT," +
                "school_year TEXT)"
        )

        db.execSQL(
            "CREATE TABLE school_years(year TEXT PRIMARY KEY)"
        )

        db.execSQL(
            "CREATE TABLE teachers(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "full_name TEXT NOT NULL," +
                "subject TEXT," +
                "login_code TEXT UNIQUE NOT NULL," +
                "active INTEGER DEFAULT 1)"
        )

        db.execSQL(
            "INSERT INTO school_years(year) VALUES('1405-1406')"
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

        if (oldVersion < 2) {
            db.execSQL(
                "ALTER TABLE students ADD COLUMN school_year TEXT NOT NULL DEFAULT '1405-1406'"
            )

            db.execSQL(
                "ALTER TABLE attendance ADD COLUMN school_year TEXT NOT NULL DEFAULT '1405-1406'"
            )

            db.execSQL(
                "ALTER TABLE grades ADD COLUMN school_year TEXT NOT NULL DEFAULT '1405-1406'"
            )

            db.execSQL(
                "ALTER TABLE activities ADD COLUMN date TEXT NOT NULL DEFAULT ''"
            )

            db.execSQL(
                "ALTER TABLE activities ADD COLUMN school_year TEXT NOT NULL DEFAULT '1405-1406'"
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS school_years(year TEXT PRIMARY KEY)"
            )

            db.execSQL(
                "INSERT OR IGNORE INTO school_years(year) VALUES('1405-1406')"
            )
        }

        if (oldVersion < 3) {
            db.execSQL(
                "ALTER TABLE grades ADD COLUMN description TEXT DEFAULT ''"
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS teachers(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "full_name TEXT NOT NULL," +
                    "subject TEXT," +
                    "login_code TEXT UNIQUE NOT NULL," +
                    "active INTEGER DEFAULT 1)"
            )
        }
    }

    fun correctLegacyYear() {
        val d = writableDatabase

        d.beginTransaction()

        try {
            d.execSQL(
                "UPDATE students SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )

            d.execSQL(
                "UPDATE attendance SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )

            d.execSQL(
                "UPDATE grades SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )

            d.execSQL(
                "UPDATE activities SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )

            d.execSQL(
                "DELETE FROM school_years WHERE year='1406-1405'"
            )

            d.execSQL(
                "INSERT OR IGNORE INTO school_years(year) VALUES('1405-1406')"
            )

            d.setTransactionSuccessful()

        } finally {
            d.endTransaction()
        }
    }

    // سال تحصیلی

    fun addYear(y: String) {
        writableDatabase.execSQL(
            "INSERT OR IGNORE INTO school_years(year) VALUES(?)",
            arrayOf(y)
        )
    }

    fun getYears(): List<String> {
        val a = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT year FROM school_years ORDER BY year DESC",
            null
        ).use {
            while (it.moveToNext()) {
                a.add(it.getString(0))
            }
        }

        if (!a.contains("1405-1406")) {
            a.add("1405-1406")
        }

        return a.distinct()
    }

    // معلمان

    fun addTeacher(
        name: String,
        subject: String,
        code: String
    ): Boolean {

        val values = ContentValues().apply {
            put("full_name", name)
            put("subject", subject)
            put("login_code", code)
            put("active", 1)
        }

        return try {
            writableDatabase.insertOrThrow(
                "teachers",
                null,
                values
            ) > 0
        } catch (_: Exception) {
            false
        }
    }

    fun getTeacherByCode(code: String): Pair<String, String>? {
        readableDatabase.rawQuery(
            "SELECT full_name,subject FROM teachers WHERE login_code=? AND active=1",
            arrayOf(code)
        ).use {
            if (it.moveToFirst()) {
                return it.getString(0) to (it.getString(1) ?: "")
            }
        }

        return null
    }

    fun getTeachers(): List<Triple<String, String, String>> {
        val result = mutableListOf<Triple<String, String, String>>()

        readableDatabase.rawQuery(
            "SELECT full_name,subject,login_code FROM teachers WHERE active=1 ORDER BY full_name",
            null
        ).use {
            while (it.moveToNext()) {
                result.add(
                    Triple(
                        it.getString(0),
                        it.getString(1) ?: "",
                        it.getString(2)
                    )
                )
            }
        }

        return result
    }

    fun disableTeacher(code: String) {
        val values = ContentValues().apply {
            put("active", 0)
        }

        writableDatabase.update(
            "teachers",
            values,
            "login_code=?",
            arrayOf(code)
        )
    }

    // دانش‌آموزان

    fun addStudent(
        name: String,
        code: String,
        cls: String,
        year: String
    ): Boolean {

        val v = ContentValues().apply {
            put("name", name)
            put("code", code.ifBlank { null })
            put("class_name", cls)
            put("school_year", year)
        }

        return try {
            writableDatabase.insertOrThrow(
                "students",
                null,
                v
            ) > 0
        } catch (_: Exception) {
            false
        }
    }

    fun getStudents(year: String): List<String> {
        val a = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT name,code,class_name FROM students WHERE school_year=? ORDER BY class_name,name",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                a.add(
                    "${it.getString(0)} | ${it.getString(1) ?: "-"} | ${it.getString(2)}"
                )
            }
        }

        return a
    }

    fun getStudentPairs(year: String): List<Pair<String, String>> {
        val a = mutableListOf<Pair<String, String>>()

        readableDatabase.rawQuery(
            "SELECT name,id FROM students WHERE school_year=? ORDER BY name",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                a.add(it.getString(0) to it.getString(1))
            }
        }

        return a
    }

    fun getClasses(year: String): List<String> {
        val a = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT DISTINCT class_name FROM students WHERE school_year=? ORDER BY class_name",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                a.add(it.getString(0))
            }
        }

        return a
    }

    fun getStudentsByClass(
        year: String,
        cls: String
    ): List<Pair<String, String>> {

        val a = mutableListOf<Pair<String, String>>()

        readableDatabase.rawQuery(
            "SELECT name,id FROM students WHERE school_year=? AND class_name=? ORDER BY name",
            arrayOf(year, cls)
        ).use {
            while (it.moveToNext()) {
                a.add(it.getString(0) to it.getString(1))
            }
        }

        return a
    }

    // حضور و غیاب

    fun saveAttendance(
        id: String,
        date: String,
        status: String,
        year: String
    ) {

        val name = readableDatabase.rawQuery(
            "SELECT name FROM students WHERE id=?",
            arrayOf(id)
        ).use {
            if (it.moveToFirst()) it.getString(0) else ""
        }

        val v = ContentValues().apply {
            put("student_id", id.toLong())
            put("student_name", name)
            put("date", date)
            put("status", status)
            put("school_year", year)
        }

        writableDatabase.insert(
            "attendance",
            null,
            v
        )
    }

    fun getAttendance(
        year: String,
        date: String?
    ): List<String> {

        val sql = if (date == null) {
            "SELECT date,student_name,status FROM attendance WHERE school_year=? ORDER BY date DESC,student_name"
        } else {
            "SELECT date,student_name,status FROM attendance WHERE school_year=? AND date=? ORDER BY student_name"
        }

        val args = if (date == null) {
            arrayOf(year)
        } else {
            arrayOf(year, date)
        }

        val a = mutableListOf<String>()

        readableDatabase.rawQuery(sql, args).use {
            while (it.moveToNext()) {
                a.add(
                    "${it.getString(0)} | ${it.getString(1)} | ${it.getString(2)}"
                )
            }
        }

        return a
    }

    // نمرات

    fun saveGrade(
        id: String,
        type: String,
        score: Float,
        year: String,
        description: String = ""
    ) {

        val name = readableDatabase.rawQuery(
            "SELECT name FROM students WHERE id=?",
            arrayOf(id)
        ).use {
            if (it.moveToFirst()) it.getString(0) else ""
        }

        val v = ContentValues().apply {
            put("student_id", id.toLong())
            put("student_name", name)
            put("grade_type", type)
            put("score", score)
            put("school_year", year)
            put("description", description)
        }

        writableDatabase.insert(
            "grades",
            null,
            v
        )
    }

    fun getGrades(
        year: String,
        type: String? = null
    ): List<String> {

        val sql: String
        val args: Array<String>

        if (type == null) {
            sql = "SELECT student_name,grade_type,score,description FROM grades WHERE school_year=? ORDER BY student_name"
            args = arrayOf(year)
        } else {
            sql = "SELECT student_name,grade_type,score,description FROM grades WHERE school_year=? AND grade_type=? ORDER BY student_name"
            args = arrayOf(year, type)
        }

        val a = mutableListOf<String>()

        readableDatabase.rawQuery(sql, args).use {
            while (it.moveToNext()) {
                a.add(
                    "${it.getString(0)} | ${it.getString(1)} | نمره: ${it.getString(2)}\n${it.getString(3) ?: ""}"
                )
            }
        }

        return a
    }

    // فعالیت‌ها

    fun saveActivity(
        title: String,
        description: String,
        date: String,
        year: String
    ) {

        val v = ContentValues().apply {
            put("title", title)
            put("description", description)
            put("date", date)
            put("school_year", year)
        }

        writableDatabase.insert(
            "activities",
            null,
            v
        )
    }

    fun getActivities(year: String): List<String> {
        val a = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT date,title,description FROM activities WHERE school_year=? ORDER BY id DESC",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                a.add(
                    "${it.getString(0)}\n${it.getString(1)}\n${it.getString(2)}"
                )
            }
        }

        return a
    }
}
