package com.codsoft.todoapp.adapter

import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.codsoft.todoapp.R
import com.codsoft.todoapp.data.Task

class TaskAdapter(
    private val onEdit: (Task) -> Unit,
    private val onDelete: (Task) -> Unit,
    private val onToggle: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    private var tasks = listOf<Task>()

    fun submitList(newTasks: List<Task>) {
        tasks = newTasks
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(tasks[position])
    }

    override fun getItemCount() = tasks.size

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvDesc: TextView = itemView.findViewById(R.id.tvDescription)
        private val tvPriority: TextView = itemView.findViewById(R.id.tvPriority)
        private val tvDueDate: TextView = itemView.findViewById(R.id.tvDueDate)
        private val tvDueTime: TextView = itemView.findViewById(R.id.tvDueTime)
        private val tvTimeOfDay: TextView = itemView.findViewById(R.id.tvTimeOfDay)
        private val tvOverdue: TextView = itemView.findViewById(R.id.tvOverdue)
        private val cbDone: CheckBox = itemView.findViewById(R.id.cbCompleted)
        private val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
        private val cardView: CardView = itemView as CardView

        fun bind(task: Task) {
            tvTitle.text = task.title
            tvDesc.text = task.description
            tvDesc.visibility = if (task.description.isEmpty()) View.GONE else View.VISIBLE
            tvDueDate.text = if (task.dueDate.isNotEmpty()) "📅 ${task.dueDate}" else ""
            tvDueTime.text = if (task.dueTime.isNotEmpty()) "⏰ ${task.dueTime}" else ""

            // Overdue badge
            if (task.isOverdue && !task.isCompleted) {
                tvOverdue.visibility = View.VISIBLE
                tvOverdue.text = "🚨 OVERDUE"
                cardView.setCardBackgroundColor(Color.parseColor("#FFF3F3"))
            } else {
                tvOverdue.visibility = View.GONE
            }

            // Time of Day badge
            when (task.timeOfDay) {
                "Morning" -> {
                    tvTimeOfDay.text = "🌅 Morning"
                    tvTimeOfDay.setBackgroundColor(Color.parseColor("#F5A623"))
                    tvTimeOfDay.visibility = View.VISIBLE
                }
                "Afternoon" -> {
                    tvTimeOfDay.text = "☀️ Afternoon"
                    tvTimeOfDay.setBackgroundColor(Color.parseColor("#FF6B35"))
                    tvTimeOfDay.visibility = View.VISIBLE
                }
                "Evening" -> {
                    tvTimeOfDay.text = "🌆 Evening"
                    tvTimeOfDay.setBackgroundColor(Color.parseColor("#E94560"))
                    tvTimeOfDay.visibility = View.VISIBLE
                }
                "Night" -> {
                    tvTimeOfDay.text = "🌙 Night"
                    tvTimeOfDay.setBackgroundColor(Color.parseColor("#1A1A2E"))
                    tvTimeOfDay.visibility = View.VISIBLE
                }
                else -> tvTimeOfDay.visibility = View.GONE
            }

            // Priority badge
            when (task.priority) {
                "High" -> {
                    tvPriority.text = "🔴 High"
                    tvPriority.setTextColor(Color.parseColor("#E94560"))
                    tvPriority.setBackgroundColor(Color.parseColor("#FFE8EC"))
                }
                "Low" -> {
                    tvPriority.text = "🟢 Low"
                    tvPriority.setTextColor(Color.parseColor("#4CAF50"))
                    tvPriority.setBackgroundColor(Color.parseColor("#E8F5E9"))
                }
                else -> {
                    tvPriority.text = "🟡 Medium"
                    tvPriority.setTextColor(Color.parseColor("#F5A623"))
                    tvPriority.setBackgroundColor(Color.parseColor("#FFF8E1"))
                }
            }

            // Completed state
            cbDone.isChecked = task.isCompleted
            if (task.isCompleted) {
                tvTitle.paintFlags = tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                tvTitle.setTextColor(Color.parseColor("#AAAAAA"))
                cardView.setCardBackgroundColor(Color.parseColor("#F8F8F8"))
            } else if (!task.isOverdue) {
                tvTitle.paintFlags = tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                tvTitle.setTextColor(Color.parseColor("#1A1A2E"))
                cardView.setCardBackgroundColor(Color.parseColor("#FFFFFF"))
            }

            cbDone.setOnClickListener { onToggle(task) }
            btnEdit.setOnClickListener { onEdit(task) }
            btnDelete.setOnClickListener { onDelete(task) }
        }
    }
}