
package com.teacher.management

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

object FirebaseSchool {

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    data class SchoolResult(
        val schoolId: String,
        val uid: String
    )

    fun registerSchool(
        context: Context,
        schoolName: String,
        province: String,
        county: String,
        schoolType: String,
        gender: String,
        callback: (Boolean, SchoolResult?, String) -> Unit
    ) {

        if (schoolName.isBlank() ||
            province.isBlank() ||
            county.isBlank()
        ) {
            callback(false, null, "اطلاعات مدرسه کامل نیست")
            return
        }

        fun createSchool() {
            val user = auth.currentUser

            if (user == null) {
                callback(false, null, "احراز هویت انجام نشد")
                return
            }

            val uid = user.uid
            val schoolRef = db.collection("schools").document()
            val schoolId = schoolRef.id

            val schoolData = hashMapOf<String, Any>(
                "schoolId" to schoolId,
                "name" to schoolName.trim(),
                "province" to province.trim(),
                "county" to county.trim(),
                "type" to schoolType,
                "gender" to gender,
                "ownerUid" to uid,
                "createdAt" to System.currentTimeMillis()
            )

            schoolRef.set(schoolData)
                .addOnSuccessListener {

                    val userData = hashMapOf<String, Any>(
                        "uid" to uid,
                        "schoolId" to schoolId,
                        "role" to "admin",
                        "approved" to true,
                        "createdAt" to System.currentTimeMillis()
                    )

                    db.collection("users")
                        .document(uid)
                        .set(userData)
                        .addOnSuccessListener {

                            context.getSharedPreferences(
                                "teacher_cloud",
                                Context.MODE_PRIVATE
                            ).edit()
                                .putString("schoolId", schoolId)
                                .putString("uid", uid)
                                .putBoolean("cloudRegistered", true)
                                .apply()

                            callback(
                                true,
                                SchoolResult(schoolId, uid),
                                "مدرسه با موفقیت ثبت شد"
                            )
                        }
                        .addOnFailureListener {
                            callback(
                                false,
                                null,
                                "ثبت حساب مدیر ناموفق بود: ${it.message}"
                            )
                        }
                }
                .addOnFailureListener {
                    callback(
                        false,
                        null,
                        "ثبت مدرسه ناموفق بود: ${it.message}"
                    )
                }
        }

        if (auth.currentUser != null) {
            createSchool()
        } else {
            auth.signInAnonymously()
                .addOnSuccessListener {
                    createSchool()
                }
                .addOnFailureListener {
                    callback(
                        false,
                        null,
                        "اتصال به Firebase ناموفق بود: ${it.message}"
                    )
                }
        }
    }

    fun getSchoolId(context: Context): String? {
        return context.getSharedPreferences(
            "teacher_cloud",
            Context.MODE_PRIVATE
        ).getString("schoolId", null)
    }

    fun isRegistered(context: Context): Boolean {
        return context.getSharedPreferences(
            "teacher_cloud",
            Context.MODE_PRIVATE
        ).getBoolean("cloudRegistered", false)
    }

    fun saveData(
        context: Context,
        collection: String,
        documentId: String,
        data: Map<String, Any>,
        callback: (Boolean, String) -> Unit
    ) {
        val schoolId = getSchoolId(context)

        if (schoolId.isNullOrBlank()) {
            callback(false, "شناسه مدرسه پیدا نشد")
            return
        }

        db.collection("schools")
            .document(schoolId)
            .collection(collection)
            .document(documentId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                callback(true, "اطلاعات ذخیره شد")
            }
            .addOnFailureListener {
                callback(
                    false,
                    it.message ?: "خطا در ذخیره اطلاعات"
                )
            }
    }

    fun readData(
        context: Context,
        collection: String,
        callback: (Boolean, List<Map<String, Any>>, String) -> Unit
    ) {
        val schoolId = getSchoolId(context)

        if (schoolId.isNullOrBlank()) {
            callback(false, emptyList(), "شناسه مدرسه پیدا نشد")
            return
        }

        db.collection("schools")
            .document(schoolId)
            .collection(collection)
            .get()
            .addOnSuccessListener { snapshot ->
                val result = snapshot.documents.mapNotNull {
                    it.data
                }

                callback(true, result, "دریافت اطلاعات انجام شد")
            }
            .addOnFailureListener {
                callback(
                    false,
                    emptyList(),
                    it.message ?: "خطا در دریافت اطلاعات"
                )
            }
    }
}
