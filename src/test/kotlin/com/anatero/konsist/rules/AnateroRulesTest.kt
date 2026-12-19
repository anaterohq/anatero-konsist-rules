package com.anatero.konsist.rules

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private const val FIXTURES = "fixtures"

class AnateroRulesTest {
    private fun good(configure: AnateroRulesConfig.() -> Unit = {}) = anateroRules { fourTrees("$FIXTURES/good"); configure() }
    private fun bad(configure: AnateroRulesConfig.() -> Unit = {}) = anateroRules { fourTrees("$FIXTURES/bad"); configure() }

    private fun layered(configure: AnateroRulesConfig.() -> Unit = {}) = anateroRules {
        layered("$FIXTURES/layered") {
            apps = "com.example.app"
            ui = "com.example.features"
            presentation = "com.example.presentation"
            data = "com.example.services.api"
        }
        clients = setOf("ExampleApi", "HttpClient")
        noCompose("$FIXTURES/layered/apps/native")
        configure()
    }

    private fun builds(configure: AnateroRulesConfig.() -> Unit = {}) = anateroRules {
        fourTrees("$FIXTURES/none")
        server("$FIXTURES/server/backend")
        onePackage("$FIXTURES/server/backend", "com.example.server")
        models("$FIXTURES/server/shared", "com.example.shared")
        configure()
    }

    private fun library(configure: AnateroRulesConfig.() -> Unit = {}) = anateroRules { library("$FIXTURES/library"); configure() }

    private fun AnateroRules.broken(): Map<String, List<String>> =
        violations().groupBy({ it.rule.id }, { it.what }).mapValues { it.value.sorted() }.toSortedMap()

    private fun AnateroRules.broken(rule: String) = broken()[rule].orEmpty()

    private val fourTrees = sortedMapOf(
        "calls-go-down" to listOf("DefaultBoardRepository", "SortBoardUseCase"),
        "client-in-sources" to listOf("BoardScreen"),
        "data-in-services" to listOf("Network"),
        "data-packages" to listOf("BoardRemoteDataSource", "FeatureLocalDataSource", "NoteRepository"),
        "exceptions" to listOf("PlainViewModel"),
        "file-names" to listOf("Renamed"),
        "implementations" to listOf("DefaultBoardRepository", "DefaultNoteRepository", "LonelyRepository", "NoteRepositoryImpl", "RealNoteRepository"),
        "injected-dispatchers" to listOf("EagerViewModel"),
        "koin-modules" to listOf("BareModule", "Notes", "WideModule"),
        "layers" to listOf("Crossing", "Modules", "Shared"),
        "load-not-init" to listOf("EagerViewModel"),
        "logical-edges" to listOf("BoardScreen"),
        "navigation-lambdas" to listOf("BoardScreen"),
        "no-global-scope" to listOf("Loose"),
        "no-objects" to listOf("Clock", "Counter", "Formatter", "Sizes"),
        "no-println" to listOf("Loose"),
        "no-raw-type" to listOf("BoardScreen"),
        "no-result" to listOf("BoardRepository"),
        "no-service-locator" to listOf("Located", "Loose"),
        "no-ui-text" to listOf("BoardScreen"),
        "one-door" to listOf("AllowedViewModel", "DoorsViewModel", "GreedyViewModel", "PlainViewModel", "SuppressedViewModel"),
        "one-screen-per-file" to listOf("OtherScreen", "SettingsScreen"),
        "package-is-path" to listOf("Elsewhere", "Flat", "Hidden", "Wrong"),
        "routes-serializable" to listOf("Board"),
        "screen-collects" to listOf("BoardScreen"),
        "screen-one-door" to listOf("BoardScreen"),
        "screen-shape" to listOf("BoardScreen", "PanelContent", "TasksScreen"),
        "screen-view-model" to listOf("BoardScreen", "Panel"),
        "screens-in-ui" to listOf("SettingsScreen"),
        "sources-stay-in-data" to listOf("BoardScreen"),
        "state-value" to listOf("EagerViewModel"),
        "ui-event" to listOf("EagerUiEvent"),
        "ui-state" to listOf("BodyUiState", "EagerUiState", "StatusUiState", "TapUiState"),
        "use-cases" to listOf("AbstractUseCase", "MisplacedUseCase", "SingletonUseCase", "UnboundUseCase"),
        "view-model-dependencies" to listOf("GreedyViewModel", "ProvidedViewModel", "ReportingViewModel", "SourcedViewModel", "TitledViewModel"),
        "view-model-types" to listOf("GreedyViewModel", "LooseViewModel"),
        "view-models" to listOf("AllowedViewModel", "PlainViewModel", "SuppressedViewModel"),
    )

    private val layers = sortedMapOf(
        "client-in-sources" to listOf("Upward"),
        "compose-in-ui" to listOf("Drawn", "Native"),
        "data-in-services" to listOf("Wire"),
        "layers" to listOf("Sideways", "Upward"),
        "no-raw-type" to listOf("Big"),
        "one-screen-per-file" to listOf("LoadingScreen"),
        "screens-in-ui" to listOf("LoadingScreen"),
        "sources-stay-in-data" to listOf("Wire"),
        "use-cases" to listOf("LocalUseCase"),
        "view-model-dependencies" to listOf("OnlineViewModel"),
        "view-models-in-presentation" to listOf("StrayViewModel"),
    )

    private val server = sortedMapOf(
        "database-tests" to listOf("SlowTest"),
        "fakes-in-tests" to listOf("FakeNoteRepository"),
        "models-only" to listOf("Leaky", "Wired"),
        "one-package" to listOf("Other"),
        "pg-repositories" to listOf("FakeNoteRepository", "TaskRepository"),
        "server-data-sources" to listOf("HttpPushDataSource"),
        "server-use-cases" to listOf("SendPushUseCase"),
    )

    private val library = sortedMapOf(
        "implementations" to listOf("FakeNoteLocalDataSource"),
        "no-di" to listOf("Graph", "Wired"),
        "screen-view-model" to listOf("ArchiveScreen"),
    )

    @Test
    fun `a project in the layout breaks nothing`() {
        assertEquals(emptyMap(), good().broken())
        good { strict = true }.check()
    }

    @Test
    fun `the four trees - each rule names what breaks it`() = assertEquals(fourTrees, bad().broken())

    @Test
    fun `layers - the same rules, with the places of a layered project`() = assertEquals(layers, layered().broken())

    @Test
    fun `a server, a one-package build and a models build`() = assertEquals(server, builds().broken())

    @Test
    fun `every rule has a project that breaks it`() {
        val rules = (bad().rules + layered().rules + builds().rules + library().rules).map { it.id }.toSortedSet()
        assertEquals(rules, (fourTrees.keys + layers.keys + server.keys + library.keys).toSortedSet())
    }

    @Test
    fun `a library's own repository gets the rules about what a class is, and this one follows them`() {
        val own = anateroRules { library(); ignore(FIXTURES) }
        assertTrue(own.rules.none { it.id in setOf("layers", "package-is-path", "data-in-services", "pg-repositories") })
        assertTrue(own.rules.any { it.id == "no-objects" } && own.rules.any { it.id == "one-door" })
        assertEquals(emptyMap(), own.broken())
        assertEquals(fourTrees["no-objects"], anateroRules { library(); ignore("$FIXTURES/good", "$FIXTURES/layered", "$FIXTURES/server", "$FIXTURES/library") }.broken("no-objects"))
    }

    @Test
    fun `a library - no rule asks for a DI annotation, no DI framework outside its adapter, fakes only in a -testing module`() {
        assertEquals(library, library().broken())
        val asks = listOf("@KoinViewModel", "@Factory", "@Single", "koinMviViewModel", "Koin gives")
        assertEquals(emptyList(), library().rules.filter { rule -> asks.any { it in rule.says || it in rule.why } }.map { it.id })
        assertTrue(library().rules.none { it.id == "koin-modules" } && bad().rules.none { it.id == "no-di" })
    }

    @Test
    fun `an exception is named with its reason, by name or by folder`() {
        assertEquals(listOf("PlainViewModel", "SuppressedViewModel"), bad { allow("view-models", "AllowedViewModel", because = "a test") }.broken("view-models"))
        assertEquals(emptyList(), bad { allow("view-models", "$FIXTURES/bad/features/notes", because = "a test") }.broken("view-models"))
        assertFailsWith<IllegalArgumentException> { bad { allow("view-models", "AllowedViewModel", because = " ") } }
        assertFailsWith<IllegalArgumentException> { bad { off("view-models", because = "") } }
    }

    @Test
    fun `an exception that no longer breaks its rule fails, and so does a Suppress`() {
        val stale = bad { allow("view-models", "NotesViewModel", because = "it once broke the rule") }
        assertEquals(listOf("PlainViewModel", "allow(\"view-models\", \"NotesViewModel\")"), stale.broken("exceptions"))
        assertTrue("SuppressedViewModel" in bad().broken("view-models"))
    }

    @Test
    fun `off and ignore silence what they name, and a rule that isn't one is refused`() {
        assertEquals(emptyList(), bad { off("view-models", because = "a test") }.broken("view-models"))
        assertTrue(bad { off("view-models", because = "a test") }.rules.none { it.id == "view-models" })
        assertEquals(emptyList(), bad { ignore("$FIXTURES/bad/features/notes") }.broken("view-models"))
        assertFailsWith<IllegalArgumentException> { bad { allow("view-model", "PlainViewModel", because = "a typo") } }
        assertFailsWith<IllegalArgumentException> { bad { off("view-models-in-presentation", because = "not a rule of the four trees") } }
    }

    @Test
    fun `a project bans an import of its own`() {
        val banned = bad { ban("no-raw-client", "io.ktor.client.", "Nothing imports Ktor's client.", "The API client wraps it.", "CLAUDE.md") }
        assertEquals(listOf("Network"), banned.broken("no-raw-client"))
        assertTrue(banned.rules.any { it.id == "no-raw-client" })
    }

    @Test
    fun `a ban can't take the id of a built-in rule or of another ban`() {
        val clash = assertFailsWith<IllegalArgumentException> { bad { ban("no-println", "kotlin.io.", "No kotlin.io.", "A test.") } }
        assertTrue("no-println is a built-in rule" in clash.message.orEmpty(), clash.message)
        assertFailsWith<IllegalArgumentException> {
            bad {
                ban("no-raw-client", "io.ktor.client.", "Nothing imports Ktor's client.", "The API client wraps it.")
                ban("no-raw-client", "okhttp3.", "Nothing imports OkHttp.", "The API client wraps it.")
            }
        }
    }

    @Test
    fun `layered names each layer's package, and every one must be set`() {
        val missing = assertFailsWith<IllegalArgumentException> { anateroRules { layered { apps = "com.example.app"; ui = "com.example.features" } } }
        assertTrue("[presentation, data]" in missing.message.orEmpty(), missing.message)
    }

    @Test
    fun `package-is-path reads nested modules and a module folder named kotlin`() {
        assertEquals(emptyList(), good().broken("package-is-path"))
        assertTrue("Flat" in bad().broken("package-is-path"))
    }

    @Test
    fun `a program's main may be suspend, public or internal`() = assertEquals(emptyList(), good().broken("no-println"))

    @Test
    fun `ignore takes paths outside the project, from the layout's root or with dot-dots`() {
        val outside = Files.createTempDirectory("konsist-rules").toFile()
        try {
            File("$FIXTURES/library").copyRecursively(outside)
            assertEquals(listOf("Graph", "Wired"), anateroRules { library(outside.path) }.broken("no-di"))
            assertEquals(listOf("Wired"), anateroRules { library(outside.path); ignore("notes-koin/") }.broken("no-di"))
            assertEquals(listOf("Wired"), anateroRules { library(outside.path); ignore(File(outside, "notes-koin").path) }.broken("no-di"))
            val climbing = File(outside, "notes-koin").relativeTo(File("").absoluteFile).path
            assertEquals(listOf("Wired"), anateroRules { library(outside.path); ignore(climbing) }.broken("no-di"))
        } finally {
            outside.deleteRecursively()
        }
    }

    @Test
    fun `rule texts say what the checks do, and name nothing of one app`() {
        val every = (bad().rules + layered().rules + builds().rules + library().rules).associateBy { it.id }
        assertTrue("companion object" in every.getValue("no-objects").says)
        assertTrue("Every data source interface is a <Thing>RemoteDataSource" in every.getValue("data-packages").says)
        assertTrue("public or internal" in every.getValue("file-names").says)
        assertTrue("sources/ folder" in every.getValue("client-in-sources").says)
        assertTrue("GlobalContext" in every.getValue("no-service-locator").says)
        assertTrue("its body" in every.getValue("ui-state").says)
        val private = listOf("OfflineException", "ReasonException", "sign-in", "navigate()")
        assertEquals(emptyList(), every.values.filter { rule -> private.any { it in rule.says || it in rule.why } }.map { it.id })
    }

    @Test
    fun `strict fails with every rule's reason, and the default only warns`() {
        val failure = assertFailsWith<AnateroRulesBroken> { bad { strict = true }.check() }
        assertEquals(fourTrees.size, failure.violations.map { it.rule.id }.distinct().size)
        val message = failure.message.orEmpty()
        assertTrue("[view-models] A <Name>ViewModel is a @KoinViewModel class that extends MVIViewModel." in message)
        assertTrue("Why: " in message && "Read:" !in message)
        assertTrue(Regex("PlainViewModel  .*/PlainViewModel\\.kt:3:1").containsMatchIn(message), message)
        assertTrue("@Suppress" !in message.substringAfterLast("Fix the code."))
        bad { strict = false }.check()
    }

    @Test
    fun `comments and strings are not code`() {
        val source = "val a = \"println(1) \${b(\"x\")} // no\" // GlobalScope\n/* uiState.value /* nested */ */ val c = 'x' + \"\"\"raw \"q\" text\"\"\""
        assertEquals("val a = \"\${b(\"\")}\" \n val c = '' + \"\"\"\"\"\"", strip(source, strings = false))
        assertEquals("val a = \"println(1) \${b(\"x\")} // no\" \n val c = 'x' + \"\"\"raw \"q\" text\"\"\"", strip(source, strings = true))
    }
}
