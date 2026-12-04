package com.teacher.management

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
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
    private val light = Color.rgb(242, 246, 251)
    private val requestCsv = 501

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = SchoolDatabase(this)
        activeYear = getSharedPreferences("teacher", MODE_PRIVATE)
            .getString("active_year", "1405-1406") ?: "1405-1406"
        showDashboard()
    }

    private fun setup(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(light)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 18)
        }

        val header = TextView(this).apply {
            text = title
            textSize = 21f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(blue)
            setPadding(12, 18, 12, 18)
        }

        content.addView(header)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        root.tag = content
    }

    private fun content(): LinearLayout = root.tag as LinearLayout

    private fun addButton(text: String, action: () -> Unit) {
        val b = Button(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(blue)
            setOnClickListener { action() }
        }
        content().addView(b, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addText(text: String, size: Float = 16f) {
        content().addView(TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(Color.DKGRAY)
            setPadding(8, 10, 8, 10)
        })
    }

    private fun field(hint: String, value: String = ""): EditText {
        val e = EditText(this).apply {
            this.hint = hint
            setText(value)
            textSize = 16f
        }
        content().addView(e)
        return e
    }

    private fun back(action: () -> Unit = { showDashboard() }) {
        addButton("بازگشت") { action() }
    }

    private fun showDashboard() {
        setup("سیستم هوشمند مدیریت امور معلم")
        addText("هنرستان آیت‌الله طالقانی بندر گناوه", 18f)
        addText("پنل اختصاصی معلم")
        addText("سال تحصیلی فعال: $activeYear")

        addButton("انتخاب و مدیریت سال تحصیلی") { yearPage() }
        addButton("مشخصات معلم") { teacherPage() }
        addButton("کلاس‌ها و دانش‌آموزان") { studentPage() }
        addButton("ورود گروهی دانش‌آموزان از Excel (CSV)") { importPage() }
        addButton("حضور و غیاب روزانه") { attendancePage() }
        addButton("مشاهده سوابق حضور و غیاب") { attendanceHistoryPage() }
        addButton("دفتر نمرات") { gradePage() }
        addButton("ثبت و مشاهده فعالیت‌های کلاسی") { activityPage() }
        addButton("ارسال اطلاعات به مدیریت") { sendPage() }

        addText("سازنده و توسعه‌دهنده اپلیکیشن", 13f)
        addText("مهندس علی پورمحمد", 17f)
    }

    private fun yearPage() {
        setup("مدیریت سال تحصیلی")
        addText("سال تحصیلی فعال: $activeYear")

        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            db.getYears()
        )
        content().addView(spinner)

        addButton("فعال‌کردن سال انتخاب‌شده") {
            activeYear = spinner.selectedItem.toString()
            getSharedPreferences("teacher", MODE_PRIVATE).edit()
                .putString("active_year", activeYear).apply()
            showDashboard()
        }

        val start = field("سال شروع، مثال 1406", "1406")
        val end = field("سال پایان، مثال 1407", "1407")

        addButton("ایجاد سال تحصیلی جدید") {
            val a = start.text.toString().trim()
            val b = end.text.toString().trim()

            if (a.toIntOrNull() == null || b.toIntOrNull() == null ||
                b.toInt() != a.toInt() + 1
            ) {
                toast("سال‌ها را درست وارد کنید؛ مانند 1406 و 1407")
            } else {
                val y = "$a-$b"
                db.addYear(y)
                activeYear = y
                getSharedPreferences("teacher", MODE_PRIVATE).edit()
                    .putString("active_year", y).apply()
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

        val cls = field("نام کلاس")
        val name = field("نام و نام خانوادگی دانش‌آموز")
        val code = field("کد دانش‌آموزی")

        addButton("ثبت دانش‌آموز") {
            if (name.text.isBlank() || cls.text.isBlank()) {
                toast("نام و کلاس را وارد کنید")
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
                toast("این کد دانش‌آموزی در این سال تکراری است")
            }
        }

        addButton("مشاهده فهرست دانش‌آموزان این سال") {
            setup("فهرست دانش‌آموزان $activeYear")
            val list = db.getStudents(activeYear)

            if (list.isEmpty()) addText("دانش‌آموزی ثبت نشده است")
            list.forEach { addText(it) }

            back { studentPage() }
        }

        back()
    }

    private fun importPage() {
        setup("ورود گروهی دانش‌آموزان")

        addText("ستون‌های فایل اکسل باید به این ترتیب باشند:")
        addText("نام و نام خانوادگی، کد دانش‌آموزی، نام کلاس")
        addText("فایل را از Excel با فرمت CSV ذخیره کنید.")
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
                        if (
                            db.addStudent(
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
        addText("سال تحصیلی: $activeYear")

        val date = field(
            "تاریخ شمسی (مثال 1405/09/13)",
            todayJalali()
        )

        val classNames = db.getClasses(activeYear)

        if (classNames.isEmpty()) {
            addText("ابتدا دانش‌آموزان این سال را ثبت کنید")
        } else {
            val cls = Spinner(this)
            cls.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                classNames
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
                    }

                    val label = TextView(this).apply {
                        text = student.first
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
                    override fun onNothingSelected(
                        parent: AdapterView<*>?
                    ) {}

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
                    toast("تاریخ را به شکل 1405/09/13 وارد کنید")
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

        val date = field("تاریخ شمسی (خالی = همه تاریخ‌ها)")

        addButton("نمایش سوابق") {
            setup("نتایج حضور و غیاب")

            val d = date.text.toString().trim()

            db.getAttendance(
                activeYear,
                if (d.isBlank()) null else normalizeDate(d)
            ).forEach { addText(it) }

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
                val v = score.text.toString().toFloatOrNull()

                if (v == null || v < 0 || v > 20) {
                    toast("نمره معتبر وارد کنید")
                } else {
                    db.saveGrade(
                        students[student.selectedItemPosition].second,
                        type.selectedItem.toString(),
                        v,
                        activeYear
                    )
                    toast("نمره ذخیره شد")
                    score.text.clear()
                }
            }

            addButton("مشاهده نمرات") {
                setup("نمرات $activeYear")
                db.getGrades(activeYear).forEach { addText(it) }
                back { gradePage() }
            }
        }

        back()
    }

    private fun activityPage() {
        setup("فعالیت‌های کلاسی")

        val title = field("عنوان فعالیت یا تکلیف")
        val description = field("توضیحات فعالیت")
        val date = field(
            "تاریخ شمسی (مثال 1405/09/13)",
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
        addText("ارتباط واقعی و ارسال زنده به نسخه مدیریت هنوز پیاده‌سازی نشده است.")
        back()
    }

    private fun todayJalali(): String {
        val c = Calendar.getInstance()

        val g = intArrayOf(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )

        val j = gregorianToJalali(g[0], g[1], g[2])

        return "%04d/%02d/%02d".format(
            Locale.US,
            j[0],
            j[1],
            j[2]
        )
    }

    private fun normalizeDate(value: String): String? {
        val p = value.trim().replace('-', '/').split('/')

        if (p.size != 3) return null

        val y = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        val d = p[2].toIntOrNull() ?: return null

        if (y < 1300 || y > 1500 || m !in 1..12 || d !in 1..31) {
            return null
        }

        return "%04d/%02d/%02d".format(Locale.US, y, m, d)
    }

    private fun gregorianToJalali(
        gy0: Int,
        gm: Int,
        gd: Int
    ): IntArray {
        val gdm = intArrayOf(
            0, 31,
            if (isLeap(gy0)) 29 else 28,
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
            jm = 1 + (jDayNo / 31)
            jd = 1 + (jDayNo % 31)
        } else {
            jm = 7 + ((jDayNo - 186) / 30)
            jd = 1 + ((jDayNo - 186) % 30)
        }

        return intArrayOf(jy, jm, jd)
    }

    private fun isLeap(y: Int): Boolean {
        return y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onBackPressed() {
        showDashboard()
    }
}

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

        db.execSQL(
            "CREATE TABLE school_years (year TEXT PRIMARY KEY)"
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
                "CREATE TABLE IF NOT EXISTS school_years (year TEXT PRIMARY KEY)"
            )

            db.execSQL(
                "INSERT OR IGNORE INTO school_years(year) VALUES('1405-1406')"
            )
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
            "SELECT year FROM school_years ORDER BY year DESC",
            null
        ).use {
            while (it.moveToNext()) {
                out.add(it.getString(0))
            }
        }

        if (out.isEmpty()) out.add("1405-1406")
        return out
    }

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
            writableDatabase.insertOrThrow("students", null, v) > 0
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
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    "${c.getString(0)} | ${c.getString(1) ?: "-"} | ${c.getString(2)}"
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
        ).use { c ->
            while (c.moveToNext()) {
                out.add(c.getString(0) to c.getString(1))
            }
        }

        return out
    }

    fun getClasses(year: String): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT DISTINCT class_name FROM students WHERE school_year=? ORDER BY class_name",
            arrayOf(year)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(c.getString(0))
            }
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
        ).use { c ->
            while (c.moveToNext()) {
                out.add(c.getString(0) to c.getString(1))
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

        val v = ContentValues().apply {
            put("student_id", studentId.toLong())
            put("student_name", name)
            put("date", date)
            put("status", status)
            put("school_year", year)
        }

        writableDatabase.insert("attendance", null, v)
    }

    fun getAttendance(
        year: String,
        date: String?
    ): List<String> {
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

        val args = if (date == null) {
            arrayOf(year)
        } else {
            arrayOf(year, date)
        }

        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out.add(
                    "${c.getString(0)} | ${c.getString(1)} | ${c.getString(2)}"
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

        val v = ContentValues().apply {
            put("student_id", studentId.toLong())
            put("student_name", name)
            put("grade_type", type)
            put("score", score)
            put("school_year", year)
        }

        writableDatabase.insert("grades", null, v)
    }

    fun getGrades(year: String): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            """SELECT student_name,grade_type,score
               FROM grades
               WHERE school_year=?
               ORDER BY student_name""",
            arrayOf(year)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    "${c.getString(0)} | ${c.getString(1)} | ${c.getString(2)}"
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
        val v = ContentValues().apply {
            put("title", title)
            put("description", description)
            put("date", date)
            put("school_year", year)
        }

        writableDatabase.insert("activities", null, v)
    }

    fun getActivities(year: String): List<String> {
        val out = mutableListOf<String>()

        readableDatabase.rawQuery(
            """SELECT date,title,description
               FROM activities
               WHERE school_year=?
               ORDER BY id DESC""",
            arrayOf(year)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    "${c.getString(0)}\n${c.getString(1)}\n${c.getString(2)}"
                )
            }
        }

        return out
    }
}
