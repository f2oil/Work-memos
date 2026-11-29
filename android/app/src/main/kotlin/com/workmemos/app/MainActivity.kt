package com.workmemos.app

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("WorkMemosData", Context.MODE_PRIVATE)

        // ربط عناصر الواجهة
        val etDailyRate = findViewById<EditText>(R.id.etDailyRate)
        val etStandardHours = findViewById<EditText>(R.id.etStandardHours)
        val etDailyExpense = findViewById<EditText>(R.id.etDailyExpense)
        val btnCheckIn = findViewById<Button>(R.id.btnCheckIn)
        val btnCheckOut = findViewById<Button>(R.id.btnCheckOut)
        val tvAttendanceStatus = findViewById<TextView>(R.id.tvAttendanceStatus)
        val etAdvanceInput = findViewById<EditText>(R.id.etAdvanceInput)
        val btnAddAdvance = findViewById<Button>(R.id.btnAddAdvance)
        val btnCalculate = findViewById<Button>(R.id.btnCalculate)
        val tvSummary = findViewById<TextView>(R.id.tvSummary)
        val btnResetMonth = findViewById<Button>(R.id.btnResetMonth)

        // استرجاع البيانات المحفوظة مسبقاً
        etDailyRate.setText(prefs.getFloat("dailyRate", 0f).let { if (it > 0) it.toString() else "" })
        etStandardHours.setText(prefs.getFloat("standardHours", 8f).toString())
        etDailyExpense.setText(prefs.getFloat("dailyExpense", 0f).let { if (it > 0) it.toString() else "" })

        var totalWorkDays = prefs.getInt("totalWorkDays", 0)
        var totalWorkedHours = prefs.getFloat("totalWorkedHours", 0f)
        var totalOvertimeHours = prefs.getFloat("totalOvertimeHours", 0f)
        var totalAdvances = prefs.getFloat("totalAdvances", 0f)
        var checkInTimeMillis = prefs.getLong("checkInTime", 0L)

        // دالة تحديث التقرير المالي
        fun updateReport() {
            val dailyRate = etDailyRate.text.toString().toFloatOrNull() ?: 0f
            val standardHours = etStandardHours.text.toString().toFloatOrNull() ?: 8f
            val dailyExpense = etDailyExpense.text.toString().toFloatOrNull() ?: 0f

            // حفظ الإعدادات
            prefs.edit()
                .putFloat("dailyRate", dailyRate)
                .putFloat("standardHours", standardHours)
                .putFloat("dailyExpense", dailyExpense)
                .apply()

            // حساب أجر الساعة الواحدة
            val hourlyRate = if (standardHours > 0) dailyRate / standardHours else 0f

            // حساب إجمالي الراتب الأساسي + الإضافي
            val baseSalary = totalWorkDays * dailyRate
            val overtimePay = totalOvertimeHours * hourlyRate
            val totalExpenses = totalWorkDays * dailyExpense
            val netSalary = (baseSalary + overtimePay) - totalAdvances - totalExpenses

            val report = """
                📊 ملخص حسابات الشهر:
                • عدد أيام الحضور: $totalWorkDays يوم
                • إجمالي ساعات العمل: ${String.format(Locale.US, "%.2f", totalWorkedHours)} ساعة
                • ساعات الإضافي: ${String.format(Locale.US, "%.2f", totalOvertimeHours)} ساعة
                • أجر الساعة الواحدة: ${String.format(Locale.US, "%.2f", hourlyRate)}
                
                💰 التفاصيل المالية:
                • الراتب الأساسي: ${String.format(Locale.US, "%.2f", baseSalary)}
                • قيمة الإضافي: +${String.format(Locale.US, "%.2f", overtimePay)}
                • إجمالي المصروف اليومي: -${String.format(Locale.US, "%.2f", totalExpenses)}
                • إجمالي السلف المخصومة: -${String.format(Locale.US, "%.2f", totalAdvances)}
                -------------------------
                ✅ صافي الراتب المستحق: ${String.format(Locale.US, "%.2f", netSalary)}
            """.trimIndent()

            tvSummary.text = report
        }

        // عرض حالة الحضور الحالية عند فتح التطبيق
        if (checkInTimeMillis > 0L) {
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(checkInTimeMillis))
            tvAttendanceStatus.text = "الحالة: مسجل حضور منذ الساعة $timeStr"
        }
        updateReport()

        // زر تسجيل الحضور
        btnCheckIn.setOnClickListener {
            if (checkInTimeMillis > 0L) {
                Toast.makeText(this, "أنت مسجل حضور بالفعل!", Toast.LENGTH_SHORT).show()
            } else {
                checkInTimeMillis = System.currentTimeMillis()
                prefs.edit().putLong("checkInTime", checkInTimeMillis).apply()
                val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(checkInTimeMillis))
                tvAttendanceStatus.text = "الحالة: تم تسجيل الحضور الساعة $timeStr"
                Toast.makeText(this, "تم تسجيل حضورك بنجاح", Toast.LENGTH_SHORT).show()
            }
        }

        // زر تسجيل الانصراف وحساب ساعات اليوم والإضافي
        btnCheckOut.setOnClickListener {
            if (checkInTimeMillis == 0L) {
                Toast.makeText(this, "يجب تسجيل الحضور أولاً!", Toast.LENGTH_SHORT).show()
            } else {
                val standardHours = etStandardHours.text.toString().toFloatOrNull() ?: 8f
                val checkOutMillis = System.currentTimeMillis()
                val diffMillis = checkOutMillis - checkInTimeMillis
                val hoursWorkedToday = (diffMillis / (1000.0 * 60.0 * 60.0)).toFloat()

                // حساب الإضافي إن وجد
                val overtimeToday = if (hoursWorkedToday > standardHours) hoursWorkedToday - standardHours else 0f

                totalWorkDays += 1
                totalWorkedHours += hoursWorkedToday
                totalOvertimeHours += overtimeToday
                checkInTimeMillis = 0L

                prefs.edit()
                    .putInt("totalWorkDays", totalWorkDays)
                    .putFloat("totalWorkedHours", totalWorkedHours)
                    .putFloat("totalOvertimeHours", totalOvertimeHours)
                    .putLong("checkInTime", 0L)
                    .apply()

                tvAttendanceStatus.text = "الحالة: تم الانصراف (عملت ${String.format(Locale.US, "%.2f", hoursWorkedToday)} ساعة)"
                updateReport()
                Toast.makeText(this, "تم تسجيل الانصراف وإضافة اليوم للراتب", Toast.LENGTH_SHORT).show()
            }
        }

        // زر إضافة سلفة
        btnAddAdvance.setOnClickListener {
            val advance = etAdvanceInput.text.toString().toFloatOrNull()
            if (advance != null && advance > 0) {
                totalAdvances += advance
                prefs.edit().putFloat("totalAdvances", totalAdvances).apply()
                etAdvanceInput.text.clear()
                updateReport()
                Toast.makeText(this, "تم تسجيل السلفة وخصمها من الصافي", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "أدخل مبلغ سلفة صحيح", Toast.LENGTH_SHORT).show()
            }
        }

        // زر تحديث الحسابات يدوياً
        btnCalculate.setOnClickListener {
            updateReport()
            Toast.makeText(this, "تم تحديث الحسابات", Toast.LENGTH_SHORT).show()
        }

        // زر تصفير الشهر
        btnResetMonth.setOnClickListener {
            totalWorkDays = 0
            totalWorkedHours = 0f
            totalOvertimeHours = 0f
            totalAdvances = 0f
            checkInTimeMillis = 0L

            prefs.edit()
                .putInt("totalWorkDays", 0)
                .putFloat("totalWorkedHours", 0f)
                .putFloat("totalOvertimeHours", 0f)
                .putFloat("totalAdvances", 0f)
                .putLong("checkInTime", 0L)
                .apply()

            tvAttendanceStatus.text = "الحالة: لم يتم تسجيل الحضور اليوم"
            updateReport()
            Toast.makeText(this, "تم بدء شهر جديد بنجاح", Toast.LENGTH_SHORT).show()
        }
    }
}
