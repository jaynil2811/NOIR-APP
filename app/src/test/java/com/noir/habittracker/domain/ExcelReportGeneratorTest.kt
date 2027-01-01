package com.noir.habittracker.domain

import com.noir.habittracker.domain.backup.ExcelReportGenerator
import com.noir.habittracker.domain.model.Habit
import com.noir.habittracker.domain.model.HabitCategory
import com.noir.habittracker.domain.model.HabitCompletion
import com.noir.habittracker.domain.model.QuickNote
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipInputStream

class ExcelReportGeneratorTest {

    @Test
    fun `generates valid single-sheet xlsx with dashboard borders wrapText and formulas`() {
        val today = LocalDate.of(2026, 12, 31)
        val habits = listOf(
            Habit(
                id = 1L,
                name = "Morning Run",
                description = "Outdoor cardio & breathing",
                note = "Warm up 5 min first & stretch calves",
                category = HabitCategory.FITNESS,
                dailyTargetCount = 1,
                createdAtEpochDay = today.minusDays(5).toEpochDay()
            ),
            Habit(
                id = 2L,
                name = "Water Intake",
                description = "Hydration check",
                note = "Drink evenly through the day",
                category = HabitCategory.HEALTH,
                dailyTargetCount = 3,
                createdAtEpochDay = today.minusDays(3).toEpochDay()
            )
        )
        val completions = listOf(
            HabitCompletion(habitId = 1L, dateEpochDay = today.toEpochDay(), count = 1),
            HabitCompletion(habitId = 2L, dateEpochDay = today.toEpochDay(), count = 3)
        )
        val notes = listOf(
            QuickNote(id = 1L, title = "Weekly Focus", content = "Stay consistent & rest on Sunday")
        )
        val runs = listOf(
            RunSession(
                id = 1L,
                mode = RunMode.OUTDOOR,
                startedAtMillis = 1798700000000L,
                durationSeconds = 1800L,
                distanceMeters = 5240.0,
                caloriesKcal = 340,
                steps = 6100,
                avgPaceSecPerKm = 343,
                routePoints = listOf(RoutePoint(28.6139, 77.2090), RoutePoint(28.6239, 77.2190)),
                note = "Evening 5K"
            )
        )

        val bytes = ExcelReportGenerator.generateWorkbookBytes(
            habits = habits,
            completions = completions,
            notes = notes,
            runs = runs,
            today = today,
            zoneId = ZoneId.of("Asia/Kolkata")
        )
        assertTrue("XLSX must be non-empty", bytes.size > 1500)

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }

        // Required OOXML package structure
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))

        // Single-sheet workbook
        val workbook = entries.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("NOIR Dashboard"))

        // Formatting: borders + text wrapping
        val styles = entries.getValue("xl/styles.xml")
        assertTrue(styles.contains("""wrapText="1""""))
        assertTrue(styles.contains("""style="thin""""))
        assertTrue(styles.contains("""style="medium""""))

        // Strict ECMA-376 CT_Worksheet child element order check + real XML DOM parse for every part
        val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val builder = factory.newDocumentBuilder()
        for ((name, xmlText) in entries) {
            builder.parse(ByteArrayInputStream(xmlText.toByteArray(Charsets.UTF_8)))
            assertTrue("Non-empty XML part $name", xmlText.isNotBlank())
        }

        val sheetDoc = builder.parse(ByteArrayInputStream(entries.getValue("xl/worksheets/sheet1.xml").toByteArray(Charsets.UTF_8)))
        val childTags = mutableListOf<String>()
        val nodes = sheetDoc.documentElement.childNodes
        for (i in 0 until nodes.length) {
            val n = nodes.item(i)
            if (n.nodeType == org.w3c.dom.Node.ELEMENT_NODE) childTags.add(n.localName)
        }
        val expectedOrder = listOf(
            "sheetPr", "dimension", "sheetViews", "sheetFormatPr",
            "cols", "sheetData", "mergeCells", "pageMargins", "pageSetup"
        )
        assertTrue(
            "CT_Worksheet elements MUST match strict ECMA-376 order, got $childTags",
            childTags == expectedOrder
        )

        // Content & cached formula values
        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("HABITS TRACKER"))
        assertTrue(sheet.contains("RUN &amp; WALK LOG"))
        assertTrue(sheet.contains("Morning Run"))
        assertTrue(sheet.contains("Water Intake"))
        assertTrue(sheet.contains("Evening 5K"))
        assertTrue(sheet.contains("Weekly Focus"))
        assertTrue(sheet.contains("SUM("))
        assertTrue(sheet.contains("AVERAGE("))
        assertTrue(sheet.contains("1 Session"))
        assertTrue(sheet.contains("<v>5.2400</v>"))
        assertTrue(sheet.contains("<mergeCells"))
    }
}
