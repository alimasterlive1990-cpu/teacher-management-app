
package com.teacher.management

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var db: SchoolDatabase
    private lateinit var root: LinearLayout
    private var activeYear = "1405-1406"

    private val blue = Color.rgb(25, 75, 135)
    private val darkBlue = Color.rgb(12, 39, 78)
    private val light = Color.rgb(242, 246, 251)
    private val white = Color.WHITE
    private val requestCsv = 501

    private val monthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = SchoolDatabase(this)

        // اصلاح سال قدیمی بدون حذف اطلاعات
        db.correctLegacyYear()
        db.addYear("1405-1406")

        val prefs = getSharedPreferences("teacher", MODE_PRIVATE)
        val savedYear = prefs.getString("active_year", null)

        activeYear = when (savedYear) {
            null, "", "1406-1405" -> "1405-1406"
            else -> savedYear
        }

        prefs.edit().putString("active_year", activeYear).apply()

        showDashboard()
    }

    private fun setup(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(light)
        }

        val scroll = ScrollView(this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 24)
        }

        val header = TextView(this).apply {
            text = title
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(12, 20, 12, 20)
            background = rounded(blue, 18)
        }

        content.addView(header)

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        root.tag = content
    }

    private fun content(): LinearLayout = root.tag as LinearLayout

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }
    }

    private fun gradientBackground(
        first: Int,
        second: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(first, second)
        ).apply {
            cornerRadius = radius.toFloat()
        }
    }

    private fun addButton(text: String, action: () -> Unit) {
        val button = Button(this).apply {
            this.text = text
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            background = gradientBackground(blue, darkBlue, 16)
            isAllCaps = false
            setPadding(12, 12, 12, 12)
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 6, 0, 6)
        content().addView(button, params)
    }

    private fun addText(
        text: String,
        size: Float = 16f,
        color: Int = Color.DKGRAY,
        bold: Boolean = false,
        center: Boolean = false
    ) {
        content().addView(TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            gravity = if (center) Gravity.CENTER else Gravity.RIGHT
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(8, 9, 8, 9)
        })
    }

    private fun addCard(
        title: String,
        description: String,
        color: Int
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            background = rounded(color, 18)
        }

        card.addView(TextView(this).apply {
            text = title
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.RIGHT
        })

        card.addView(TextView(this).apply {
            text = description
            textSize = 13f
            setTextColor(white)
            gravity = Gravity.RIGHT
            setPadding(0, 5, 0, 0)
        })

        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 5, 0, 5)
        content().addView(card, params)
    }

    private fun field(hint: String, value: String = ""): EditText {
        val edit = EditText(this).apply {
            this.hint = hint
            setText(value)
            textSize = 16f
            setSingleLine(true)
            setTextColor(Color.BLACK)
            textDirection = View.TEXT_DIRECTION_RTL
            setPadding(10, 8, 10, 8)
            background = rounded(white, 12)
        }

        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 5, 0, 5)
        content().addView(edit, params)
        return edit
    }

    private fun dateField(
        hint: String,
        initial: String = ""
    ): EditText {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val edit = EditText(this).apply {
            this.hint = hint
            setText(initial)
            textSize = 15f
            setSingleLine(true)
            textDirection = View.TEXT_DIRECTION_LTR
            setTextColor(Color.BLACK)
            background = rounded(white, 12)
        }

        val button = Button(this).apply {
            text = "تقویم"
            textSize = 13f
            isAllCaps = false
            setTextColor(white)
            background = rounded(blue, 12)
            setOnClickListener { showJalaliCalendar(edit) }
        }

        row.addView(edit, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(button, LinearLayout.LayoutParams(-2, -2))

        content().addView(row)
        return edit
    }

    private fun back(action: () -> Unit = { showDashboard() }) {
        addButton("بازگشت به صفحه قبل") { action() }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    // تقویم شمسی
    private fun showJalaliCalendar(target: EditText) {
        val current = normalizeDate(target.text.toString()) ?: todayJalali()
        val parts = current.split("/")

        val selectedYear = parts[0].toInt()
        val selectedMonth = parts[1].toInt()
        val selectedDay = parts[2].toInt()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 12, 18, 12)
        }

        layout.addView(TextView(this).apply {
            text = "انتخاب تاریخ شمسی"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(blue)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(8, 8, 8, 18)
        })

        val yearPicker = NumberPicker(this).apply {
            minValue = 1300
            maxValue = 1500
            value = selectedYear.coerceIn(1300, 1500)
            wrapSelectorWheel = false
        }

        val monthPicker = NumberPicker(this).apply {
            minValue = 1
            maxValue = 12
            value = selectedMonth
            displayedValues = monthNames
            wrapSelectorWheel = false
        }

        val dayPicker = NumberPicker(this).apply {
            minValue = 1
            maxValue = jalaliMonthLength(selectedYear, selectedMonth)
            value = selectedDay.coerceAtMost(maxValue)
            wrapSelectorWheel = false
        }

        fun updateDays() {
            val maxDay = jalaliMonthLength(
                yearPicker.value,
                monthPicker.value
            )

            val oldDay = dayPicker.value
            dayPicker.maxValue = maxDay
            dayPicker.value = oldDay.coerceAtMost(maxDay)
        }

        yearPicker.setOnValueChangedListener { _, _, _ -> updateDays() }
        monthPicker.setOnValueChangedListener { _, _, _ -> updateDays() }

        val pickers = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun addPicker(label: String, picker: NumberPicker) {
            val column = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }

            column.addView(TextView(this@MainActivity).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(Color.DKGRAY)
            })

            column.addView(picker)

            pickers.addView(
                column,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
        }

        addPicker("سال", yearPicker)
        addPicker("ماه", monthPicker)
        addPicker("روز", dayPicker)

        layout.addView(pickers)

        AlertDialog.Builder(this)
            .setView(layout)
            .setPositiveButton("ثبت تاریخ") { _, _ ->
                target.setText(
                    "%04d/%02d/%02d".format(
                        Locale.US,
                        yearPicker.value,
                        monthPicker.value,
                        dayPicker.value
                    )
                )
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun jalaliMonthLength(year: Int, month: Int): Int {
        return when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isJalaliLeap(year)) 30 else 29
            else -> 30
        }
    }

    private fun isJalaliLeap(year: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756,
            818, 1111, 1181, 1210, 1635, 2060,
            2097, 2192, 2262, 2324, 2394, 2456,
            3178
        )

        if (year < breaks.first() || year >= breaks.last()) return false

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

    // صفحه اصلی
    private fun showDashboard() {
        setup("سامانه هوشمند مدارس")

        val c = content()

        val imageId = resources.getIdentifier(
            "school_photo",
            "drawable",
            packageName
        )

        if (imageId != 0) {
            val image = ImageView(this).apply {
                setImageResource(imageId)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }

            c.addView(
                image,
                LinearLayout.LayoutParams(-1, 185)
            )
        }

        val ministry = TextView(this).apply {
            text = "وزارت آموزش و پرورش\nاداره کل آموزش و پرورش استان بوشهر\nاداره آموزش و پرورش شهرستان گناوه"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(darkBlue)
            setPadding(8, 12, 8, 12)
            background = rounded(white, 15)
        }

        c.addView(ministry)

        val title = TextView(this).apply {
            text = "سامانه هوشمند مدیریت مدارس"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(blue)
            setPadding(8, 14, 8, 5)
        }

        c.addView(title)

        addText(
            "ویژه مدارس شهرستان گناوه",
            16f,
            blue,
            true,
            true
        )

        addText(
            "مناسب دبستان، دبیرستان و هنرستان",
            14f,
            Color.DKGRAY,
            false,
            true
        )

        val yearCard = TextView(this).apply {
            text = "سال تحصیلی فعال\n1405-1406"
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(15, 17, 15, 17)
            background = gradientBackground(blue, darkBlue, 20)
        }

        c.addView(
            yearCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(0, 12, 0, 12)
            }
        )

        addText("داشبورد آموزشی", 20f, darkBlue, true, true)

        addButton("مدیریت سال تحصیلی") { yearPage() }
        addButton("مدیریت معلمان") { teacherPage() }
        addButton("کلاس‌ها و دانش‌آموزان") { studentPage() }
        addButton("ورود گروهی دانش‌آموزان از فایل اکسل") { importPage() }
        addButton("حضور و غیاب روزانه") { attendancePage() }
        addButton("سوابق حضور و غیاب") { attendanceHistoryPage() }
        addButton("دفتر نمرات") { gradePage() }
        addButton("فعالیت‌های کلاسی") { activityPage() }
        addButton("ارسال اطلاعات به مدیریت") { sendPage() }

        val memorial = TextView(this).apply {
            text = "به یاد و افتخار دانش‌آموزان شهید میناب\nمدرسه شجره طیبه میناب"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(darkBlue)
            setPadding(12, 16, 12, 16)
            background = rounded(Color.rgb(226, 235, 246), 16)
        }

        c.addView(
            memorial,
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(0, 15, 0, 10)
            }
        )

        val footer = TextView(this).apply {
            text = "مجری طرح: هنرستان آیت‌الله طالقانی شهرستان گناوه\nطراح و توسعه‌دهنده: مهندس علی پورمحمد"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(12, 17, 12, 17)
            background = gradientBackground(darkBlue, blue, 18)
        }

        c.addView(footer)
    }

    private fun yearPage() {
        setup("مدیریت سال تحصیلی")

        addText("سال تحصیلی فعال: $activeYear", 18f, blue, true)

        val years = db.getYears()
        val spinner = Spinner(this)

        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            years
        )

        content().addView(spinner)

        addButton("فعال‌کردن سال انتخاب‌شده") {
            if (spinner.selectedItem != null) {
                activeYear = spinner.selectedItem.toString()

                getSharedPreferences("teacher", MODE_PRIVATE)
                    .edit()
                    .putString("active_year", activeYear)
                    .apply()

                showDashboard()
            }
        }

        addText("ایجاد سال تحصیلی جدید")

        val start = field("سال شروع، مثال 1405", "1405")
        val end = field("سال پایان، مثال 1406", "1406")

        addButton("ایجاد سال تحصیلی جدید") {
            val a = start.text.toString().trim().toIntOrNull()
            val b = end.text.toString().trim().toIntOrNull()

            if (a == null || b == null || b != a + 1) {
                toast("سال را به ترتیب 1405 و 1406 وارد کنید")
            } else {
                val year = "$a-$b"

                db.addYear(year)
                activeYear = year

                getSharedPreferences("teacher", MODE_PRIVATE)
                    .edit()
                    .putString("active_year", year)
                    .apply()

                showDashboard()
            }
        }

        back()
    }

    private fun teacherPage() {
        setup("مشخصات معلم")

        val prefs = getSharedPreferences("teacher", MODE_PRIVATE)

        val name = field(
            "نام و نام خانوادگی معلم",
            prefs.getString("name", "") ?: ""
        )

        val subject = field(
            "نام درس یا رشته",
            prefs.getString("subject", "") ?: ""
        )

        addButton("ذخیره مشخصات") {
            prefs.edit()
                .putString("name", name.text.toString())
                .putString("subject", subject.text.toString())
                .apply()

            toast("مشخصات ذخیره شد")
        }

        back()
    }

    private fun studentPage() {
        setup("کلاس‌ها و دانش‌آموزان")

        addText("سال تحصیلی: $activeYear", 17f, blue, true)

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

            val students = db.getStudents(activeYear)

            if (students.isEmpty()) addText("دانش‌آموزی ثبت نشده است")
            students.forEach { addText(it) }

            back { studentPage() }
        }

        back()
    }

    private fun importPage() {
        setup("ورود گروهی دانش‌آموزان")

        addText("ترتیب ستون‌های فایل:")
        addText("نام و نام خانوادگی، کد دانش‌آموزی، نام کلاس")
        addText("فایل اکسل را با قالب CSV ذخیره کنید.")
        addText("ردیف اول فایل باید عنوان ستون‌ها باشد.")

        addButton("انتخاب فایل CSV") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }

            startActivityForResult(intent, requestCsv)
        }

        back()
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == requestCsv && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            importCsv(uri)
        }
    }

    private fun importCsv(uri: Uri) {
        try {
            val input = contentResolver.openInputStream(uri)
                ?: throw Exception("فایل باز نشد")

            val reader = BufferedReader(
                InputStreamReader(input, Charsets.UTF_8)
            )

            var lineNo = 0
            var inserted = 0
            var duplicates = 0

            reader.useLines { lines ->
                lines.forEach { line ->
                    lineNo++

                    if (lineNo == 1 &&
                        (line.contains("نام") || line.contains("کد"))
                    ) return@forEach

                    val parts = parseCsvLine(line)

                    if (parts.size >= 3 &&
                        parts[0].isNotBlank() &&
                        parts[2].isNotBlank()
                    ) {
                        if (db.addStudent(
                                parts[0].trim(),
                                parts[1].trim(),
                                parts[2].trim(),
                                activeYear
                            )
                        ) {
                            inserted++
                        } else {
                            duplicates++
                        }
                    }
                }
            }

            toast("ثبت شد: $inserted نفر | تکراری یا نامعتبر: $duplicates نفر")

        } catch (e: Exception) {
            toast("خواندن فایل ناموفق بود: ${e.message}")
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0

        while (i < line.length) {
            val c = line[i]

            if (c == '"') {
                if (quoted && i + 1 < line.length && line[i + 1] == '"') {
                    cell.append('"')
                    i++
                } else {
                    quoted = !quoted
                }
            } else if ((c == ',' || c == ';') && !quoted) {
                out.add(cell.toString())
                cell.setLength(0)
            } else {
                cell.append(c)
            }

            i++
        }

        out.add(cell.toString())
        return out
    }

    private fun attendancePage() {
        setup("حضور و غیاب روزانه")

        addText("سال تحصیلی: $activeYear", 17f, blue, true)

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

            content().addView(cls)

            val rows = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            content().addView(rows)

            fun loadRows() {
                rows.removeAllViews()

                db.getStudentsByClass(
                    activeYear,
                    cls.selectedItem.toString()
                ).forEach { student ->

                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }

                    val label = TextView(this).apply {
                        text = student.first
                        textSize = 15f
                        setTextColor(Color.BLACK)
                    }

                    row.addView(
                        label,
                        LinearLayout.LayoutParams(0, -2, 1f)
                    )

                    val status = Spinner(this)

                    status.adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_spinner_dropdown_item,
                        arrayOf("حاضر", "غایب", "تأخیر", "موجه")
                    )

                    row.addView(status)
                    row.tag = Pair(student.second, status)
                    rows.addView(row)
                }
            }

            cls.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onNothingSelected(parent: AdapterView<*>?) {}

                    override fun onItemSelected(
                        parent: AdapterView<*>?,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        loadRows()
                    }
                }

            loadRows()

            addButton("ذخیره حضور و غیاب این تاریخ") {
                val d = normalizeDate(date.text.toString())

                if (d == null) {
                    toast("تاریخ شمسی معتبر وارد کنید")
                } else {
                    for (i in 0 until rows.childCount) {
                        val row = rows.getChildAt(i)
                        val pair = row.tag as? Pair<*, *> ?: continue
                        val status = pair.second as Spinner

                        db.saveAttendance(
                            pair.first.toString(),
                            d,
                            status.selectedItem.toString(),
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
            val value = date.text.toString().trim()
            val normalized = if (value.isBlank()) null else normalizeDate(value)

            if (value.isNotBlank() && normalized == null) {
                toast("تاریخ واردشده معتبر نیست")
                return@addButton
            }

            setup("نتایج حضور و غیاب")

            val results = db.getAttendance(activeYear, normalized)

            if (results.isEmpty()) addText("سابقه‌ای پیدا نشد")
            results.forEach { addText(it) }

            back { attendanceHistoryPage() }
        }

        back()
    }

    private fun gradePage() {
        setup("دفتر نمرات")

        val students = db.getStudentPairs(activeYear)

        if (students.isEmpty()) {
            addText("ابتدا دانش‌آموز ثبت کنید")
        } else {
            val student = Spinner(this)

            student.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                students.map { it.first }
            )

            content().addView(student)

            val types = arrayOf(
                "مستمر",
                "عملی",
                "کتبی",
                "آزمایشی",
                "نوبت اول",
                "نوبت دوم"
            )

            val type = Spinner(this)

            type.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                types
            )

            content().addView(type)

            val score = field("نمره از ۰ تا ۲۰")

            addButton("ذخیره نمره") {
                val value = score.text.toString().toFloatOrNull()

                if (value == null || value < 0 || value > 20) {
                    toast("نمره معتبر وارد کنید")
                } else {
                    db.saveGrade(
                        students[student.selectedItemPosition].second,
                        type.selectedItem.toString(),
                        value,
                        activeYear
                    )

                    toast("نمره ذخیره شد")
                    score.text.clear()
                }
            }

            addButton("مشاهده نمرات") {
                setup("نمرات سال تحصیلی $activeYear")

                val grades = db.getGrades(activeYear)

                if (grades.isEmpty()) addText("نمره‌ای ثبت نشده است")
                grades.forEach { addText(it) }

                back { gradePage() }
            }
        }

        back()
    }

    private fun activityPage() {
        setup("فعالیت‌های کلاسی")

        val title = field("عنوان فعالیت یا تکلیف")
        val description = field("توضیحات فعالیت")

        val date = dateField(
            "تاریخ شمسی",
            todayJalali()
        )

        addButton("ثبت فعالیت") {
            val d = normalizeDate(date.text.toString())

            if (title.text.isBlank()) {
                toast("عنوان فعالیت را وارد کنید")
            } else if (d == null) {
                toast("تاریخ شمسی را درست وارد کنید")
            } else {
                db.saveActivity(
                    title.text.toString(),
                    description.text.toString(),
                    d,
                    activeYear
                )

                toast("فعالیت ثبت شد")
                title.text.clear()
                description.text.clear()
            }
        }

        addButton("مشاهده فعالیت‌های ثبت‌شده") {
            setup("فعالیت‌های $activeYear")

            val activities = db.getActivities(activeYear)

            if (activities.isEmpty()) {
                addText("فعالیتی ثبت نشده است")
            }

            activities.forEach { addText(it) }

            back { activityPage() }
        }

        back()
    }

    private fun sendPage() {
        setup("ارسال اطلاعات به مدیریت")

        addText("اطلاعات فعلاً در حافظه گوشی ذخیره می‌شوند.")
        addText("برای ارسال زنده اطلاعات به مدیریت، سرور و نسخه مدیریت باید جداگانه راه‌اندازی شوند.")

        back()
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

        if (y !in 1300..1500 || m !in 1..12) return null
        if (d !in 1..jalaliMonthLength(y, m)) return null

        return "%04d/%02d/%02d".format(Locale.US, y, m, d)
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

        var gDayNo = 365 * gy +
            (gy + 3) / 4 -
            (gy + 99) / 100 +
            (gy + 399) / 400

        for (i in 0 until gm0) {
            gDayNo += gdm[i]
        }

        gDayNo += gd0

        var jDayNo = gDayNo - 79
        val jNp = jDayNo / 12053
        jDayNo %= 12053

        var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
        jDayNo %= 1461

        if (jDayNo >= 366) {
            jy += (jDayNo - 1) / 365
            jDayNo = (jDayNo - 1) % 365
        }

        val jm: Int
        val jd: Int

        if (jDayNo < 186) {
            jm = 1 + jDayNo / 31
            jd = 1 + jDayNo % 31
        } else {
            jm = 7 + (jDayNo - 186) / 30
            jd = 1 + (jDayNo - 186) % 30
        }

        return intArrayOf(jy, jm, jd)
    }

    private fun isGregorianLeap(year: Int): Boolean {
        return year % 4 == 0 &&
            (year % 100 != 0 || year % 400 == 0)
    }

    override fun onBackPressed() {
        showDashboard()
    }
}

// پایگاه داده
class SchoolDatabase(context: Context) :
    SQLiteOpenHelper(context, "teacher_school.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                code TEXT,
                class_name TEXT NOT NULL,
                school_year TEXT NOT NULL,
                UNIQUE(code, school_year)
            )"""
        )

        db.execSQL(
            """CREATE TABLE attendance (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER,
                student_name TEXT,
                date TEXT,
                status TEXT,
                school_year TEXT
            )"""
        )

        db.execSQL(
            """CREATE TABLE grades (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER,
                student_name TEXT,
                grade_type TEXT,
                score REAL,
                school_year TEXT
            )"""
        )

        db.execSQL(
            """CREATE TABLE activities (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT,
                description TEXT,
                date TEXT,
                school_year TEXT
            )"""
        )

        db.execSQL("CREATE TABLE school_years (year TEXT PRIMARY KEY)")
        db.execSQL("INSERT INTO school_years(year) VALUES('1405-1406')")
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
                "CREATE TABLE IF NOT EXISTS school_years (year TEXT PRIMARY KEY)"
            )
            db.execSQL(
                "INSERT OR IGNORE INTO school_years(year) VALUES('1405-1406')"
            )
        }
    }

    // انتقال سال اشتباه قبلی به سال صحیح، بدون حذف ردیف‌ها
    fun correctLegacyYear() {
        val database = writableDatabase

        database.beginTransaction()

        try {
            database.execSQL(
                "UPDATE students SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )
            database.execSQL(
                "UPDATE attendance SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )
            database.execSQL(
                "UPDATE grades SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )
            database.execSQL(
                "UPDATE activities SET school_year='1405-1406' WHERE school_year='1406-1405'"
            )
            database.execSQL(
                "DELETE FROM school_years WHERE year='1406-1405'"
            )

            database.execSQL(
                "INSERT OR IGNORE INTO school_years(year) VALUES('1405-1406')"
            )

            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    fun addYear(year: String) {
        writableDatabase.execSQL(
            "INSERT OR IGNORE INTO school_years(year) VALUES(?)",
            arrayOf(year)
        )
    }

    fun getYears(): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT year FROM school_years",
            null
        ).use {
            while (it.moveToNext()) out.add(it.getString(0))
        }

        if (!out.contains("1405-1406")) out.add("1405-1406")

        return out.sorted()
    }

    fun addStudent(
        name: String,
        code: String,
        cls: String,
        year: String
    ): Boolean {
        val values = ContentValues().apply {
            put("name", name)
            put("code", code.ifBlank { null })
            put("class_name", cls)
            put("school_year", year)
        }

        return try {
            writableDatabase.insertOrThrow(
                "students",
                null,
                values
            ) > 0
        } catch (_: Exception) {
            false
        }
    }

    fun getStudents(year: String): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            """SELECT name, code, class_name
               FROM students
               WHERE school_year=?
               ORDER BY class_name,name""",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                out.add(
                    "${it.getString(0)} | ${it.getString(1) ?: "-"} | ${it.getString(2)}"
                )
            }
        }

        return out
    }

    fun getStudentPairs(year: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()

        readableDatabase.rawQuery(
            "SELECT name,id FROM students WHERE school_year=? ORDER BY name",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                out.add(it.getString(0) to it.getString(1))
            }
        }

        return out
    }

    fun getClasses(year: String): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT DISTINCT class_name FROM students WHERE school_year=? ORDER BY class_name",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) out.add(it.getString(0))
        }

        return out
    }

    fun getStudentsByClass(
        year: String,
        cls: String
    ): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()

        readableDatabase.rawQuery(
            """SELECT name,id FROM students
               WHERE school_year=? AND class_name=?
               ORDER BY name""",
            arrayOf(year, cls)
        ).use {
            while (it.moveToNext()) {
                out.add(it.getString(0) to it.getString(1))
            }
        }

        return out
    }

    fun saveAttendance(
        studentId: String,
        date: String,
        status: String,
        year: String
    ) {
        val name = readableDatabase.rawQuery(
            "SELECT name FROM students WHERE id=?",
            arrayOf(studentId)
        ).use {
            if (it.moveToFirst()) it.getString(0) else ""
        }

        val values = ContentValues().apply {
            put("student_id", studentId.toLong())
            put("student_name", name)
            put("date", date)
            put("status", status)
            put("school_year", year)
        }

        writableDatabase.insert("attendance", null, values)
    }

    fun getAttendance(year: String, date: String?): List<String> {
        val out = mutableListOf<String>()

        val sql = if (date == null) {
            """SELECT date,student_name,status
               FROM attendance
               WHERE school_year=?
               ORDER BY date DESC,student_name"""
        } else {
            """SELECT date,student_name,status
               FROM attendance
               WHERE school_year=? AND date=?
               ORDER BY student_name"""
        }

        val args = if (date == null) arrayOf(year) else arrayOf(year, date)

        readableDatabase.rawQuery(sql, args).use {
            while (it.moveToNext()) {
                out.add(
                    "${it.getString(0)} | ${it.getString(1)} | ${it.getString(2)}"
                )
            }
        }

        return out
    }

    fun saveGrade(
        studentId: String,
        type: String,
        score: Float,
        year: String
    ) {
        val name = readableDatabase.rawQuery(
            "SELECT name FROM students WHERE id=?",
            arrayOf(studentId)
        ).use {
            if (it.moveToFirst()) it.getString(0) else ""
        }

        val values = ContentValues().apply {
            put("student_id", studentId.toLong())
            put("student_name", name)
            put("grade_type", type)
            put("score", score)
            put("school_year", year)
        }

        writableDatabase.insert("grades", null, values)
    }

    fun getGrades(year: String): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            """SELECT student_name,grade_type,score
               FROM grades
               WHERE school_year=?
               ORDER BY student_name""",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                out.add(
                    "${it.getString(0)} | ${it.getString(1)} | ${it.getString(2)}"
                )
            }
        }

        return out
    }

    fun saveActivity(
        title: String,
        description: String,
        date: String,
        year: String
    ) {
        val values = ContentValues().apply {
            put("title", title)
            put("description", description)
            put("date", date)
            put("school_year", year)
        }

        writableDatabase.insert("activities", null, values)
    }

    fun getActivities(year: String): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            """SELECT date,title,description
               FROM activities
               WHERE school_year=?
               ORDER BY id DESC""",
            arrayOf(year)
        ).use {
            while (it.moveToNext()) {
                out.add(
                    "${it.getString(0)}\n${it.getString(1)}\n${it.getString(2)}"
                )
            }
        }

        return out
    }
}
