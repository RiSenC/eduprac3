package com.example.edu_prac_3

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.lifecycleScope
import com.example.edu_prac_3.data.GradeBookRepository
import com.example.edu_prac_3.data.local.Discipline
import com.example.edu_prac_3.data.local.Grade
import com.example.edu_prac_3.data.local.WorkType
import com.example.edu_prac_3.util.GradeDate
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

/** Main UI for the student's grade book. */
class MainActivity : AppCompatActivity() {
    private lateinit var repo: GradeBookRepository
    private lateinit var body: LinearLayout
    private lateinit var title: TextView
    private lateinit var back: TextView
    private lateinit var nav: BottomNavigationView
    private var settingNavigationSelection = false
    private var page = Page.HOME
    private var previousPage = Page.DISCIPLINES
    private var selectedDiscipline: Discipline? = null
    private var filterType: WorkType? = null
    private var filterFrom: String? = null
    private var filterTo: String? = null
    private var sortMode = 0
    private val prefs by lazy { getSharedPreferences("gradebook", MODE_PRIVATE) }
    private var threshold: Double
        get() = prefs.getFloat("risk_threshold", 3.5f).toDouble()
        set(value) { prefs.edit().putFloat("risk_threshold", value.toFloat()).apply() }

    private enum class Page { HOME, DISCIPLINES, JOURNAL, DYNAMICS, GOAL }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = (application as GradeBookApp).repository
        sortMode = prefs.getInt("sort_mode", 0)
        createShell()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (page == Page.JOURNAL) show(previousPage) else finish()
            }
        })
        lifecycleScope.launch {
            try {
                (application as GradeBookApp).ready.await()
                show(Page.HOME)
            } catch (_: Exception) {
                Toast.makeText(this@MainActivity, getString(R.string.error_generic), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun createShell() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.surface))
        }
        val toolbar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(16), dp(8))
        }
        back = TextView(this).apply {
            text = "‹"
            textSize = 36f
            gravity = Gravity.CENTER
            visibility = View.GONE
            contentDescription = getString(R.string.cd_back)
            setOnClickListener { show(previousPage) }
        }
        toolbar.addView(back, LinearLayout.LayoutParams(dp(36), dp(48)))
        title = TextView(this).apply {
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
            setTextColor(color(R.color.on_surface))
        }
        toolbar.addView(title, LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(toolbar)

        val scroller = ScrollView(this).apply { isFillViewport = true }
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(20))
        }
        scroller.addView(body)
        root.addView(scroller, LinearLayout.LayoutParams(-1, 0, 1f))

        nav = BottomNavigationView(this).apply {
            inflateMenu(R.menu.menu_bottom)
            labelVisibilityMode = com.google.android.material.bottomnavigation.LabelVisibilityMode.LABEL_VISIBILITY_LABELED
            setOnItemSelectedListener { item ->
                if (settingNavigationSelection) return@setOnItemSelectedListener true
                val target = when (item.itemId) {
                    R.id.tab_disciplines -> Page.DISCIPLINES
                    R.id.tab_dynamics -> Page.DYNAMICS
                    R.id.tab_goal -> Page.GOAL
                    else -> Page.HOME
                }
                show(target)
                true
            }
        }
        root.addView(nav)
        setContentView(root)
    }

    private fun show(target: Page) {
        page = target
        back.visibility = if (target == Page.JOURNAL) View.VISIBLE else View.GONE
        title.text = when (target) {
            Page.HOME -> getString(R.string.title_home)
            Page.DISCIPLINES -> getString(R.string.title_disciplines)
            Page.JOURNAL -> getString(R.string.title_journal)
            Page.DYNAMICS -> getString(R.string.title_dynamics)
            Page.GOAL -> getString(R.string.title_goal)
        }
        nav.visibility = View.VISIBLE
        val selected = when (target) {
            Page.DISCIPLINES, Page.JOURNAL -> R.id.tab_disciplines
            Page.DYNAMICS -> R.id.tab_dynamics
            Page.GOAL -> R.id.tab_goal
            Page.HOME -> R.id.tab_home
        }
        if (nav.selectedItemId != selected) {
            settingNavigationSelection = true
            nav.selectedItemId = selected
            settingNavigationSelection = false
        }
        body.removeAllViews()
        when (target) {
            Page.HOME -> loadHome()
            Page.DISCIPLINES -> loadDisciplines()
            Page.JOURNAL -> loadJournal()
            Page.DYNAMICS -> loadDynamics()
            Page.GOAL -> loadGoal()
        }
    }

    private fun loadHome() = lifecycleScope.launch {
        val disciplines = repo.getDisciplinesWithGrades()
        val allGrades = repo.getGradesByPeriod("0001-01-01", "9999-12-31")
        body.addView(card({
            label(getString(R.string.label_performance), 12f, R.color.on_primary_container)
            label(if (allGrades.isEmpty()) "—" else fmt(allGrades.map { it.value }.average()), 42f, R.color.on_primary_container)
            label(getString(R.string.label_overall_avg), 14f, R.color.on_primary_container)
            label(getString(R.string.label_average_unweighted), 12f, R.color.on_primary_container)
            label(getString(R.string.label_grades_total, allGrades.size), 14f, R.color.on_primary_container, true)
        }, R.color.primary_container), margin(0, 8, 0, 20))
        label(getString(R.string.section_my_disciplines), 20f, R.color.on_surface, true)
        if (disciplines.isEmpty()) {
            emptyState(getString(R.string.empty_disciplines_title), getString(R.string.empty_disciplines_hint))
        } else disciplines.forEach { item ->
            val avg = item.grades.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
            body.addView(card({
                horizontal {
                    label(item.discipline.name, 16f, R.color.on_surface, true, weight = 1f)
                    label(avg?.let(::fmt) ?: "—", 22f, if (avg != null && avg < threshold) R.color.error else R.color.primary)
                }
                if (avg != null && avg < threshold) label(getString(R.string.label_low_grade), 13f, R.color.error, true)
                else label(getString(R.string.label_average), 13f, R.color.on_surface_variant)
            }).apply {
                isClickable = true
                setOnClickListener {
                    selectedDiscipline = item.discipline
                    previousPage = Page.HOME
                    show(Page.JOURNAL)
                }
            }, margin(0, 8, 0, 4))
        }
    }

    private fun loadDisciplines() = lifecycleScope.launch {
        val entries = repo.getDisciplinesWithGrades()
        label(resources.getQuantityString(R.plurals.disciplines_count, entries.size, entries.size), 14f, R.color.on_surface_variant, bottom = 12)
        if (entries.isEmpty()) emptyState(getString(R.string.empty_disciplines_title), getString(R.string.empty_disciplines_hint))
        entries.forEach { item ->
            val grades = item.grades
            val avg = grades.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
            body.addView(card({
                label(item.discipline.name, 16f, R.color.on_surface, true)
                label(item.discipline.teacher ?: getString(R.string.label_teacher_unknown), 13f, R.color.on_surface_variant)
                horizontal {
                    label(avg?.let(::fmt) ?: "—", 22f, if (avg != null && avg < threshold) R.color.error else R.color.primary, weight = 1f)
                    label(getString(R.string.label_average), 13f, R.color.on_surface_variant, weight = 1f)
                    label("${grades.size} оценок", 13f, R.color.on_surface_variant)
                }
                horizontal {
                    button("Открыть журнал", tonal = true) {
                        selectedDiscipline = item.discipline
                        previousPage = Page.DISCIPLINES
                        filterType = null; filterFrom = null; filterTo = null
                        show(Page.JOURNAL)
                    }
                    button("Удалить", tonal = true) { confirmDeleteDiscipline(item.discipline, grades.size) }
                }
            }), margin(0, 6, 0, 4))
        }
        button("＋  ${getString(R.string.btn_add_discipline)}") { addDisciplineDialog() }
    }

    private fun loadJournal() = lifecycleScope.launch {
        val discipline = selectedDiscipline ?: run { show(Page.DISCIPLINES); return@launch }
        val all = repo.getGrades(discipline.id)
        val filtered = all.filter { grade ->
            (filterType == null || grade.workType == filterType) &&
                (filterFrom == null || grade.date >= filterFrom!!) &&
                (filterTo == null || grade.date <= filterTo!!)
        }.let { list -> when (sortMode) {
            1 -> list.sortedBy { it.date }
            2 -> list.sortedByDescending { it.value }
            3 -> list.sortedBy { it.value }
            else -> list.sortedByDescending { it.date }
        } }
        val avg = filtered.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
        body.addView(card({
            horizontal {
                label(avg?.let(::fmt) ?: "—", 28f, R.color.on_primary_container, weight = 1f)
                label(getString(R.string.label_period_average), 14f, R.color.on_primary_container)
            }
            label("${filtered.size} оценки · ${if (filterFrom == null) getString(R.string.period_whole) else "${GradeDate.formatRu(filterFrom!!)} — ${GradeDate.formatRu(filterTo!!)}"}", 13f, R.color.on_primary_container)
        }, R.color.primary_container), margin(0, 4, 0, 12))
        body.button("Дисциплина: ${discipline.name}") { chooseDiscipline() }
        body.horizontal {
            button(filterType?.title ?: getString(R.string.chip_work_type)) { chooseWorkType() }
            button(if (filterFrom == null) getString(R.string.chip_period) else getString(R.string.period_range, GradeDate.formatRu(filterFrom!!), GradeDate.formatRu(filterTo!!))) { choosePeriod() }
        }
        body.button(arrayOf(getString(R.string.sort_date_desc), getString(R.string.sort_date_asc), getString(R.string.sort_value_desc), getString(R.string.sort_value_asc))[sortMode]) { chooseSort() }
        if (filtered.isEmpty()) {
            if (all.isEmpty()) emptyState(getString(R.string.empty_grades_title), getString(R.string.empty_grades_hint))
            else emptyState(getString(R.string.empty_filtered_grades), getString(R.string.empty_filtered_hint))
        }
        filtered.forEach { grade ->
            body.addView(card({
                horizontal {
                    label(grade.value.toString(), 26f, if (grade.value >= 4) R.color.primary else R.color.error, true)
                    column(weight = 1f) {
                        label(grade.workType.title, 15f, R.color.on_surface, true)
                        label(GradeDate.formatRu(grade.date), 13f, R.color.on_surface_variant)
                        grade.comment?.takeIf { it.isNotBlank() }?.let { label(it, 13f, R.color.on_surface_variant) }
                    }
                }
                horizontal {
                    button(getString(R.string.action_edit), tonal = true) { gradeDialog(discipline, grade) }
                    button(getString(R.string.action_delete), tonal = true) { confirmDeleteGrade(grade) }
                }
            }), margin(0, 6, 0, 4))
        }
        button("＋  ${getString(R.string.btn_add_grade)}") { gradeDialog(discipline, null) }
    }

    private fun loadDynamics() = lifecycleScope.launch {
        label(getString(R.string.dynamics_subtitle), 16f, R.color.on_surface_variant, bottom = 10)
        val grades = repo.getGradesByPeriod("0001-01-01", "9999-12-31")
        val monthly = grades.groupBy { it.date.take(7) }.toSortedMap()
        if (monthly.isEmpty()) emptyState(getString(R.string.dynamics_empty), "Добавьте оценки, чтобы увидеть динамику")
        monthly.forEach { (month, values) ->
            val parts = month.split('-')
            val monthName = runCatching { java.text.DateFormatSymbols(Locale.forLanguageTag("ru-RU")).months[parts[1].toInt() - 1] }.getOrDefault(month)
            body.addView(card({
                horizontal {
                    label("${monthName.replaceFirstChar { it.uppercase() }} ${parts[0]}", 15f, R.color.on_surface, true, weight = 1f)
                    label(fmt(values.map { it.value }.average()), 22f, R.color.primary, true)
                }
                label("${values.size} оценки · среднее арифметическое", 13f, R.color.on_surface_variant)
                val bar = View(this@MainActivity).apply {
                    setBackgroundColor(color(R.color.primary))
                    minimumHeight = dp(8)
                }
                val holder = LinearLayout(this@MainActivity).apply { setBackgroundColor(color(R.color.surface_variant)); addView(bar, LinearLayout.LayoutParams((dp(260) * values.map { it.value }.average() / 5).toInt().coerceAtLeast(dp(18)), dp(8))) }
                addView(holder, margin(0, 8, 0, 0))
            }), margin(0, 4, 0, 4))
        }
        label("Среднее считается без весов. Периоды без оценок не включаются.", 13f, R.color.on_surface_variant, top = 8)
    }

    private fun loadGoal() = lifecycleScope.launch {
        val grades = repo.getGradesByPeriod("0001-01-01", "9999-12-31")
        label(getString(R.string.goal_subtitle), 14f, R.color.on_surface_variant, bottom = 6)
        val input = EditText(this@MainActivity).apply {
            hint = getString(R.string.field_target_avg)
            setText(prefs.getString("goal_target", "4.5"))
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundResource(android.R.drawable.edit_text)
        }
        body.addView(input, margin(0, 4, 0, 12))
        val average = grades.takeIf { it.isNotEmpty() }?.map { it.value }?.average()
        val sum = grades.sumOf { it.value }
        label(getString(R.string.goal_current_data), 16f, R.color.on_surface, true, bottom = 8)
        body.addView(card({
            horizontal {
                stat(average?.let(::fmt) ?: "—", getString(R.string.stat_average))
                stat(grades.size.toString(), getString(R.string.stat_total))
                stat(sum.toString(), getString(R.string.stat_sum))
            }
        }), margin(0, 0, 0, 12))
        val result = TextView(this@MainActivity).apply { setPadding(dp(16), dp(16), dp(16), dp(16)); textSize = 16f }
        body.addView(result, margin(0, 0, 0, 12))
        val calculate = {
            val target = input.text?.toString()?.replace(',', '.')?.toDoubleOrNull()
            when {
                target == null || target !in 2.0..5.0 -> result.text = getString(R.string.error_target_range)
                grades.isEmpty() -> result.text = getString(R.string.goal_no_data)
                else -> {
                    prefs.edit().putString("goal_target", target.toString()).apply()
                    val currentAverage = average ?: 0.0
                    val required = target * (grades.size + 1) - sum
                    result.text = when {
                        currentAverage >= target -> getString(R.string.goal_already_done) + "\n" + getString(R.string.goal_already_done_message)
                        required > 5.0 -> getString(R.string.goal_unreachable) + "\n" + getString(R.string.goal_unreachable_message, fmt(target), fmt((sum + 5.0) / grades.size))
                        required < 2.0 -> "Для достижения цели достаточно оценки 2.\n" + getString(R.string.goal_after, fmt((sum + 2.0) / (grades.size + 1)))
                        else -> {
                            val next = kotlin.math.ceil(required).toInt()
                            getString(R.string.goal_required_label) + "\n$next\n" + getString(R.string.goal_after, fmt((sum + next).toDouble() / (grades.size + 1)))
                        }
                    }
                }
            }
            result.setTextColor(color(if (result.text.contains("недостижима", true)) R.color.error else R.color.on_primary_container))
            result.setBackgroundColor(color(if (result.text.contains("недостижима", true)) R.color.error_container else R.color.primary_container))
        }
        button("Рассчитать") { calculate() }
        body.button("Изменить порог дисциплины < ${fmt(threshold)}") { thresholdDialog() }
        calculate()
    }

    private fun addDisciplineDialog() {
        val name = EditText(this).apply { hint = getString(R.string.field_discipline_name) }
        val teacher = EditText(this).apply { hint = getString(R.string.field_teacher) }
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(8), dp(24), 0); addView(name); addView(teacher) }
        MaterialAlertDialogBuilder(this).setTitle(getString(R.string.dialog_add_discipline_title)).setView(form)
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .setPositiveButton(getString(R.string.btn_save), null).create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(-1).setOnClickListener {
                        lifecycleScope.launch {
                            try {
                                repo.addDiscipline(name.text.toString(), teacher.text.toString())
                                dialog.dismiss(); show(Page.DISCIPLINES)
                            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                                name.error = getString(R.string.error_duplicate_discipline)
                            } catch (e: Exception) { name.error = e.message ?: getString(R.string.error_generic) }
                        }
                    }
                }
                dialog.show()
            }
    }

    private fun gradeDialog(currentDiscipline: Discipline, existing: Grade?) = lifecycleScope.launch {
        val disciplines = repo.getDisciplines()
        if (disciplines.isEmpty()) return@launch
        val form = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(8), dp(24), 0) }
        val disciplineInput = Spinner(this@MainActivity).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, disciplines.map { it.name })
            setSelection(disciplines.indexOfFirst { it.id == currentDiscipline.id }.coerceAtLeast(0))
        }
        val value = EditText(this@MainActivity).apply { hint = getString(R.string.field_grade); inputType = android.text.InputType.TYPE_CLASS_NUMBER; setText(existing?.value?.toString().orEmpty()) }
        val date = EditText(this@MainActivity).apply { hint = getString(R.string.field_date); setText(existing?.date?.let(GradeDate::formatRu) ?: GradeDate.formatRu(GradeDate.today())); isFocusable = false }
        val type = Spinner(this@MainActivity).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, WorkType.entries.map { it.title }); setSelection((existing?.workType ?: WorkType.CONTROL).ordinal) }
        val comment = EditText(this@MainActivity).apply { hint = getString(R.string.field_comment); setText(existing?.comment.orEmpty()) }
        form.addView(TextView(this@MainActivity).apply { text = getString(R.string.field_discipline) }); form.addView(disciplineInput)
        form.addView(value); form.addView(date); form.addView(type); form.addView(comment)
        date.setOnClickListener { pickDate(date) }
        val dialog = MaterialAlertDialogBuilder(this@MainActivity).setTitle(if (existing == null) getString(R.string.title_add_grade) else getString(R.string.title_edit_grade))
            .setView(form).setNegativeButton(getString(R.string.btn_cancel), null).setPositiveButton(getString(R.string.btn_save), null).create()
        dialog.setOnShowListener {
            dialog.getButton(-1).setOnClickListener {
                lifecycleScope.launch {
                    try {
                        val number = value.text.toString().toIntOrNull() ?: throw IllegalArgumentException(getString(R.string.error_grade_range))
                        val iso = GradeDate.normalize(date.text.toString()) ?: throw IllegalArgumentException(getString(R.string.error_date_invalid))
                        val work = WorkType.entries[type.selectedItemPosition]
                        val destination = disciplines[disciplineInput.selectedItemPosition]
                        if (existing == null) repo.addGrade(destination.id, number, iso, work, comment.text.toString())
                        else repo.updateGrade(existing.copy(disciplineId = destination.id, value = number, date = iso, workType = work, comment = comment.text.toString().trim().ifEmpty { null }))
                        selectedDiscipline = destination
                        dialog.dismiss(); show(Page.JOURNAL)
                    } catch (e: Exception) { Toast.makeText(this@MainActivity, e.message ?: getString(R.string.error_generic), Toast.LENGTH_LONG).show() }
                }
            }
        }
        dialog.show()
    }

    private fun pickDate(field: EditText) {
        val cal = Calendar.getInstance()
        GradeDate.normalize(field.text.toString())?.let { GradeDate.parse(it) }?.let { cal.time = it }
        DatePickerDialog(this, { _, year, month, day -> field.setText(GradeDate.formatRu(GradeDate.fromParts(year, month + 1, day))) }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun chooseWorkType() {
        val options = arrayOf(getString(R.string.filter_all_types)) + WorkType.entries.map { it.title }
        MaterialAlertDialogBuilder(this).setItems(options) { _, which -> filterType = WorkType.entries.getOrNull(which - 1); show(Page.JOURNAL) }.show()
    }

    private fun chooseDiscipline() = lifecycleScope.launch {
        val entries = repo.getDisciplines()
        MaterialAlertDialogBuilder(this@MainActivity).setItems(entries.map { it.name }.toTypedArray()) { _, which ->
            selectedDiscipline = entries[which]
            show(Page.JOURNAL)
        }.show()
    }

    private fun choosePeriod() {
        val options = arrayOf(getString(R.string.filter_period_all), getString(R.string.filter_period_custom))
        MaterialAlertDialogBuilder(this).setItems(options) { _, which ->
            if (which == 0) { filterFrom = null; filterTo = null; show(Page.JOURNAL) }
            else pickRangeStart()
        }.show()
    }

    private fun pickRangeStart() {
        DatePickerDialog(this, { _, y, m, d ->
            filterFrom = GradeDate.fromParts(y, m + 1, d)
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y2, m2, d2 ->
                filterTo = GradeDate.fromParts(y2, m2 + 1, d2)
                if (filterFrom!! > filterTo!!) { val tmp = filterFrom; filterFrom = filterTo; filterTo = tmp }
                show(Page.JOURNAL)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }, Calendar.getInstance().get(Calendar.YEAR), Calendar.getInstance().get(Calendar.MONTH), Calendar.getInstance().get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun chooseSort() {
        val options = arrayOf(getString(R.string.sort_date_desc), getString(R.string.sort_date_asc), getString(R.string.sort_value_desc), getString(R.string.sort_value_asc))
        MaterialAlertDialogBuilder(this).setItems(options) { _, which -> sortMode = which; prefs.edit().putInt("sort_mode", which).apply(); show(Page.JOURNAL) }.show()
    }

    private fun confirmDeleteGrade(grade: Grade) {
        MaterialAlertDialogBuilder(this).setTitle(getString(R.string.delete_grade_title))
            .setMessage(getString(R.string.delete_grade_message, grade.value, GradeDate.formatRu(grade.date)))
            .setNegativeButton(getString(R.string.btn_cancel), null).setPositiveButton(getString(R.string.action_delete_confirm)) { _, _ ->
                lifecycleScope.launch { repo.deleteGrade(grade.id); show(Page.JOURNAL) }
            }.show()
    }

    private fun confirmDeleteDiscipline(discipline: Discipline, count: Int) {
        val message = if (count == 0) getString(R.string.delete_discipline_empty_message, discipline.name)
        else getString(R.string.delete_discipline_message, discipline.name, count, plural(count))
        MaterialAlertDialogBuilder(this).setTitle(getString(R.string.delete_discipline_title)).setMessage(message)
            .setNegativeButton(getString(R.string.btn_cancel), null).setPositiveButton(getString(R.string.action_delete_confirm)) { _, _ ->
                lifecycleScope.launch { repo.deleteDiscipline(discipline.id); show(Page.DISCIPLINES) }
            }.show()
    }

    private fun plural(count: Int): String = resources.getQuantityString(R.plurals.grades_count, count, count)

    private fun thresholdDialog() {
        val input = EditText(this).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL; setText(threshold.toString()) }
        MaterialAlertDialogBuilder(this).setTitle("Порог внимания").setMessage("Средний балл ниже указанного будет выделен")
            .setView(input).setNegativeButton(getString(R.string.btn_cancel), null).setPositiveButton(getString(R.string.btn_save)) { _, _ ->
                input.text.toString().replace(',', '.').toDoubleOrNull()?.takeIf { it in 2.0..5.0 }?.let { threshold = it; show(page) }
                    ?: Toast.makeText(this, "Введите значение от 2 до 5", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun emptyState(heading: String, hint: String) {
        body.addView(card({ label(heading, 18f, R.color.on_surface, true); label(hint, 14f, R.color.on_surface_variant) }), margin(0, 16, 0, 12))
    }

    private fun card(content: LinearLayout.() -> Unit, background: Int = R.color.surface_variant): MaterialCardView = MaterialCardView(this).apply {
        radius = dp(16).toFloat(); cardElevation = 0f; setCardBackgroundColor(color(background))
        val inner = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14)); content() }
        addView(inner)
    }

    private fun label(text: String, size: Float, colorRes: Int, bold: Boolean = false, top: Int = 0, bottom: Int = 4, weight: Float = 0f): TextView {
        val view = TextView(this).apply { this.text = text; textSize = size; setTextColor(color(colorRes)); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD) }
        val lp = LinearLayout.LayoutParams(if (weight > 0) 0 else -2, -2, weight).apply { topMargin = dp(top); bottomMargin = dp(bottom) }
        body.addView(view, lp)
        return view
    }

    private fun LinearLayout.label(text: String, size: Float, colorRes: Int, bold: Boolean = false, weight: Float = 0f) {
        addView(TextView(this@MainActivity).apply { this.text = text; textSize = size; setTextColor(color(colorRes)); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD) }, LinearLayout.LayoutParams(if (weight > 0f) 0 else -2, -2, weight).apply { bottomMargin = dp(4) })
    }

    private fun LinearLayout.horizontal(content: LinearLayout.() -> Unit) {
        addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; content() }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun LinearLayout.column(weight: Float = 0f, content: LinearLayout.() -> Unit) {
        addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; content() }, LinearLayout.LayoutParams(0, -2, weight))
    }

    private fun LinearLayout.button(text: String, tonal: Boolean = false, action: () -> Unit) {
        val b = MaterialButton(this@MainActivity, null, if (tonal) com.google.android.material.R.attr.materialButtonOutlinedStyle else com.google.android.material.R.attr.materialButtonStyle).apply {
            this.text = text; isAllCaps = false; textSize = 13f; setOnClickListener { action() }
        }
        addView(b, LinearLayout.LayoutParams(-2, dp(48)).apply { rightMargin = dp(6); topMargin = dp(4); bottomMargin = dp(4) })
    }

    private fun button(text: String, action: () -> Unit) {
        val b = MaterialButton(this).apply { this.text = text; isAllCaps = false; setOnClickListener { action() } }
        body.addView(b, margin(0, 8, 0, 8))
    }

    private fun stat(value: String, caption: String) {
        val c = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
        c.addView(TextView(this@MainActivity).apply { text = value; textSize = 23f; setTextColor(color(R.color.primary)) })
        c.addView(TextView(this@MainActivity).apply { text = caption; textSize = 12f; setTextColor(color(R.color.on_surface_variant)) })
        body.addView(c, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun fmt(value: Double) = String.format(Locale.forLanguageTag("ru-RU"), "%.2f", value)
    private fun color(id: Int) = androidx.core.content.ContextCompat.getColor(this, id)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun margin(l: Int, t: Int, r: Int, b: Int) = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(l), dp(t), dp(r), dp(b)) }
}
