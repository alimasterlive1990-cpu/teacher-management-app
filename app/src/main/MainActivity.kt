
package com.teacher.management

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MainActivity : Activity() {

    private lateinit var db: SchoolDatabase
    private lateinit var root: LinearLayout

    private val blue = Color.rgb(25, 75, 135)
    private val light = Color.rgb(242, 246, 251)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = SchoolDatabase(this)
        showDashboard()
    }

    private fun setup(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(light)
        }

        val header = TextView(this).apply {
            text = title
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(blue)
            setPadding(12, 20, 12, 20)
        }

        root.addView(header)
        setContentView(root)
    }

    private fun addButton(text: String, action: () -> Unit) {
        val button = Button(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(blue)
            setOnClickListener { action() }
        }
        root.addView(
            button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun addText(text: String, size: Float = 16f) {
        val view = TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(Color.DKGRAY)
            setPadding(8, 12, 8, 12)
        }
        root.addView(view)
    }

    private fun showDashboard() {
        setup("سیستم هوشمند مدیریت امور معلم")

        addText("هنرستان آیت‌الله طالقانی بندر گناوه", 18f)
        addText("پنل اختصاصی معلم")
        addText("سال تحصیلی: ۱۴۰۵ - ۱۴۰۶")

        addButton("👨‍🏫 مشخصات معلم") { teacherPage() }
        addButton("🏫 کلاس‌ها و دانش‌آموزان") { studentPage() }
        addButton("📋 حضور و غیاب روزانه") { attendancePage() }
        addButton("📝 دفتر نمرات") { gradePage() }
        addButton("📚 فعالیت‌های کلاسی") { activityPage() }
        addButton("📤 ارسال اطلاعات به مدیریت") { sendPage() }
    }

    private fun teacherPage() {
        setup("مشخصات معلم")

        val name = EditText(this)
        name.hint = "نام و نام خانوادگی معلم"
        root.addView(name)

        val subject = EditText(this)
        subject.hint = "نام درس یا رشته"
        root.addView(subject)

        addButton("ذخیره مشخصات") {
            val p = getSharedPreferences("teacher", MODE_PRIVATE)
            p.edit()
                .putString("name", name.text.toString())
                .putString("subject", subject.text.toString())
                .apply()
            Toast.makeText(this, "مشخصات ذخیره شد", Toast.LENGTH_SHORT).show()
        }

        val p = getSharedPreferences("teacher", MODE_PRIVATE)
        name.setText(p.getString("name", ""))
        subject.setText(p.getString("subject", ""))

        addButton("بازگشت") { showDashboard() }
    }

    private fun studentPage() {
        setup("کلاس‌ها و دانش‌آموزان")

        val className = EditText(this)
        className.hint = "نام کلاس، مثال: یازدهم شبکه"
        root.addView(className)

        val studentName = EditText(this)
        studentName.hint = "نام و نام خانوادگی دانش‌آموز"
        root.addView(studentName)

        val studentCode = EditText(this)
        studentCode.hint = "کد دانش‌آموزی"
        root.addView(studentCode)

        addButton("ثبت دانش‌آموز") {
            val name = studentName.text.toString().trim()
            val cls = className.text.toString().trim()
            val code = studentCode.text.toString().trim()

            if (name.isEmpty() || cls.isEmpty()) {
                Toast.makeText(this, "نام دانش‌آموز و کلاس را وارد کنید", Toast.LENGTH_SHORT).show()
            } else {
                val result = db.addStudent(name, code, cls)
                if (result) {
                    Toast.makeText(this, "دانش‌آموز ثبت شد", Toast.LENGTH_SHORT).show()
                    studentName.text.clear()
                    studentCode.text.clear()
                } else {
                    Toast.makeText(this, "این کد دانش‌آموزی قبلاً ثبت شده است", Toast.LENGTH_SHORT).show()
                }
            }
        }

        addButton("مشاهده فهرست دانش‌آموزان") {
            setup("فهرست دانش‌آموزان")
            val list = db.getStudents()
            if (list.isEmpty()) addText("هنوز دانش‌آموزی ثبت نشده است")
            list.forEach { addText(it) }
            addButton("بازگشت") { studentPage() }
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun attendancePage() {
        setup("حضور و غیاب روزانه")

        val students = db.getStudentNames()

        if (students.isEmpty()) {
            addText("ابتدا دانش‌آموزان را ثبت کنید")
        } else {
            students.forEach { student ->
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL

                val name = TextView(this)
                name.text = student
                name.textSize = 15f
                name.setTextColor(Color.BLACK)
                row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))

                val status = Spinner(this)
                val options = arrayOf("حاضر", "غایب", "تأخیر", "موجه")
                status.adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    options
                )
                row.addView(status)

                row.tag = Pair(student, status)
                root.addView(row)
            }

            addButton("ذخیره حضور و غیاب") {
                val today = java.text.SimpleDateFormat(
                    "yyyy-MM-dd",
                    java.util.Locale.US
                ).format(java.util.Date())

                for (i in 1 until root.childCount) {
                    val view = root.getChildAt(i)
                    if (view.tag is Pair<*, *>) {
                        val pair = view.tag as Pair<String, Spinner>
                        db.saveAttendance(pair.first, today, pair.second.selectedItem.toString())
                    }
                }

                Toast.makeText(this, "حضور و غیاب ذخیره شد", Toast.LENGTH_SHORT).show()
            }
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun gradePage() {
        setup("دفتر نمرات")

        val students = db.getStudentNames()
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
        root.addView(type)

        if (students.isEmpty()) {
            addText("ابتدا دانش‌آموزان را ثبت کنید")
        } else {
            val student = Spinner(this)
            student.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                students
            )
            root.addView(student)

            val score = EditText(this)
            score.hint = "نمره از ۰ تا ۲۰"
            score.inputType = 8194
            root.addView(score)

            addButton("ذخیره نمره") {
                val value = score.text.toString().toFloatOrNull()
                if (value == null || value < 0 || value > 20) {
                    Toast.makeText(this, "نمره معتبر وارد کنید", Toast.LENGTH_SHORT).show()
                } else {
                    db.saveGrade(
                        student.selectedItem.toString(),
                        type.selectedItem.toString(),
                        value
                    )
                    Toast.makeText(this, "نمره ذخیره شد", Toast.LENGTH_SHORT).show()
                    score.text.clear()
                }
            }
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun activityPage() {
        setup("فعالیت‌های کلاسی")

        val title = EditText(this)
        title.hint = "عنوان فعالیت یا تکلیف"
        root.addView(title)

        val description = EditText(this)
        description.hint = "توضیحات فعالیت"
        root.addView(description)

        addButton("ثبت فعالیت") {
            if (title.text.toString().trim().isEmpty()) {
                Toast.makeText(this, "عنوان فعالیت را وارد کنید", Toast.LENGTH_SHORT).show()
            } else {
                db.saveActivity(title.text.toString(), description.text.toString())
                Toast.makeText(this, "فعالیت ثبت شد", Toast.LENGTH_SHORT).show()
                title.text.clear()
                description.text.clear()
            }
        }

        addButton("بازگشت") { showDashboard() }
    }

    private fun sendPage() {
        setup("ارسال اطلاعات به مدیریت")
        addText("اطلاعات فعلاً در حافظه گوشی ذخیره می‌شوند.")
        addText("برای ارسال واقعی به مدیریت، در مرحله بعد ارتباط اینترنتی و سرور امن اضافه می‌کنیم.")
        addButton("بازگشت") { showDashboard() }
    }

    override fun onBackPressed() {
        showDashboard()
    }
}

class SchoolDatabase(context: Context) :
    SQLiteOpenHelper(context, "teacher_school.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                code TEXT UNIQUE,
                class_name TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE attendance (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_name TEXT,
                date TEXT,
                status TEXT
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE grades (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_name TEXT,
                grade_type TEXT,
                score REAL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE activities (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT,
                description TEXT
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun addStudent(name: String, code: String, className: String): Boolean {
        val values = android.content.ContentValues().apply {
            put("name", name)
            put("code", if (code.isBlank()) null else code)
            put("class_name", className)
        }

        return try {
            writableDatabase.insertOrThrow("students", null, values)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getStudents(): List<String> {
        val result = mutableListOf<String>()
        val cursor = readableDatabase.rawQuery(
            "SELECT name, code, class_name FROM students ORDER BY name",
            null
        )
        cursor.use {
            while (it.moveToNext()) {
                result.add("${it.getString(0)} | ${it.getString(1) ?: "-"} | ${it.getString(2)}")
            }
        }
        return result
    }

    fun getStudentNames(): List<String> {
        val result = mutableListOf<String>()
        val cursor = readableDatabase.rawQuery(
            "SELECT name FROM students ORDER BY name",
            null
        )
        cursor.use {
            while (it.moveToNext()) result.add(it.getString(0))
        }
        return result
    }

    fun saveAttendance(name: String, date: String, status: String) {
        val values = android.content.ContentValues().apply {
            put("student_name", name)
            put("date", date)
            put("status", status)
        }
        writableDatabase.insert("attendance", null, values)
    }

    fun saveGrade(name: String, type: String, score: Float) {
        val values = android.content.ContentValues().apply {
            put("student_name", name)
            put("grade_type", type)
            put("score", score)
        }
        writableDatabase.insert("grades", null, values)
    }

    fun saveActivity(title: String, description: String) {
        val values = android.content.ContentValues().apply {
            put("title", title)
            put("description", description)
        }
        writableDatabase.insert("activities", null, values)
    }
}
