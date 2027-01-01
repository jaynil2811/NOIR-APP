package com.noir.habittracker.domain.backup

import com.noir.habittracker.domain.engine.StreakEngine
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.ceil
import kotlin.math.max

/**
 * Pure Kotlin single-sheet OOXML (.xlsx) Dashboard & Report generator.
 * Zero external dependencies — produces a valid Excel 2007+ workbook with:
 * - Styled NOIR title banner & KPI dashboard cards
 * - Bordered, text-wrapped Habits table with live SUM/AVERAGE/MAX formulas
 * - Bordered Run & Walk activity log table with live SUM formulas
 * - Bordered Quick Notes table (when notes exist)
 * - Alternating row striping, custom column widths & dynamic row heights
 */
object ExcelReportGenerator {

    private val DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH)

    private const val S_TITLE = 1
    private const val S_SUBTITLE = 2
    private const val S_KPI_LABEL = 3
    private const val S_KPI_VALUE_DARK = 4
    private const val S_KPI_VALUE_MINT = 5
    private const val S_KPI_VALUE_ORANGE = 6
    private const val S_SECTION_HABITS = 7
    private const val S_SECTION_RUNS = 8
    private const val S_TH = 9
    private const val S_TH_CENTER = 10
    private const val S_CELL_TEXT_EVEN = 11
    private const val S_CELL_TEXT_ODD = 12
    private const val S_CELL_CENTER_EVEN = 13
    private const val S_CELL_CENTER_ODD = 14
    private const val S_CELL_INT_EVEN = 15
    private const val S_CELL_INT_ODD = 16
    private const val S_CELL_PCT_EVEN = 17
    private const val S_CELL_PCT_ODD = 18
    private const val S_CELL_DEC_EVEN = 19
    private const val S_CELL_DEC_ODD = 20
    private const val S_CELL_STATUS_ACTIVE_EVEN = 21
    private const val S_CELL_STATUS_ACTIVE_ODD = 22
    private const val S_CELL_STATUS_ARCH_EVEN = 23
    private const val S_CELL_STATUS_ARCH_ODD = 24
    private const val S_TOTAL_LABEL = 25
    private const val S_TOTAL_INT = 26
    private const val S_TOTAL_PCT = 27
    private const val S_TOTAL_DEC = 28

    fun generateWorkbookBytes(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        notes: List<QuickNote>,
        runs: List<RunSession>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ByteArray {
        val sheetXml = buildSheetXml(habits, completions, notes, runs, today, zoneId)
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", sheetXml)
        }
        return out.toByteArray()
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildSheetXml(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        notes: List<QuickNote>,
        runs: List<RunSession>,
        today: LocalDate,
        zoneId: ZoneId
    ): String {
        val completionsByHabit = completions.groupBy { it.habitId }
        val habitStats = habits.map { habit ->
            val list = completionsByHabit[habit.id].orEmpty()
            val completedDays = list
                .filter { it.count >= habit.dailyTargetCount.coerceAtLeast(1) }
                .mapTo(hashSetOf()) { it.dateEpochDay }
            habit to StreakEngine.calculate(habit, completedDays, today)
        }

        val activeCount = habits.count { !it.archived }
        val totalCheckIns = completions.sumOf { it.count.coerceAtLeast(1) }
        val avgCompletion = if (habitStats.isEmpty()) 0.0 else {
            habitStats.map { it.second.completionRate.toDouble() }.average()
        }
        val bestStreak = habitStats.maxOfOrNull { it.second.longestStreak } ?: 0
        val totalRuns = runs.size
        val totalKm = runs.sumOf { it.distanceKm }

        val rowsXml = StringBuilder()
        val merges = mutableListOf<String>()
        var r = 1

        // 1. Title Banner (Rows 1–2)
        rowsXml.append(rowTag(r, 34.0) {
            append(strCell("A", r, "NOIR  —  HABIT & FITNESS DASHBOARD", S_TITLE))
            for (c in 2..10) append(emptyCell(colName(c), r, S_TITLE))
        })
        merges.add("A1:J1")
        r++

        rowsXml.append(rowTag(r, 20.0) {
            append(strCell("A", r, "Exported $today  ·  100% Local Offline Report", S_SUBTITLE))
            for (c in 2..10) append(emptyCell(colName(c), r, S_SUBTITLE))
        })
        merges.add("A2:J2")
        r++

        rowsXml.append(rowTag(r, 10.0) { })
        r++

        // 2. KPI Dashboard Cards (5 cards spanning A..J = 2 cols each)
        val kpiRowLabel = r
        val kpiRowVal = r + 1
        rowsXml.append(rowTag(kpiRowLabel, 19.0) {
            append(strCell("A", kpiRowLabel, "ACTIVE HABITS", S_KPI_LABEL))
            append(emptyCell("B", kpiRowLabel, S_KPI_LABEL))
            append(strCell("C", kpiRowLabel, "TOTAL CHECK-INS", S_KPI_LABEL))
            append(emptyCell("D", kpiRowLabel, S_KPI_LABEL))
            append(strCell("E", kpiRowLabel, "AVG COMPLETION", S_KPI_LABEL))
            append(emptyCell("F", kpiRowLabel, S_KPI_LABEL))
            append(strCell("G", kpiRowLabel, "BEST STREAK", S_KPI_LABEL))
            append(emptyCell("H", kpiRowLabel, S_KPI_LABEL))
            append(strCell("I", kpiRowLabel, "RUNS & KM ($totalRuns)", S_KPI_LABEL))
            append(emptyCell("J", kpiRowLabel, S_KPI_LABEL))
        })
        merges.addAll(
            listOf(
                "A$kpiRowLabel:B$kpiRowLabel",
                "C$kpiRowLabel:D$kpiRowLabel",
                "E$kpiRowLabel:F$kpiRowLabel",
                "G$kpiRowLabel:H$kpiRowLabel",
                "I$kpiRowLabel:J$kpiRowLabel"
            )
        )

        rowsXml.append(rowTag(kpiRowVal, 30.0) {
            append(numCell("A", kpiRowVal, activeCount.toDouble(), S_KPI_VALUE_DARK))
            append(emptyCell("B", kpiRowVal, S_KPI_VALUE_DARK))
            append(numCell("C", kpiRowVal, totalCheckIns.toDouble(), S_KPI_VALUE_DARK))
            append(emptyCell("D", kpiRowVal, S_KPI_VALUE_DARK))
            append(numCell("E", kpiRowVal, avgCompletion, S_KPI_VALUE_MINT))
            append(emptyCell("F", kpiRowVal, S_KPI_VALUE_MINT))
            append(strCell("G", kpiRowVal, "$bestStreak Days", S_KPI_VALUE_DARK))
            append(emptyCell("H", kpiRowVal, S_KPI_VALUE_DARK))
            append(strCell("I", kpiRowVal, String.format(Locale.ENGLISH, "%.2f km", totalKm), S_KPI_VALUE_ORANGE))
            append(emptyCell("J", kpiRowVal, S_KPI_VALUE_ORANGE))
        })
        merges.addAll(
            listOf(
                "A$kpiRowVal:B$kpiRowVal",
                "C$kpiRowVal:D$kpiRowVal",
                "E$kpiRowVal:F$kpiRowVal",
                "G$kpiRowVal:H$kpiRowVal",
                "I$kpiRowVal:J$kpiRowVal"
            )
        )
        r += 2

        rowsXml.append(rowTag(r, 14.0) { })
        r++

        // 3. Habits Table Section
        rowsXml.append(rowTag(r, 24.0) {
            append(strCell("A", r, "HABITS TRACKER  (${habits.size})", S_SECTION_HABITS))
            for (c in 2..10) append(emptyCell(colName(c), r, S_SECTION_HABITS))
        })
        merges.add("A$r:J$r")
        r++

        val habitHeaders = listOf(
            "Habit Name" to S_TH,
            "Category" to S_TH_CENTER,
            "Schedule" to S_TH_CENTER,
            "Target / Day" to S_TH_CENTER,
            "Check-Ins" to S_TH_CENTER,
            "Streak" to S_TH_CENTER,
            "Best" to S_TH_CENTER,
            "Rate %" to S_TH_CENTER,
            "Status" to S_TH_CENTER,
            "Notes" to S_TH
        )
        rowsXml.append(rowTag(r, 26.0) {
            habitHeaders.forEachIndexed { idx, (label, style) ->
                append(strCell(colName(idx + 1), r, label, style))
            }
        })
        r++

        val habitStartRow = r
        if (habitStats.isEmpty()) {
            rowsXml.append(rowTag(r, 22.0) {
                append(strCell("A", r, "No habits recorded yet.", S_CELL_TEXT_EVEN))
                for (c in 2..10) append(emptyCell(colName(c), r, S_CELL_TEXT_EVEN))
            })
            merges.add("A$r:J$r")
            r++
        } else {
            habitStats.forEachIndexed { idx, (habit, stats) ->
                val isOdd = idx % 2 == 1
                val sText = if (isOdd) S_CELL_TEXT_ODD else S_CELL_TEXT_EVEN
                val sCenter = if (isOdd) S_CELL_CENTER_ODD else S_CELL_CENTER_EVEN
                val sInt = if (isOdd) S_CELL_INT_ODD else S_CELL_INT_EVEN
                val sPct = if (isOdd) S_CELL_PCT_ODD else S_CELL_PCT_EVEN
                val sStatus = when {
                    habit.archived && isOdd -> S_CELL_STATUS_ARCH_ODD
                    habit.archived -> S_CELL_STATUS_ARCH_EVEN
                    isOdd -> S_CELL_STATUS_ACTIVE_ODD
                    else -> S_CELL_STATUS_ACTIVE_EVEN
                }

                val nameColText = if (habit.description.isNotBlank()) "${habit.name}\n${habit.description}" else habit.name
                val notesText = habit.note.ifBlank { "—" }
                val wrappedLines = max(
                    estimateWrappedLines(nameColText, 24),
                    estimateWrappedLines(notesText, 30)
                )
                val rowHeight = max(22.0, wrappedLines * 15.0 + 8.0)

                rowsXml.append(rowTag(r, rowHeight) {
                    append(strCell("A", r, nameColText, sText))
                    append(strCell("B", r, habit.displayCategory, sCenter))
                    append(strCell("C", r, habit.scheduleSummary, sCenter))
                    append(numCell("D", r, habit.dailyTargetCount.toDouble(), sInt))
                    append(numCell("E", r, stats.totalCompletedDays.toDouble(), sInt))
                    append(numCell("F", r, stats.currentStreak.toDouble(), sInt))
                    append(numCell("G", r, stats.longestStreak.toDouble(), sInt))
                    append(numCell("H", r, stats.completionRate.toDouble(), sPct))
                    append(strCell("I", r, if (habit.archived) "Archived" else "Active", sStatus))
                    append(strCell("J", r, notesText, sText))
                })
                r++
            }
            val habitEndRow = r - 1
            val sumTarget = habits.sumOf { it.dailyTargetCount }
            val sumCheckIns = habitStats.sumOf { it.second.totalCompletedDays }
            val maxCurStreak = habitStats.maxOfOrNull { it.second.currentStreak } ?: 0
            val maxBestStreak = habitStats.maxOfOrNull { it.second.longestStreak } ?: 0
            val avgRate = habitStats.map { it.second.completionRate.toDouble() }.average()
            rowsXml.append(rowTag(r, 24.0) {
                append(strCell("A", r, "TOTAL / AVERAGE", S_TOTAL_LABEL))
                append(emptyCell("B", r, S_TOTAL_LABEL))
                append(emptyCell("C", r, S_TOTAL_LABEL))
                append(formulaCell("D", r, "SUM(D$habitStartRow:D$habitEndRow)", sumTarget.toDouble(), S_TOTAL_INT))
                append(formulaCell("E", r, "SUM(E$habitStartRow:E$habitEndRow)", sumCheckIns.toDouble(), S_TOTAL_INT))
                append(formulaCell("F", r, "MAX(F$habitStartRow:F$habitEndRow)", maxCurStreak.toDouble(), S_TOTAL_INT))
                append(formulaCell("G", r, "MAX(G$habitStartRow:G$habitEndRow)", maxBestStreak.toDouble(), S_TOTAL_INT))
                append(formulaCell("H", r, "AVERAGE(H$habitStartRow:H$habitEndRow)", avgRate, S_TOTAL_PCT))
                append(strCell("I", r, "$activeCount Active", S_TOTAL_LABEL))
                append(emptyCell("J", r, S_TOTAL_LABEL))
            })
            r++
        }

        rowsXml.append(rowTag(r, 16.0) { })
        r++

        // 4. Runs & Walks Table Section
        rowsXml.append(rowTag(r, 24.0) {
            append(strCell("A", r, "RUN & WALK LOG  (${runs.size})", S_SECTION_RUNS))
            for (c in 2..10) append(emptyCell(colName(c), r, S_SECTION_RUNS))
        })
        merges.add("A$r:J$r")
        r++

        rowsXml.append(rowTag(r, 26.0) {
            append(strCell("A", r, "Title", S_TH))
            append(strCell("B", r, "Type", S_TH_CENTER))
            append(strCell("C", r, "Date", S_TH_CENTER))
            append(strCell("D", r, "Distance (km)", S_TH_CENTER))
            append(strCell("E", r, "Time", S_TH_CENTER))
            append(strCell("F", r, "Avg Pace", S_TH_CENTER))
            append(strCell("G", r, "Calories", S_TH_CENTER))
            append(strCell("H", r, "Steps", S_TH_CENTER))
            append(strCell("I", r, "GPS Pts", S_TH_CENTER))
            append(strCell("J", r, "Notes", S_TH))
        })
        r++

        val runStartRow = r
        if (runs.isEmpty()) {
            rowsXml.append(rowTag(r, 22.0) {
                append(strCell("A", r, "No runs or walks logged yet.", S_CELL_TEXT_EVEN))
                for (c in 2..10) append(emptyCell(colName(c), r, S_CELL_TEXT_EVEN))
            })
            merges.add("A$r:J$r")
            r++
        } else {
            runs.sortedByDescending { it.startedAtMillis }.forEachIndexed { idx, run ->
                val isOdd = idx % 2 == 1
                val sText = if (isOdd) S_CELL_TEXT_ODD else S_CELL_TEXT_EVEN
                val sCenter = if (isOdd) S_CELL_CENTER_ODD else S_CELL_CENTER_EVEN
                val sInt = if (isOdd) S_CELL_INT_ODD else S_CELL_INT_EVEN
                val sDec = if (isOdd) S_CELL_DEC_ODD else S_CELL_DEC_EVEN
                val title = run.note.ifBlank { if (run.mode == RunMode.INDOOR) "Walk" else "Run" }
                val dateText = Instant.ofEpochMilli(run.startedAtMillis).atZone(zoneId).format(DATE_TIME_FMT)
                val paceText = formatPaceCompact(run.avgPaceSecPerKm)
                val timeText = formatTimeCompact(run.durationSeconds)
                val height = max(22.0, estimateWrappedLines(title, 24) * 15.0 + 8.0)

                rowsXml.append(rowTag(r, height) {
                    append(strCell("A", r, title, sText))
                    append(strCell("B", r, if (run.mode == RunMode.INDOOR) "Walk" else "Run", sCenter))
                    append(strCell("C", r, dateText, sCenter))
                    append(numCell("D", r, run.distanceKm, sDec))
                    append(strCell("E", r, timeText, sCenter))
                    append(strCell("F", r, paceText, sCenter))
                    append(numCell("G", r, run.caloriesKcal.toDouble(), sInt))
                    append(numCell("H", r, run.steps.toDouble(), sInt))
                    append(numCell("I", r, run.routePoints.size.toDouble(), sInt))
                    append(strCell("J", r, if (run.routePoints.size >= 2) "GPS Tracked" else "—", sText))
                })
                r++
            }
            val runEndRow = r - 1
            val sumKm = runs.sumOf { it.distanceKm }
            val sumKcal = runs.sumOf { it.caloriesKcal }
            val sumSteps = runs.sumOf { it.steps }
            val sumPts = runs.sumOf { it.routePoints.size }
            val sessionWord = if (totalRuns == 1) "Session" else "Sessions"
            rowsXml.append(rowTag(r, 24.0) {
                append(strCell("A", r, "TOTAL", S_TOTAL_LABEL))
                append(emptyCell("B", r, S_TOTAL_LABEL))
                append(strCell("C", r, "$totalRuns $sessionWord", S_TOTAL_LABEL))
                append(formulaCell("D", r, "SUM(D$runStartRow:D$runEndRow)", sumKm, S_TOTAL_DEC))
                append(emptyCell("E", r, S_TOTAL_LABEL))
                append(emptyCell("F", r, S_TOTAL_LABEL))
                append(formulaCell("G", r, "SUM(G$runStartRow:G$runEndRow)", sumKcal.toDouble(), S_TOTAL_INT))
                append(formulaCell("H", r, "SUM(H$runStartRow:H$runEndRow)", sumSteps.toDouble(), S_TOTAL_INT))
                append(formulaCell("I", r, "SUM(I$runStartRow:I$runEndRow)", sumPts.toDouble(), S_TOTAL_INT))
                append(emptyCell("J", r, S_TOTAL_LABEL))
            })
            r++
        }

        // 5. Optional Quick Notes Section
        if (notes.isNotEmpty()) {
            rowsXml.append(rowTag(r, 16.0) { })
            r++
            rowsXml.append(rowTag(r, 24.0) {
                append(strCell("A", r, "NOTES  (${notes.size})", S_SECTION_HABITS))
                for (c in 2..10) append(emptyCell(colName(c), r, S_SECTION_HABITS))
            })
            merges.add("A$r:J$r")
            r++
            rowsXml.append(rowTag(r, 24.0) {
                append(strCell("A", r, "Title", S_TH))
                append(emptyCell("B", r, S_TH))
                append(strCell("C", r, "Content", S_TH))
                for (c in 4..8) append(emptyCell(colName(c), r, S_TH))
                append(strCell("I", r, "Updated", S_TH_CENTER))
                append(emptyCell("J", r, S_TH_CENTER))
            })
            merges.addAll(listOf("A$r:B$r", "C$r:H$r", "I$r:J$r"))
            r++
            notes.sortedByDescending { it.updatedAtMillis }.forEachIndexed { idx, note ->
                val isOdd = idx % 2 == 1
                val sText = if (isOdd) S_CELL_TEXT_ODD else S_CELL_TEXT_EVEN
                val sCenter = if (isOdd) S_CELL_CENTER_ODD else S_CELL_CENTER_EVEN
                val updated = Instant.ofEpochMilli(note.updatedAtMillis).atZone(zoneId).format(DATE_TIME_FMT)
                val height = max(
                    22.0,
                    max(estimateWrappedLines(note.title, 26), estimateWrappedLines(note.content, 58)) * 15.0 + 8.0
                )
                rowsXml.append(rowTag(r, height) {
                    append(strCell("A", r, note.title.ifBlank { "Untitled" }, sText))
                    append(emptyCell("B", r, sText))
                    append(strCell("C", r, note.content, sText))
                    for (c in 4..8) append(emptyCell(colName(c), r, sText))
                    append(strCell("I", r, updated, sCenter))
                    append(emptyCell("J", r, sCenter))
                })
                merges.addAll(listOf("A$r:B$r", "C$r:H$r", "I$r:J$r"))
                r++
            }
        }

        val lastRow = r - 1
        val mergeXml = if (merges.isEmpty()) "" else buildString {
            append("""<mergeCells count="${merges.size}">""")
            merges.forEach { append("""<mergeCell ref="$it"/>""") }
            append("</mergeCells>")
        }

        // Strict ECMA-376 CT_Worksheet child element order (Excel rejects out-of-order <dimension>!)
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>
  <dimension ref="A1:J$lastRow"/>
  <sheetViews>
    <sheetView workbookViewId="0" showGridLines="0"/>
  </sheetViews>
  <sheetFormatPr defaultRowHeight="20"/>
  <cols>
    <col min="1" max="1" width="28" customWidth="1"/>
    <col min="2" max="2" width="14" customWidth="1"/>
    <col min="3" max="3" width="18" customWidth="1"/>
    <col min="4" max="4" width="14" customWidth="1"/>
    <col min="5" max="5" width="12" customWidth="1"/>
    <col min="6" max="6" width="12" customWidth="1"/>
    <col min="7" max="7" width="12" customWidth="1"/>
    <col min="8" max="8" width="12" customWidth="1"/>
    <col min="9" max="9" width="13" customWidth="1"/>
    <col min="10" max="10" width="32" customWidth="1"/>
  </cols>
  <sheetData>
$rowsXml  </sheetData>
  $mergeXml
  <pageMargins left="0.4" right="0.4" top="0.5" bottom="0.5" header="0.2" footer="0.2"/>
  <pageSetup orientation="landscape" fitToWidth="1" fitToHeight="0" paperSize="9"/>
</worksheet>"""
    }

    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="3">
    <numFmt numFmtId="164" formatCode="0%"/>
    <numFmt numFmtId="165" formatCode="0.00"/>
    <numFmt numFmtId="166" formatCode="#,##0"/>
  </numFmts>
  <fonts count="10">
    <font><sz val="10"/><color rgb="FF111827"/><name val="Calibri"/></font>
    <font><b/><sz val="16"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><i/><sz val="10"/><color rgb="FFB7F7C2"/><name val="Calibri"/></font>
    <font><b/><sz val="8"/><color rgb="FF64748B"/><name val="Calibri"/></font>
    <font><b/><sz val="15"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="15"/><color rgb="FF16A34A"/><name val="Calibri"/></font>
    <font><b/><sz val="15"/><color rgb="FFFC4C02"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF166534"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF64748B"/><name val="Calibri"/></font>
  </fonts>
  <fills count="11">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0B0F12"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF161D22"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFFFFF"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1E293B"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF14532D"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF7C2D12"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF8FAFC"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE2E8F0"/></patternFill></fill>
  </fills>
  <borders count="3">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
    <border>
      <left style="thin"><color rgb="FF94A3B8"/></left>
      <right style="thin"><color rgb="FF94A3B8"/></right>
      <top style="medium"><color rgb="FF0F172A"/></top>
      <bottom style="medium"><color rgb="FF0F172A"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="29">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="166" fontId="4" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="5" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="6" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="7" fillId="7" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="7" fillId="8" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="7" fillId="6" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="7" fillId="6" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="5" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="9" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="5" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="9" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="166" fontId="0" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="166" fontId="0" fillId="9" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="9" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="165" fontId="0" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="165" fontId="0" fillId="9" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="8" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="8" fillId="9" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="9" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="9" fillId="9" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="10" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="166" fontId="4" fillId="10" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="4" fillId="10" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="165" fontId="4" fillId="10" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private inline fun rowTag(index: Int, height: Double, block: StringBuilder.() -> Unit): String {
        val sb = StringBuilder()
        sb.append("""    <row r="$index" ht="$height" customHeight="1">""")
        sb.block()
        sb.append("</row>\n")
        return sb.toString()
    }

    private fun strCell(col: String, row: Int, value: String, style: Int): String =
        """<c r="$col$row" t="inlineStr" s="$style"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>"""

    private fun numCell(col: String, row: Int, value: Double, style: Int): String =
        """<c r="$col$row" s="$style"><v>${formatNum(value)}</v></c>"""

    private fun formulaCell(col: String, row: Int, formula: String, cachedValue: Double, style: Int): String =
        """<c r="$col$row" s="$style"><f>$formula</f><v>${formatNum(cachedValue)}</v></c>"""

    private fun emptyCell(col: String, row: Int, style: Int): String =
        """<c r="$col$row" s="$style"/>"""

    private fun formatNum(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "0"
        return if (value == value.toLong().toDouble()) value.toLong().toString()
        else String.format(Locale.ENGLISH, "%.4f", value)
    }

    private fun colName(index1Based: Int): String = ('A' + (index1Based - 1)).toString()

    private fun estimateWrappedLines(text: String, maxCharsPerLine: Int): Int {
        if (text.isBlank()) return 1
        return text.split('\n').sumOf { line ->
            max(1, ceil(line.length.toDouble() / maxCharsPerLine).toInt())
        }
    }

    private fun formatTimeCompact(totalSeconds: Long): String {
        val hrs = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return if (hrs > 0) String.format(Locale.ENGLISH, "%dh %02dm", hrs, mins)
        else String.format(Locale.ENGLISH, "%dm %02ds", mins, secs)
    }

    private fun formatPaceCompact(secPerKm: Int): String {
        if (secPerKm <= 0 || secPerKm > 3600) return "—"
        return String.format(Locale.ENGLISH, "%d:%02d /km", secPerKm / 60, secPerKm % 60)
    }

    private fun escapeXml(input: String): String = buildString(input.length + 16) {
        input.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                '\t', '\n', '\r' -> append(ch)
                else -> if (ch.code >= 0x20) append(ch)
            }
        }
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="NOIR Dashboard" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
}
