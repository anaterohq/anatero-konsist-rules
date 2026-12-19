package com.anatero.konsist.rules

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

private const val START = "<!-- rules:start: written by ReadmeTest, run ./gradlew test -PupdateReadme=true after changing a rule -->"
private const val END = "<!-- rules:end -->"

class ReadmeTest {

    private fun everyRule(): List<AnateroRule> {
        val fourTrees = anateroRules { fourTrees("fixtures/good") }.rules
        val layered = anateroRules {
            layered("fixtures/layered") {
                apps = "com.example.app"
                ui = "com.example.features"
                presentation = "com.example.presentation"
                data = "com.example.services.api"
            }
        }.rules
        val builds = anateroRules {
            fourTrees("fixtures/none")
            server("fixtures/server/backend")
            onePackage("fixtures/server/backend", "com.example.server")
            models("fixtures/server/shared", "com.example.shared")
        }.rules
        return (fourTrees + layered + builds + library()).distinctBy { it.id }
    }

    private fun library(): List<AnateroRule> = anateroRules { library("fixtures/library") }.rules

    private fun section(): String = buildString {
        appendLine(START)
        val order = listOf(Family.Mvi, Family.Screens, Family.Code, Family.Layout, Family.Library, Family.Server, Family.Project)
        val every = everyRule()
        every.groupBy { it.family }.toSortedMap(compareBy { order.indexOf(it) }).forEach { (family, rules) ->
            appendLine()
            appendLine("### ${family.title}")
            appendLine()
            appendLine("| Rule | What it asks | Why |")
            appendLine("|---|---|---|")
            rules.forEach { appendLine("| `${it.id}` | ${it.says.cell()} | ${it.why.cell()} |") }
            if (family == Family.Library) {
                val worded = every.associateBy { it.id }
                appendLine()
                appendLine("In `library()`, no rule asks for a DI annotation, `koin-modules` is off, and these rules read:")
                appendLine()
                appendLine("| Rule | What it asks | Why |")
                appendLine("|---|---|---|")
                library().filter { it.says != worded.getValue(it.id).says }.forEach { appendLine("| `${it.id}` | ${it.says.cell()} | ${it.why.cell()} |") }
            }
        }
        appendLine()
        append(END)
    }

    private val Family.title: String
        get() = when (this) {
            Family.Mvi -> "MVI"
            Family.Screens -> "Screens"
            Family.Code -> "Code"
            Family.Layout -> "Layout"
            Family.Library -> "Libraries"
            Family.Server -> "Server"
            Family.Project -> "Exceptions"
        }

    private fun String.cell() = replace("|", "\\|").replace("<", "&lt;").replace(">", "&gt;").replace("\n", " ")

    @Test
    fun `the README lists every rule as the code words it`() {
        val readme = File("README.md")
        val text = readme.readText()
        val start = text.indexOf(START)
        val end = text.indexOf(END)
        check(start >= 0 && end > start) { "README.md has no rules section between $START and $END" }
        val current = text.substring(start, end + END.length)
        val wanted = section()
        if (System.getProperty("updateReadme") == "true") {
            readme.writeText(text.replace(current, wanted))
            return
        }
        assertEquals(wanted, current, "The rules changed: run ./gradlew test -PupdateReadme=true and commit README.md.")
    }
}
