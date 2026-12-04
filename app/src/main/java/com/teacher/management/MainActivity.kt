
package com.teacher.management

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.widget.*
import android.text.InputType
import android.view.View
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var db: SchoolDatabase
    private lateinit var root: LinearLayout

    private val navy = Color.rgb(16, 54, 100)
    private val blue = Color.rgb(25, 100, 190)
    private val light = Color.rgb(239, 245, 253)
    private val dark = Color.rgb(30, 48, 75)

    // سال تحصیلی پیش‌فرض
    private val yearDefault = "1406-1405"

    private val prefs by lazy {
        getSharedPreferences("school_settings", MODE_PRIVATE)
    }

    private fun currentYear(): String =
        prefs.getString("school_year", yearDefault) ?: yearDefault

    private fun schoolName(): String =
        prefs.getString(
            "school_name",
            "هنرستان آیت‌الله طالقانی بندر گناوه"
        ) ?: "هنرستان آیت‌الله طالقانی بندر گناوه"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = SchoolDatabase(this)

        // انتقال سال فعال قدیمی به سال تحصیلی جدید
        val savedYear = prefs.getString("school_year", null)

        if (savedYear == null || savedYear == "1405-1406") {
            prefs.edit()
                .putString("school_year", yearDefault)
                .apply()
        }

        // اضافه کردن سال جدید بدون حذف سال‌ها و اطلاعات قبلی
        db.addYear(yearDefault)

        showDashboard()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int = 18): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun gradient(c1: Int, c2: Int): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(c1, c2)
        ).apply {
            cornerRadius = dp(18).toFloat()
        }
    }

    private fun setup(title: String) {
        val scroll = ScrollView(this)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(20))
            setBackgroundColor(light)
        }

        scroll.addView(root)
        setContentView(scroll)

        val header = TextView(this).apply {
            text = title
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(navy, blue)
            setPadding(dp(12), dp(20), dp(12), dp(20))
        }

        root.addView(
            header,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(15)
            }
        )
    }

    private fun addText(
        value: String,
        size: Float = 16f,
        color: Int = dark,
        bold: Boolean = false,
        center: Boolean = false
    ) {
        val text = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = if (center) Gravity.CENTER else Gravity.RIGHT
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(9), dp(8), dp(9))
        }
        root.addView(text)
    }

    private fun addButton(
        title: String,
        color1: Int = blue,
        color2: Int = navy,
        action: () -> Unit
    ) {
        val button = TextView(this).apply {
            text = title
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(color1, color2)
            setPadding(dp(12), dp(18), dp(12), dp(18))
            elevation = dp(4).toFloat()
            setOnClickListener { action() }
        }

        root.addView(
            button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(11)
            }
        )
    }

    private fun addInput(
        hint: String,
        inputType: Int = InputType.TYPE_CLASS_TEXT
    ): EditText {
        val edit = EditText(this).apply {
            this.hint = hint
            this.inputType = inputType
            textSize = 16f
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            setSingleLine(true)
            background = rounded(Color.WHITE, 14)
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }

        root.addView(
            edit,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(54)
            ).apply {
                bottomMargin = dp(10)
            }
        )
        return edit
    }

    private fun addFooter() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(18), dp(10), dp(10))
            background = rounded(Color.WHITE, 18)
        }

        val origin = TextView(this).apply {
            text = "خاستگاه طرح: هنرستان آیت‌الله طالقانی بندر گناوه"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(navy)
        }

        val label = TextView(this).apply {
            text = "طراح و توسعه‌دهنده سامانه"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(dark)
        }

        val name = TextView(this).apply {
            text = "مهندس علی پورمحمد"
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(navy)
            setPadding(0, dp(5), 0, dp(5))
        }

        box.addView(origin)
        box.addView(label)
        box.addView(name)

        root.addView(
            box,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(15)
            }
        )
    }

    // سربرگ تصویری هنرستان
    private fun addSchoolPhotoHeader() {
        val frame = FrameLayout(this).apply {
            background = gradient(navy, blue)
        }

        val imageId = resources.getIdentifier(
            "school_photo",
            "drawable",
            packageName
        )

        if (imageId != 0) {
            val image = ImageView(this).apply {
                setImageResource(imageId)
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = 0.75f
            }

            frame.addView(
                image,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    dp(210)
                )
            )
        }

        val overlay = View(this).apply {
            setBackgroundColor(Color.argb(75, 0, 20, 50))
        }

        frame.addView(
            overlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(210)
            )
        )

        val title = TextView(this).apply {
            text = "سامانه هوشمند مدیریت مدارس"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setShadowLayer(5f, 2f, 2f, Color.BLACK)
        }

        val subtitle = TextView(this).apply {
            text = "ویژه مدارس شهرستان گناوه"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setShadowLayer(4f, 2f, 2f, Color.BLACK)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(18), dp(10), dp(18))
            addView(title)
            addView(subtitle)
        }

        frame.addView(
            content,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(210)
            )
        )

        root.addView(
            frame,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(210)
            ).apply {
                bottomMargin = dp(14)
            }
        )
    }

    private fun showDashboard() {
        setup("مدیریت هوشمند امور آموزشی")
        addSchoolPhotoHeader()

        val schoolCard = TextView(this).apply {
            text = "${schoolName()}\nسال تحصیلی ${currentYear()}"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(navy, blue)
            setPadding(dp(10), dp(16), dp(10), dp(16))
        }

        root.addView(
            schoolCard,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(18)
            }
        )

        addText("داشبورد آموزشی", 20f, navy, true)

        addButton(
            "🏫  انتخاب مدرسه و سال تحصیلی",
            Color.rgb(35, 115, 190), navy
        ) {
            schoolSettingsPage()
        }

        addButton(
            "👨‍🏫  مشخصات معلم",
            Color.rgb(45, 130, 210), navy
        ) {
            teacherPage()
        }

        addButton(
            "👨‍🎓  کلاس‌ها و دانش‌آموزان",
            Color.rgb(100, 80, 210), Color.rgb(65, 50, 160)
        ) {
            studentPage()
        }

        addButton(
            "📥  ورود گروهی دانش‌آموزان از فایل اکسل",
            Color.rgb(0, 160, 140), Color.rgb(0, 110, 105)
        ) {
            importPage()
        }

        addButton(
            "📅  حضور و غیاب روزانه",
            Color.rgb(20, 170, 125), Color.rgb(0, 115, 95)
        ) {
            attendancePage()
        }

        addButton(
            "📋  مشاهده سوابق حضور و غیاب",
            Color.rgb(35, 145, 190), Color.rgb(15, 90, 150)
        ) {
            attendanceHistoryPage()
        }

        addButton(
            "📝  دفتر نمرات و ارزشیابی",
            Color.rgb(240, 150, 25), Color.rgb(190, 90, 0)
        ) {
            gradePage()
        }

        addButton(
            "📚  ثبت و مشاهده فعالیت‌های کلاسی",
            Color.rgb(220, 65, 115), Color.rgb(165, 35, 90)
        ) {
            activityPage()
        }

        addButton(
            "📨  ارسال اطلاعات به مدیریت",
            Color.rgb(40, 100, 210), navy
        ) {
            sendPage()
        }

        addFooter()
    }

    private fun schoolSettingsPage() {
        setup("مدیریت مدرسه و سال تحصیلی")

        addText("نام مدرسه فعلی", 16f, navy, true)
        val school = addInput("نام مدرسه")
        school.setText(schoolName())

        addButton("ذخیره نام مدرسه") {
            val value = school.text.toString().trim()
            if (value.isNotEmpty()) {
                prefs.edit().putString("school_name", value).apply()
                toast("نام مدرسه ذخیره شد")
                showDashboard()
            }
        }

        addText("انتخاب سال تحصیلی", 16f, navy, true)

        val years = db.getYears().toMutableList()
        if (!years.contains(currentYear())) years.add(currentYear())

        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            years
        )
        spinner.setSelection(years.indexOf(currentYear()).coerceAtLeast(0))
        root.addView(spinner)

        addButton("تغییر سال تحصیلی") {
            val selected = spinner.selectedItem.toString()
            prefs.edit().putString("school_year", selected).apply()
            toast("سال تحصیلی تغییر کرد")
            showDashboard()
        }

        val newYear = addInput("مثلاً 1407-1406")

        addButton("افزودن سال تحصیلی جدید") {
            val value = newYear.text.toString().trim()
            if (value.isNotEmpty()) {
                db.addYear(value)
                toast("سال تحصیلی اضافه شد")
                schoolSettingsPage()
            }
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun teacherPage() {
        setup("مشخصات معلم")

        val name = addInput("نام و نام خانوادگی معلم")
        val subject = addInput("نام درس یا رشته")
        val phone = addInput("شماره تماس")

        val p = getSharedPreferences("teacher", MODE_PRIVATE)
        name.setText(p.getString("name", ""))
        subject.setText(p.getString("subject", ""))
        phone.setText(p.getString("phone", ""))

        addButton("ذخیره مشخصات") {
            p.edit()
                .putString("name", name.text.toString())
                .putString("subject", subject.text.toString())
                .putString("phone", phone.text.toString())
                .apply()
            toast("مشخصات ذخیره شد")
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun studentPage() {
        setup("مدیریت کلاس‌ها و دانش‌آموزان")

        val className = addInput("نام کلاس")
        val studentName = addInput("نام و نام خانوادگی دانش‌آموز")
        val code = addInput("کد دانش‌آموزی")

        addButton("ثبت دانش‌آموز") {
            val n = studentName.text.toString().trim()
            val c = className.text.toString().trim()
            val cd = code.text.toString().trim()

            if (n.isEmpty() || c.isEmpty()) {
                toast("نام دانش‌آموز و کلاس را وارد کنید")
            } else if (db.addStudent(n, cd, c, currentYear())) {
                toast("دانش‌آموز ثبت شد")
                studentName.text.clear()
                code.text.clear()
            } else {
                toast("این کد دانش‌آموزی قبلاً ثبت شده است")
            }
        }

        addButton("مشاهده فهرست دانش‌آموزان") {
            showStudentList()
        }

        addButton("ورود گروهی از فایل اکسل") {
            importPage()
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun showStudentList() {
        setup("فهرست دانش‌آموزان")

        val students = db.getStudents(currentYear())

        if (students.isEmpty()) {
            addText("هنوز دانش‌آموزی ثبت نشده است", 17f)
        } else {
            students.forEachIndexed { index, student ->
                addText("${index + 1}. $student", 15f)
            }
        }

        addButton("بازگشت") { studentPage() }
    }

    private fun importPage() {
        setup("ورود گروهی دانش‌آموزان")

        addText(
            "فایل فهرست دانش‌آموزان را با قالب CSV ذخیره‌شده از اکسل انتخاب کنید.",
            15f
        )

        addText(
            "ترتیب ستون‌ها: نام دانش‌آموز، کد دانش‌آموزی، نام کلاس",
            14f,
            navy
        )

        addButton("انتخاب فایل اکسل ذخیره‌شده به صورت CSV") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            startActivityForResult(intent, 100)
        }

        addButton("بازگشت") { showDashboard() }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            importCsv(uri)
        }
    }

    private fun importCsv(uri: Uri) {
        try {
            val input = contentResolver.openInputStream(uri) ?: return
            val reader = BufferedReader(
                InputStreamReader(input, Charsets.UTF_8)
            )

            var count = 0
            var line = reader.readLine()

            while (line != null) {
                val parts = line.split(",", ";").map {
                    it.trim().trim('"')
                }

                if (parts.size >= 3) {
                    val name = parts[0].removePrefix("\uFEFF")
                    val code = parts[1]
                    val cls = parts[2]

                    if (
                        name.isNotEmpty() &&
                        !name.contains("نام دانش‌آموز") &&
                        db.addStudent(name, code, cls, currentYear())
                    ) {
                        count++
                    }
                }
                line = reader.readLine()
            }

            reader.close()
            toast("$count دانش‌آموز وارد شد")
            showDashboard()

        } catch (e: Exception) {
            toast("خطا در خواندن فایل: ${e.message}")
        }
    }

    private fun attendancePage() {
        setup("ثبت حضور و غیاب روزانه")

        val date = addInput("تاریخ شمسی مانند 1405/09/13")
        date.setText(todayJalali())

        val students = db.getStudentPairs(currentYear())

        if (students.isEmpty()) {
            addText("ابتدا دانش‌آموزان را ثبت کنید")
        } else {
            val rows = mutableListOf<Pair<Int, Spinner>>()

            students.forEach { student ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = rounded(Color.WHITE, 12)
                    setPadding(dp(8), dp(5), dp(8), dp(5))
                }

                val name = TextView(this).apply {
                    text = student.second
                    textSize = 14f
                    setTextColor(dark)
                }

                row.addView(
                    name,
                    LinearLayout.LayoutParams(0, dp(55), 1f)
                )

                val status = Spinner(this)
                status.adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    arrayOf("حاضر", "غایب", "تأخیر", "موجه")
                )

                row.addView(status)
                root.addView(row)
                rows.add(Pair(student.first, status))
            }

            addButton("ذخیره حضور و غیاب") {
                val d = date.text.toString().trim()
                if (d.isEmpty()) {
                    toast("تاریخ را وارد کنید")
                    return@addButton
                }

                rows.forEach {
                    db.saveAttendance(
                        it.first,
                        d,
                        it.second.selectedItem.toString(),
                        currentYear()
                    )
                }

                toast("حضور و غیاب ذخیره شد")
            }
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun attendanceHistoryPage() {
        setup("سوابق حضور و غیاب")

        val date = addInput("تاریخ شمسی برای جستجو (اختیاری)")

        addButton("نمایش سوابق") {
            val result = db.getAttendance(
                currentYear(),
                date.text.toString().trim()
            )
            showAttendanceResults(result)
        }

        addButton("نمایش همه سوابق") {
            val result = db.getAttendance(currentYear(), "")
            showAttendanceResults(result)
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun showAttendanceResults(result: List<String>) {
        setup("نتایج سوابق حضور و غیاب")

        if (result.isEmpty()) {
            addText("سابقه‌ای پیدا نشد")
        } else {
            result.forEach { addText(it, 14f) }
        }

        addButton("بازگشت") { attendanceHistoryPage() }
    }

    private fun gradePage() {
        setup("دفتر نمرات و ارزشیابی")

        val students = db.getStudentPairs(currentYear())

        if (students.isEmpty()) {
            addText("ابتدا دانش‌آموز ثبت کنید")
        } else {
            val studentSpinner = Spinner(this)
            studentSpinner.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                students.map { it.second }
            )
            root.addView(studentSpinner)

            val types = arrayOf(
                "مستمر",
                "عملی",
                "کتبی",
                "آزمایشی",
                "نوبت اول",
                "نوبت دوم"
            )

            val typeSpinner = Spinner(this)
            typeSpinner.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                types
            )
            root.addView(typeSpinner)

            val score = addInput(
                "نمره از 0 تا 20",
                InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
            )

            addButton("ثبت نمره") {
                val value = score.text.toString().toFloatOrNull()

                if (value == null || value < 0 || value > 20) {
                    toast("نمره معتبر وارد کنید")
                } else {
                    val studentId =
                        students[studentSpinner.selectedItemPosition].first

                    db.saveGrade(
                        studentId,
                        typeSpinner.selectedItem.toString(),
                        value,
                        currentYear()
                    )
                    toast("نمره ثبت شد")
                    score.text.clear()
                }
            }

            addButton("مشاهده نمرات ثبت‌شده") {
                showGrades()
            }
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun showGrades() {
        setup("فهرست نمرات")

        val grades = db.getGrades(currentYear())

        if (grades.isEmpty()) {
            addText("نمره‌ای ثبت نشده است")
        } else {
            grades.forEach { addText(it, 14f) }
        }

        addButton("بازگشت") { gradePage() }
    }

    private fun activityPage() {
        setup("فعالیت‌های کلاسی")

        val title = addInput("عنوان فعالیت یا تکلیف")
        val date = addInput("تاریخ شمسی")
        date.setText(todayJalali())

        val description = EditText(this).apply {
            hint = "توضیحات فعالیت"
            textSize = 15f
            gravity = Gravity.RIGHT or Gravity.TOP
            minLines = 3
            background = rounded(Color.WHITE, 14)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        root.addView(
            description,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(110)
            ).apply {
                bottomMargin = dp(12)
            }
        )

        addButton("ثبت فعالیت") {
            if (title.text.toString().trim().isEmpty()) {
                toast("عنوان فعالیت را وارد کنید")
            } else {
                db.saveActivity(
                    title.text.toString(),
                    description.text.toString(),
                    date.text.toString(),
                    currentYear()
                )
                toast("فعالیت ثبت شد")
                title.text.clear()
                description.text.clear()
            }
        }

        addButton("مشاهده فعالیت‌های ثبت‌شده") {
            showActivities()
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun showActivities() {
        setup("فعالیت‌های ثبت‌شده")

        val items = db.getActivities(currentYear())

        if (items.isEmpty()) {
            addText("فعالیتی ثبت نشده است")
        } else {
            items.forEachIndexed { index, item ->
                addText("${index + 1}. $item", 14f)
            }
        }

        addButton("بازگشت") { activityPage() }
    }

    private fun sendPage() {
        setup("ارتباط با مدیریت")

        addText(
            "اطلاعات فعلاً در حافظه گوشی ذخیره می‌شوند.",
            16f
        )

        addText(
            "برای دریافت و ارسال زنده اطلاعات، باید نسخه مدیریت و سرور مشترک طراحی و متصل شوند.",
            14f
        )

        addButton("بازگشت") { showDashboard() }
    }

    private fun todayJalali(): String {
        val date = SimpleDateFormat(
            "yyyy/MM/dd",
            Locale.US
        ).format(Date())

        return gregorianToJalali(date)
    }

    private fun gregorianToJalali(input: String): String {
        return try {
            val p = input.split("/")
            val gy = p[0].toInt()
            val gm = p[1].toInt()
            val gd = p[2].toInt()

            val gDays = intArrayOf(
                0, 31, 59, 90, 120, 151,
                181, 212, 243, 273, 304, 334
            )

            val gy2 = if (gm > 2) gy + 1 else gy

            var days =
                355666 +
                365 * gy +
                (gy2 + 3) / 4 -
                (gy2 + 99) / 100 +
                (gy2 + 399) / 400 +
                gd +
                gDays[gm - 1]

            var jy = -1595 + 33 * (days / 12053)
            days %= 12053

            jy += 4 * (days / 1461)
            days %= 1461

            if (days > 365) {
                jy += (days - 1) / 365
                days = (days - 1) % 365
            }

            val jm: Int
            val jd: Int

            if (days < 186) {
                jm = 1 + days / 31
                jd = 1 + days % 31
            } else {
                jm = 7 + (days - 186) / 30
                jd = 1 + (days - 186) % 30
            }

            "%04d/%02d/%02d".format(jy, jm, jd)

        } catch (e: Exception) {
            input
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        showDashboard()
    }
}

class SchoolDatabase(context: Context) :
    SQLiteOpenHelper(context, "teacher_school.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL("""
            CREATE TABLE students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                code TEXT,
                class_name TEXT NOT NULL,
                school_year TEXT DEFAULT '1406-1405'
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE attendance (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_name TEXT,
                date TEXT,
                status TEXT,
                school_year TEXT DEFAULT '1406-1405'
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE grades (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_name TEXT,
                grade_type TEXT,
                score REAL,
                school_year TEXT DEFAULT '1406-1405'
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE activities (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT,
                description TEXT,
                date TEXT,
                school_year TEXT DEFAULT '1406-1405'
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE school_years (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                year TEXT UNIQUE
            )
        """.trimIndent())

        db.execSQL(
            "INSERT INTO school_years(year) VALUES('1406-1405')"
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // برای جلوگیری از پاک شدن اطلاعات قبلی،
        // در این نسخه جدول‌ها حذف نمی‌شوند.
    }

    fun addStudent(
        name: String,
        code: String,
        className: String,
        year: String
    ): Boolean {
        val values = android.content.ContentValues().apply {
            put("name", name)
            put("code", code)
            put("class_name", className)
            put("school_year", year)
        }

        return try {
            writableDatabase.insertOrThrow(
                "students",
                null,
                values
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getStudents(year: String): List<String> {
        val result = mutableListOf<String>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT name, code, class_name
            FROM students
            WHERE school_year=?
            ORDER BY name
            """.trimIndent(),
            arrayOf(year)
        )

        cursor.use {
            while (it.moveToNext()) {
                result.add(
                    "${it.getString(0)} | ${it.getString(1) ?: "-"} | ${it.getString(2)}"
                )
            }
        }

        return result
    }

    fun getStudentPairs(year: String): List<Pair<Int, String>> {
        val result = mutableListOf<Pair<Int, String>>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT id, name
            FROM students
            WHERE school_year=?
            ORDER BY name
            """.trimIndent(),
            arrayOf(year)
        )

        cursor.use {
            while (it.moveToNext()) {
                result.add(
                    Pair(it.getInt(0), it.getString(1))
                )
            }
        }

        return result
    }

    fun saveAttendance(
        studentId: Int,
        date: String,
        status: String,
        year: String
    ) {
        val student = readableDatabase.rawQuery(
            "SELECT name FROM students WHERE id=?",
            arrayOf(studentId.toString())
        )

        var name = ""

        student.use {
            if (it.moveToFirst()) name = it.getString(0)
        }

        val values = android.content.ContentValues().apply {
            put("student_name", name)
            put("date", date)
            put("status", status)
            put("school_year", year)
        }

        writableDatabase.insert("attendance", null, values)
    }

    fun getAttendance(year: String, date: String): List<String> {
        val result = mutableListOf<String>()

        val cursor = if (date.isEmpty()) {
            readableDatabase.rawQuery(
                """
                SELECT student_name, date, status
                FROM attendance
                WHERE school_year=?
                ORDER BY date DESC
                """.trimIndent(),
                arrayOf(year)
            )
        } else {
            readableDatabase.rawQuery(
                """
                SELECT student_name, date, status
                FROM attendance
                WHERE school_year=? AND date LIKE ?
                ORDER BY date DESC
                """.trimIndent(),
                arrayOf(year, "%$date%")
            )
        }

        cursor.use {
            while (it.moveToNext()) {
                result.add(
                    "${it.getString(0)} | ${it.getString(1)} | ${it.getString(2)}"
                )
            }
        }

        return result
    }

    fun saveGrade(
        studentId: Int,
        type: String,
        score: Float,
        year: String
    ) {
        val cursor = readableDatabase.rawQuery(
            "SELECT name FROM students WHERE id=?",
            arrayOf(studentId.toString())
        )

        var name = ""

        cursor.use {
            if (it.moveToFirst()) name = it.getString(0)
        }

        val values = android.content.ContentValues().apply {
            put("student_name", name)
            put("grade_type", type)
            put("score", score)
            put("school_year", year)
        }

        writableDatabase.insert("grades", null, values)
    }

    fun getGrades(year: String): List<String> {
        val result = mutableListOf<String>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT student_name, grade_type, score
            FROM grades
            WHERE school_year=?
            ORDER BY student_name
            """.trimIndent(),
            arrayOf(year)
        )

        cursor.use {
            while (it.moveToNext()) {
                result.add(
                    "${it.getString(0)} | ${it.getString(1)} | ${it.getFloat(2)}"
                )
            }
        }

        return result
    }

    fun saveActivity(
        title: String,
        description: String,
        date: String,
        year: String
    ) {
        val values = android.content.ContentValues().apply {
            put("title", title)
            put("description", description)
            put("date", date)
            put("school_year", year)
        }

        writableDatabase.insert("activities", null, values)
    }

    fun getActivities(year: String): List<String> {
        val result = mutableListOf<String>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT title, description, date
            FROM activities
            WHERE school_year=?
            ORDER BY id DESC
            """.trimIndent(),
            arrayOf(year)
        )

        cursor.use {
            while (it.moveToNext()) {
                result.add(
                    "${it.getString(0)} | ${it.getString(2)} | ${it.getString(1)}"
                )
            }
        }

        return result
    }

    fun addYear(year: String) {
        val values = android.content.ContentValues().apply {
            put("year", year)
        }

        writableDatabase.insertWithOnConflict(
            "school_years",
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    fun getYears(): List<String> {
        val result = mutableListOf<String>()

        val cursor = readableDatabase.rawQuery(
            "SELECT year FROM school_years ORDER BY year DESC",
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                result.add(it.getString(0))
            }
        }

        return result
    }
}
