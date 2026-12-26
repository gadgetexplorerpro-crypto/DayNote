package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.entity.*
import com.example.data.repository.DayNoteRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class ExportBackupManager(
    private val context: Context,
    private val repository: DayNoteRepository
) {
    private val exportDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")

    fun exportJournalPdf(entries: List<JournalEntryEntity>, fileName: String = "DayNote_Journal.pdf"): File {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 48f
        val maxTextWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2623")
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7D6B9E")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B3530")
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A8178")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E3D9CC")
            strokeWidth = 1f
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 12f

        fun drawHeader(c: Canvas) {
            c.drawColor(Color.parseColor("#FAF7F2"))
            c.drawText("DAYNOTE — PERSONAL JOURNAL", margin, 30f, metaPaint)
            c.drawText("Page $pageNumber", pageWidth - margin - 42f, 30f, metaPaint)
            c.drawLine(margin, 38f, pageWidth - margin, 38f, dividerPaint)
        }

        fun nextPage() {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            drawHeader(canvas)
            y = margin + 20f
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float) {
            if (text.isBlank()) return
            for (paragraph in text.split("\n")) {
                val words = paragraph.split(" ")
                var line = StringBuilder()
                for (word in words) {
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (paint.measureText(candidate) > maxTextWidth) {
                        if (y > pageHeight - margin) nextPage()
                        canvas.drawText(line.toString(), margin, y, paint)
                        y += lineHeight
                        line = StringBuilder(word)
                    } else {
                        line = StringBuilder(candidate)
                    }
                }
                if (line.isNotEmpty()) {
                    if (y > pageHeight - margin) nextPage()
                    canvas.drawText(line.toString(), margin, y, paint)
                    y += lineHeight
                }
                y += 4f
            }
        }

        drawHeader(canvas)
        y = 66f
        canvas.drawText("DayNote Journal Archive", margin, y, titlePaint)
        y += 20f
        canvas.drawText("Exported ${LocalDate.now().format(dateFormatter)} • ${entries.size} entries", margin, y, metaPaint)
        y += 28f

        if (entries.isEmpty()) {
            drawWrapped("No journal entries recorded yet.", bodyPaint, 18f)
        } else {
            entries.forEach { entry ->
                if (y > pageHeight - 130f) nextPage()
                val dateLabel = LocalDate.ofEpochDay(entry.dateEpochDay).format(dateFormatter)
                val metaLine = buildString {
                    append(dateLabel)
                    if (entry.moodKey.isNotBlank()) append("  •  Mood: ${entry.customMoodLabel.ifBlank { entry.moodKey }}")
                    if (entry.weather.isNotBlank()) append("  •  ${entry.weather}")
                    if (entry.location.isNotBlank()) append("  •  ${entry.location}")
                }
                canvas.drawText(metaLine, margin, y, subtitlePaint)
                y += 18f
                drawWrapped(entry.title.ifBlank { "Untitled Entry" }, titlePaint, 24f)
                drawWrapped(entry.content, bodyPaint, 18f)
                if (entry.gratitudeText.isNotBlank()) {
                    drawWrapped("Gratitude: ${entry.gratitudeText}", bodyPaint, 17f)
                }
                if (entry.highlightsText.isNotBlank()) {
                    drawWrapped("Highlights: ${entry.highlightsText}", bodyPaint, 17f)
                }
                if (entry.tagsCsv.isNotBlank()) {
                    drawWrapped("Tags: ${entry.tagsCsv}", metaPaint, 15f)
                }
                y += 10f
                canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                y += 24f
            }
        }

        pdf.finishPage(page)
        val outFile = File(exportDir, fileName)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun exportTextFile(title: String, body: String, fileName: String): File {
        val outFile = File(exportDir, fileName)
        outFile.writeText("$title\n${"=".repeat(40)}\n\n$body")
        return outFile
    }

    suspend fun exportFullTextJournal(): File {
        val entries = repository.getAllEntriesOnce()
        val notes = repository.getAllNotesOnce()
        val memories = repository.getAllMemoriesOnce()
        val sb = StringBuilder()
        sb.appendLine("DAYNOTE EXPORT (${LocalDate.now()})")
        sb.appendLine("Entries: ${entries.size} | Memories: ${memories.size} | Notes: ${notes.size}\n")
        entries.forEach { e ->
            sb.appendLine("--- ${LocalDate.ofEpochDay(e.dateEpochDay).format(dateFormatter)} ---")
            sb.appendLine(e.title.ifBlank { "Untitled Entry" })
            if (e.moodKey.isNotBlank()) sb.appendLine("Mood: ${e.customMoodLabel.ifBlank { e.moodKey }}")
            if (e.category.isNotBlank()) sb.appendLine("Category: ${e.category}")
            if (e.tagsCsv.isNotBlank()) sb.appendLine("Tags: ${e.tagsCsv}")
            sb.appendLine()
            sb.appendLine(e.content)
            if (e.gratitudeText.isNotBlank()) sb.appendLine("\nGratitude:\n${e.gratitudeText}")
            if (e.highlightsText.isNotBlank()) sb.appendLine("\nHighlights:\n${e.highlightsText}")
            sb.appendLine("\n")
        }
        return exportTextFile("DayNote Full Text Export", sb.toString(), "DayNote_Export.txt")
    }

    suspend fun buildJsonBackupString(): String {
        val root = JSONObject()
        root.put("format", "daynote_backup_v1")
        root.put("exportedAt", System.currentTimeMillis())

        root.put("entries", JSONArray().apply {
            repository.getAllEntriesOnce().forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("content", e.content)
                    put("dateEpochDay", e.dateEpochDay)
                    put("timeMillis", e.timeMillis)
                    put("moodKey", e.moodKey)
                    put("customMoodLabel", e.customMoodLabel)
                    put("weather", e.weather)
                    put("location", e.location)
                    put("category", e.category)
                    put("tagsCsv", e.tagsCsv)
                    put("isFavorite", e.isFavorite)
                    put("isPrivate", e.isPrivate)
                    put("additionalNotes", e.additionalNotes)
                    put("gratitudeText", e.gratitudeText)
                    put("highlightsText", e.highlightsText)
                    put("challengesText", e.challengesText)
                    put("reflectionsText", e.reflectionsText)
                    put("accomplishmentsText", e.accomplishmentsText)
                    put("textAlignment", e.textAlignment)
                    put("wordCount", e.wordCount)
                    put("charCount", e.charCount)
                    put("readingTimeMinutes", e.readingTimeMinutes)
                    put("dayRating", e.dayRating)
                    put("createdAt", e.createdAt)
                    put("updatedAt", e.updatedAt)
                })
            }
        })

        root.put("moods", JSONArray().apply {
            repository.getAllMoodsOnce().forEach { m ->
                put(JSONObject().apply {
                    put("dateEpochDay", m.dateEpochDay)
                    put("timestamp", m.timestamp)
                    put("moodKey", m.moodKey)
                    put("customLabel", m.customLabel)
                    put("note", m.note)
                })
            }
        })

        root.put("memories", JSONArray().apply {
            repository.getAllMemoriesOnce().forEach { m ->
                put(JSONObject().apply {
                    put("title", m.title)
                    put("description", m.description)
                    put("dateEpochDay", m.dateEpochDay)
                    put("category", m.category)
                    put("tagsCsv", m.tagsCsv)
                    put("isFavorite", m.isFavorite)
                    put("notes", m.notes)
                    put("coverAttachmentPath", m.coverAttachmentPath)
                    put("createdAt", m.createdAt)
                    put("updatedAt", m.updatedAt)
                })
            }
        })

        root.put("notes", JSONArray().apply {
            repository.getAllNotesOnce().forEach { n ->
                put(JSONObject().apply {
                    put("title", n.title)
                    put("content", n.content)
                    put("noteType", n.noteType)
                    put("category", n.category)
                    put("tagsCsv", n.tagsCsv)
                    put("isPinned", n.isPinned)
                    put("isFavorite", n.isFavorite)
                    put("isArchived", n.isArchived)
                    put("colorLabel", n.colorLabel)
                    put("createdAt", n.createdAt)
                    put("updatedAt", n.updatedAt)
                })
            }
        })

        root.put("gratitude", JSONArray().apply {
            repository.getAllGratitudeOnce().forEach { g ->
                put(JSONObject().apply {
                    put("dateEpochDay", g.dateEpochDay)
                    put("itemsSerialized", g.itemsSerialized)
                    put("reflection", g.reflection)
                    put("createdAt", g.createdAt)
                    put("updatedAt", g.updatedAt)
                })
            }
        })

        root.put("habits", JSONArray().apply {
            repository.getAllHabitsOnce().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("description", h.description)
                    put("category", h.category)
                    put("scheduleType", h.scheduleType)
                    put("customDaysCsv", h.customDaysCsv)
                    put("targetPerWeek", h.targetPerWeek)
                    put("colorToken", h.colorToken)
                    put("createdAt", h.createdAt)
                })
            }
        })

        root.put("habitCompletions", JSONArray().apply {
            repository.getAllHabitCompletionsOnce().forEach { c ->
                put(JSONObject().apply {
                    put("habitId", c.habitId)
                    put("dateEpochDay", c.dateEpochDay)
                    put("completedAt", c.completedAt)
                })
            }
        })

        root.put("goals", JSONArray().apply {
            repository.getAllGoalsOnce().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("description", g.description)
                    put("category", g.category)
                    put("targetDateEpochDay", g.targetDateEpochDay ?: -1L)
                    put("notes", g.notes)
                    put("isCompleted", g.isCompleted)
                    put("createdAt", g.createdAt)
                    put("updatedAt", g.updatedAt)
                })
            }
        })

        root.put("milestones", JSONArray().apply {
            repository.getAllGoalMilestonesOnce().forEach { ms ->
                put(JSONObject().apply {
                    put("goalId", ms.goalId)
                    put("title", ms.title)
                    put("isCompleted", ms.isCompleted)
                    put("sortOrder", ms.sortOrder)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            repository.getAllRemindersOnce().forEach { r ->
                put(JSONObject().apply {
                    put("title", r.title)
                    put("description", r.description)
                    put("category", r.category)
                    put("hour", r.hour)
                    put("minute", r.minute)
                    put("recurrence", r.recurrence)
                    put("daysOfWeekCsv", r.daysOfWeekCsv)
                    put("isEnabled", r.isEnabled)
                    put("isCompleted", r.isCompleted)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun exportJsonBackupFile(): File {
        val file = File(exportDir, "DayNote_Backup_${LocalDate.now()}.json")
        file.writeText(buildJsonBackupString())
        return file
    }

    suspend fun writeJsonBackupToUri(uri: Uri): Result<Unit> = runCatching {
        val json = buildJsonBackupString()
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output location")
    }

    suspend fun restoreFromJsonUri(uri: Uri): Result<Int> = runCatching {
        val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Unable to read backup file")
        restoreFromJsonString(content)
    }

    suspend fun restoreFromJsonString(jsonContent: String): Int {
        val root = JSONObject(jsonContent)
        require(root.optString("format").startsWith("daynote_backup")) {
            "This file is not a valid DayNote backup."
        }

        val entries = mutableListOf<JournalEntryEntity>()
        val entriesArr = root.optJSONArray("entries") ?: JSONArray()
        for (i in 0 until entriesArr.length()) {
            val o = entriesArr.getJSONObject(i)
            entries.add(
                JournalEntryEntity(
                    title = o.optString("title"),
                    content = o.optString("content"),
                    dateEpochDay = o.optLong("dateEpochDay", LocalDate.now().toEpochDay()),
                    timeMillis = o.optLong("timeMillis", System.currentTimeMillis()),
                    moodKey = o.optString("moodKey"),
                    customMoodLabel = o.optString("customMoodLabel"),
                    weather = o.optString("weather"),
                    location = o.optString("location"),
                    category = o.optString("category", "Daily"),
                    tagsCsv = o.optString("tagsCsv"),
                    isFavorite = o.optBoolean("isFavorite"),
                    isPrivate = o.optBoolean("isPrivate"),
                    additionalNotes = o.optString("additionalNotes"),
                    gratitudeText = o.optString("gratitudeText"),
                    highlightsText = o.optString("highlightsText"),
                    challengesText = o.optString("challengesText"),
                    reflectionsText = o.optString("reflectionsText"),
                    accomplishmentsText = o.optString("accomplishmentsText"),
                    textAlignment = o.optString("textAlignment", "START"),
                    wordCount = o.optInt("wordCount"),
                    charCount = o.optInt("charCount"),
                    readingTimeMinutes = o.optInt("readingTimeMinutes", 1),
                    dayRating = o.optInt("dayRating", 0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val moods = mutableListOf<MoodRecordEntity>()
        val moodsArr = root.optJSONArray("moods") ?: JSONArray()
        for (i in 0 until moodsArr.length()) {
            val o = moodsArr.getJSONObject(i)
            moods.add(
                MoodRecordEntity(
                    dateEpochDay = o.optLong("dateEpochDay", LocalDate.now().toEpochDay()),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                    moodKey = o.optString("moodKey"),
                    customLabel = o.optString("customLabel"),
                    note = o.optString("note")
                )
            )
        }

        val memories = mutableListOf<MemoryEntity>()
        val memArr = root.optJSONArray("memories") ?: JSONArray()
        for (i in 0 until memArr.length()) {
            val o = memArr.getJSONObject(i)
            memories.add(
                MemoryEntity(
                    title = o.optString("title"),
                    description = o.optString("description"),
                    dateEpochDay = o.optLong("dateEpochDay", LocalDate.now().toEpochDay()),
                    category = o.optString("category", "Special moments"),
                    tagsCsv = o.optString("tagsCsv"),
                    isFavorite = o.optBoolean("isFavorite"),
                    notes = o.optString("notes"),
                    coverAttachmentPath = o.optString("coverAttachmentPath"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val notes = mutableListOf<NoteEntity>()
        val notesArr = root.optJSONArray("notes") ?: JSONArray()
        for (i in 0 until notesArr.length()) {
            val o = notesArr.getJSONObject(i)
            notes.add(
                NoteEntity(
                    title = o.optString("title"),
                    content = o.optString("content"),
                    noteType = o.optString("noteType", "Quick notes"),
                    category = o.optString("category", "Personal"),
                    tagsCsv = o.optString("tagsCsv"),
                    isPinned = o.optBoolean("isPinned"),
                    isFavorite = o.optBoolean("isFavorite"),
                    isArchived = o.optBoolean("isArchived"),
                    colorLabel = o.optString("colorLabel", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val gratitude = mutableListOf<GratitudeEntryEntity>()
        val gArr = root.optJSONArray("gratitude") ?: JSONArray()
        for (i in 0 until gArr.length()) {
            val o = gArr.getJSONObject(i)
            gratitude.add(
                GratitudeEntryEntity(
                    dateEpochDay = o.optLong("dateEpochDay", LocalDate.now().toEpochDay()),
                    itemsSerialized = o.optString("itemsSerialized"),
                    reflection = o.optString("reflection"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val habits = mutableListOf<HabitEntity>()
        val hArr = root.optJSONArray("habits") ?: JSONArray()
        for (i in 0 until hArr.length()) {
            val o = hArr.getJSONObject(i)
            habits.add(
                HabitEntity(
                    id = o.optLong("id", 0L),
                    name = o.optString("name"),
                    description = o.optString("description"),
                    category = o.optString("category", "Wellness"),
                    scheduleType = o.optString("scheduleType", "DAILY"),
                    customDaysCsv = o.optString("customDaysCsv", "1,2,3,4,5,6,7"),
                    targetPerWeek = o.optInt("targetPerWeek", 7),
                    colorToken = o.optString("colorToken", "lavender"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val completions = mutableListOf<HabitCompletionEntity>()
        val cArr = root.optJSONArray("habitCompletions") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            completions.add(
                HabitCompletionEntity(
                    habitId = o.optLong("habitId"),
                    dateEpochDay = o.optLong("dateEpochDay"),
                    completedAt = o.optLong("completedAt", System.currentTimeMillis())
                )
            )
        }

        val goals = mutableListOf<GoalEntity>()
        val goalsArr = root.optJSONArray("goals") ?: JSONArray()
        for (i in 0 until goalsArr.length()) {
            val o = goalsArr.getJSONObject(i)
            val targetDay = o.optLong("targetDateEpochDay", -1L).takeIf { it > 0L }
            goals.add(
                GoalEntity(
                    id = o.optLong("id", 0L),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    category = o.optString("category", "Personal"),
                    targetDateEpochDay = targetDay,
                    notes = o.optString("notes"),
                    isCompleted = o.optBoolean("isCompleted"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val milestones = mutableListOf<GoalMilestoneEntity>()
        val mArr = root.optJSONArray("milestones") ?: JSONArray()
        for (i in 0 until mArr.length()) {
            val o = mArr.getJSONObject(i)
            milestones.add(
                GoalMilestoneEntity(
                    goalId = o.optLong("goalId"),
                    title = o.optString("title"),
                    isCompleted = o.optBoolean("isCompleted"),
                    sortOrder = o.optInt("sortOrder")
                )
            )
        }

        val reminders = mutableListOf<ReminderEntity>()
        val rArr = root.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val o = rArr.getJSONObject(i)
            reminders.add(
                ReminderEntity(
                    title = o.optString("title"),
                    description = o.optString("description"),
                    category = o.optString("category", "Daily journaling"),
                    hour = o.optInt("hour", 20),
                    minute = o.optInt("minute", 0),
                    recurrence = o.optString("recurrence", "DAILY"),
                    daysOfWeekCsv = o.optString("daysOfWeekCsv", "1,2,3,4,5,6,7"),
                    isEnabled = o.optBoolean("isEnabled", true),
                    isCompleted = o.optBoolean("isCompleted", false)
                )
            )
        }

        repository.restoreFromBackupData(
            entries, moods, memories, notes, gratitude, habits, completions, goals, milestones, reminders
        )
        return entries.size + memories.size + notes.size + gratitude.size + habits.size + goals.size
    }

    fun createShareFileIntent(file: File, mimeType: String, chooserTitle: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    fun createShareTextIntent(subject: String, text: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return Intent.createChooser(sendIntent, "Share via")
    }
}
