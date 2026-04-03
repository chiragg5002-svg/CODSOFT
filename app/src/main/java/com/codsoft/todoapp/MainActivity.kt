package com.codsoft.todoapp

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.codsoft.todoapp.adapter.TaskAdapter
import com.codsoft.todoapp.data.Task
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: TaskAdapter
    private lateinit var prefs: SharedPreferences
    private var tasks = mutableListOf<Task>()
    private val handler = Handler(Looper.getMainLooper())
    private val checkInterval = 60000L // check every 1 minute

    companion object {
        const val NOTIFICATION_PERMISSION_CODE = 101
    }

    // Runnable that checks tasks every minute
    private val taskChecker = object : Runnable {
        override fun run() {
            checkOverdueAndAutoDelete()
            handler.postDelayed(this, checkInterval)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("todo_prefs", Context.MODE_PRIVATE)

        requestNotificationPermission()

        adapter = TaskAdapter(
            onEdit = { showTaskDialog(it) },
            onDelete = { deleteTask(it) },
            onToggle = { toggleTask(it) }
        )

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        loadTasks()

        // Start checking tasks every minute
        handler.post(taskChecker)

        findViewById<ExtendedFloatingActionButton>(R.id.fabAdd).setOnClickListener {
            showTaskDialog(null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(taskChecker)
    }

    private fun checkOverdueAndAutoDelete() {
        val now = System.currentTimeMillis()
        val oneDayMillis = 24 * 60 * 60 * 1000L
        var changed = false

        val iterator = tasks.iterator()
        while (iterator.hasNext()) {
            val task = iterator.next()

            // Skip completed tasks
            if (task.isCompleted) continue

            // Parse task due date and time
            if (task.dueDate.isNotEmpty() && task.dueTime.isNotEmpty()) {
                try {
                    val dateTimeStr = "${task.dueDate} ${task.dueTime}"
                    val sdf = SimpleDateFormat("d/M/yyyy h:mm a", Locale.getDefault())
                    val taskDateTime = sdf.parse(dateTimeStr)

                    if (taskDateTime != null) {
                        val taskTimeMillis = taskDateTime.time

                        // Auto delete if overdue by more than 24 hours
                        if (now > taskTimeMillis + oneDayMillis) {
                            NotificationHelper.cancelNotification(this, task.id)
                            iterator.remove()
                            changed = true
                            showAutoDeleteToast(task.title)

                            // Mark as overdue if time has passed
                        } else if (now > taskTimeMillis && !task.isOverdue) {
                            val index = tasks.indexOf(task)
                            if (index >= 0) {
                                tasks[index] = task.copy(isOverdue = true)
                                changed = true
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        if (changed) {
            saveTasks()
        }
    }

    private fun showAutoDeleteToast(title: String) {
        Toast.makeText(
            this,
            "🗑️ \"$title\" was auto-deleted (overdue 24hrs)",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_CODE
                )
            }
        }
    }

    private fun updateStats() {
        val total = tasks.size
        val done = tasks.count { it.isCompleted }
        val pending = total - done
        findViewById<TextView>(R.id.tvTotalCount).text = total.toString()
        findViewById<TextView>(R.id.tvPendingCount).text = pending.toString()
        findViewById<TextView>(R.id.tvDoneCount).text = done.toString()
    }

    private fun loadTasks() {
        tasks.clear()
        val json = prefs.getString("tasks", "[]")
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            tasks.add(Task(
                id = obj.getInt("id"),
                title = obj.getString("title"),
                description = obj.getString("description"),
                priority = obj.getString("priority"),
                dueDate = obj.getString("dueDate"),
                dueTime = if (obj.has("dueTime")) obj.getString("dueTime") else "",
                timeOfDay = if (obj.has("timeOfDay")) obj.getString("timeOfDay") else "",
                isCompleted = obj.getBoolean("isCompleted"),
                isOverdue = if (obj.has("isOverdue")) obj.getBoolean("isOverdue") else false,
                createdAt = if (obj.has("createdAt")) obj.getLong("createdAt") else System.currentTimeMillis()
            ))
        }
        adapter.submitList(tasks.toList())
        updateStats()
        findViewById<TextView>(R.id.tvEmpty).visibility =
            if (tasks.isEmpty()) android.view.View.VISIBLE
            else android.view.View.GONE
    }

    private fun saveTasks() {
        val array = JSONArray()
        for (task in tasks) {
            val obj = JSONObject()
            obj.put("id", task.id)
            obj.put("title", task.title)
            obj.put("description", task.description)
            obj.put("priority", task.priority)
            obj.put("dueDate", task.dueDate)
            obj.put("dueTime", task.dueTime)
            obj.put("timeOfDay", task.timeOfDay)
            obj.put("isCompleted", task.isCompleted)
            obj.put("isOverdue", task.isOverdue)
            obj.put("createdAt", task.createdAt)
            array.put(obj)
        }
        prefs.edit().putString("tasks", array.toString()).apply()
        loadTasks()
    }

    private fun showTaskDialog(existing: Task?) {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_task, null)
        val etTitle = dialogView.findViewById<EditText>(R.id.etTitle)
        val etDesc = dialogView.findViewById<EditText>(R.id.etDescription)
        val spinnerPriority = dialogView.findViewById<Spinner>(R.id.spinnerPriority)
        val tvDate = dialogView.findViewById<TextView>(R.id.tvSelectedDate)
        val tvTime = dialogView.findViewById<TextView>(R.id.tvSelectedTime)
        val tvTimeOfDay = dialogView.findViewById<TextView>(R.id.tvSelectedTimeOfDay)
        val btnDate = dialogView.findViewById<Button>(R.id.btnPickDate)
        val btnTime = dialogView.findViewById<Button>(R.id.btnPickTime)
        val btnMorning = dialogView.findViewById<TextView>(R.id.btnMorning)
        val btnAfternoon = dialogView.findViewById<TextView>(R.id.btnAfternoon)
        val btnEvening = dialogView.findViewById<TextView>(R.id.btnEvening)
        val btnNight = dialogView.findViewById<TextView>(R.id.btnNight)

        var selectedTimeOfDay = existing?.timeOfDay ?: ""

        val priorities = arrayOf("Low", "Medium", "High")
        spinnerPriority.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            priorities
        )

        existing?.let {
            etTitle.setText(it.title)
            etDesc.setText(it.description)
            spinnerPriority.setSelection(priorities.indexOf(it.priority))
            tvDate.text = it.dueDate
            tvTime.text = it.dueTime
            tvTimeOfDay.text = it.timeOfDay
        }

        fun resetButtons() {
            btnMorning.alpha = 0.5f
            btnAfternoon.alpha = 0.5f
            btnEvening.alpha = 0.5f
            btnNight.alpha = 0.5f
        }

        fun selectTimeOfDay(selected: String, btn: TextView) {
            resetButtons()
            selectedTimeOfDay = selected
            tvTimeOfDay.text = selected
            btn.alpha = 1.0f
        }

        if (selectedTimeOfDay.isNotEmpty()) {
            when (selectedTimeOfDay) {
                "Morning" -> selectTimeOfDay("Morning", btnMorning)
                "Afternoon" -> selectTimeOfDay("Afternoon", btnAfternoon)
                "Evening" -> selectTimeOfDay("Evening", btnEvening)
                "Night" -> selectTimeOfDay("Night", btnNight)
            }
        } else resetButtons()

        btnMorning.setOnClickListener { selectTimeOfDay("Morning", btnMorning) }
        btnAfternoon.setOnClickListener { selectTimeOfDay("Afternoon", btnAfternoon) }
        btnEvening.setOnClickListener { selectTimeOfDay("Evening", btnEvening) }
        btnNight.setOnClickListener { selectTimeOfDay("Night", btnNight) }

        btnDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                tvDate.text = "$d/${m + 1}/$y"
            }, cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnTime.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                val amPm = if (hour < 12) "AM" else "PM"
                val hour12 = when {
                    hour == 0 -> 12
                    hour > 12 -> hour - 12
                    else -> hour
                }
                val minuteStr = if (minute < 10) "0$minute" else "$minute"
                tvTime.text = "$hour12:$minuteStr $amPm"
            }, cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE), false).show()
        }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "➕ Add New Task" else "✏️ Edit Task")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isEmpty()) {
                    Toast.makeText(this, "Title cannot be empty!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val taskId = existing?.id ?: System.currentTimeMillis().toInt()
                val date = tvDate.text.toString()
                val time = tvTime.text.toString()

                if (existing != null) {
                    NotificationHelper.cancelNotification(this, existing.id)
                    val index = tasks.indexOfFirst { it.id == existing.id }
                    if (index >= 0) {
                        tasks[index] = existing.copy(
                            title = title,
                            description = etDesc.text.toString().trim(),
                            priority = spinnerPriority.selectedItem.toString(),
                            dueDate = date,
                            dueTime = time,
                            timeOfDay = selectedTimeOfDay,
                            isOverdue = false
                        )
                    }
                } else {
                    tasks.add(Task(
                        id = taskId,
                        title = title,
                        description = etDesc.text.toString().trim(),
                        priority = spinnerPriority.selectedItem.toString(),
                        dueDate = date,
                        dueTime = time,
                        timeOfDay = selectedTimeOfDay,
                        isCompleted = false,
                        isOverdue = false
                    ))
                }

                if (date.isNotEmpty() && time.isNotEmpty()
                    && date != "No date" && time != "No time") {
                    NotificationHelper.scheduleNotification(
                        this, taskId, title, date, time
                    )
                    Toast.makeText(
                        this,
                        "✅ Saved! Reminder set for $time on $date",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(this, "✅ Task saved!", Toast.LENGTH_SHORT).show()
                }

                saveTasks()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteTask(task: Task) {
        AlertDialog.Builder(this)
            .setTitle("🗑️ Delete Task")
            .setMessage("Are you sure you want to delete \"${task.title}\"?")
            .setPositiveButton("Delete") { _, _ ->
                NotificationHelper.cancelNotification(this, task.id)
                tasks.removeAll { it.id == task.id }
                saveTasks()
                Toast.makeText(this, "Task deleted!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toggleTask(task: Task) {
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index >= 0) {
            tasks[index] = task.copy(
                isCompleted = !task.isCompleted,
                isOverdue = false
            )
            if (!task.isCompleted) {
                NotificationHelper.cancelNotification(this, task.id)
            }
            saveTasks()
        }
    }
}