package com.anatero.konsist.rules

/**
 * One rule of the Anatero way of building an app: what it [says] and [why] it exists. A project's own rule, made
 * with [AnateroRulesConfig.ban], may also say where to [read] more.
 * Its [id] is what [AnateroRulesConfig.off] and [AnateroRulesConfig.allow] name, so a built-in rule's id is part of
 * the public API: it is renamed only in a major version.
 */
public class AnateroRule internal constructor(
    public val id: String,
    public val says: String,
    public val why: String,
    public val read: String?,
    internal val family: Family,
)

/** One place that breaks a [rule]: [what] (a class, a function or a file) and [where] it is, as `path:line:column`. */
public class RuleViolation internal constructor(
    public val rule: AnateroRule,
    public val what: String,
    public val where: String,
    internal val path: String,
)

/** Thrown by [AnateroRules.check] in strict mode, with every broken rule in its message. */
public class AnateroRulesBroken internal constructor(
    message: String,
    public val violations: List<RuleViolation>,
) : AssertionError(message)

internal class Allowed(val name: String, val because: String)

internal enum class BuildKind { Server, OnePackage, Models }

internal class Build(val kind: BuildKind, val folder: String, val pack: String)

/**
 * How [anateroRules] reads a project. The rules are the same everywhere; what a project says here is where its
 * code is. The default is the four trees at the project's root: `apps/`, `features/`, `services/` and `libraries/`.
 */
public class AnateroRulesConfig internal constructor() {
    /** Whether a broken rule fails [AnateroRules.check]. Off, it prints a warning. Default: the system property `anatero.rules.strict=true` on the JVM that runs the check. */
    public var strict: Boolean = System.getProperty("anatero.rules.strict") == "true"

    /** The base class every ViewModel extends. */
    public var viewModelBase: String = "MVIViewModel"

    /** The network and database clients: a ViewModel and a use case never take one, and only data sources import the project's own. */
    public var clients: Set<String> = setOf("HttpClient", "ApiClient", "DatabaseProvider")

    /** Imports only the data layer may have: the network and the database. */
    public var dataImports: Set<String> = setOf("io.ktor.client.", "app.cash.sqldelight.")

    /** Imports that mean a server test starts a database. */
    public var databaseImports: Set<String> = setOf("io.zonky.", "org.testcontainers.")

    internal var layout: Layout = FourTrees("")
    internal val builds = mutableListOf<Build>()
    internal val off = mutableMapOf<String, String>()
    internal val allowed = mutableMapOf<String, MutableList<Allowed>>()
    internal val ignored = mutableSetOf<String>()
    internal val composeFree = mutableSetOf<String>()
    internal val bans = mutableListOf<Pair<AnateroRule, String>>()

    /** The code is in `apps/`, `features/`, `services/` and `libraries/` under [root], and a file's package is its folder. */
    public fun fourTrees(root: String = "") {
        layout = FourTrees(root)
    }

    /**
     * The code is in `apps/`, `ui/`, `presentation/`, `domain/`, `data/` and `libraries/` under [root], one module per
     * area in each, so several UIs draw the same ViewModels. Packages don't follow the folders: [packages] names each
     * layer's package prefix, and a use case is in a `domain` package under the data layer's.
     *
     * ```kotlin
     * layered {
     *     apps = "com.example.apps"
     *     ui = "com.example.ui"
     *     presentation = "com.example.presentation"
     *     data = "com.example.data"
     * }
     * ```
     */
    public fun layered(root: String = "", packages: LayeredPackages.() -> Unit) {
        val named = LayeredPackages().apply(packages)
        val missing = listOf("apps" to named.apps, "ui" to named.ui, "presentation" to named.presentation, "data" to named.data)
            .filter { it.second.isBlank() }.map { it.first }
        require(missing.isEmpty()) { "layered() needs the package of every layer: set $missing." }
        layout = Layered(root, named)
    }

    /**
     * A library's own repository, at [root] (the project itself by default): no layers, so only the rules about what a
     * class is, none of which asks for a DI annotation. The library imports no DI framework, except in an adapter
     * module named `<library>-<framework>`, and keeps its fakes in a module named `<library>-testing`.
     */
    public fun library(root: String = "") {
        layout = LibraryRepo(root)
    }

    /** A server in [folder]: repositories are `Pg<Interface>`, fakes stay in tests, fast tests start no database. */
    public fun server(folder: String) {
        builds += Build(BuildKind.Server, folder.trimEnd('/'), "")
    }

    /** Every file under [folder] is in [pack] (test fakes in `.fakes`). */
    public fun onePackage(folder: String, pack: String) {
        builds += Build(BuildKind.OnePackage, folder.trimEnd('/'), pack)
    }

    /** [folder] holds only models every other build includes: nothing of the project outside [pack], no Compose, Koin or Ktor. */
    public fun models(folder: String, pack: String) {
        builds += Build(BuildKind.Models, folder.trimEnd('/'), pack)
    }

    /** Folders that import no Compose, beside the layout's own: an app drawn by SwiftUI or React. */
    public fun noCompose(vararg folders: String) {
        composeFree += folders.map { it.trim('/') + "/" }
    }

    /** Turns [rules] off, by id, and says why. */
    public fun off(vararg rules: String, because: String) {
        require(because.isNotBlank()) { "off(${rules.joinToString()}) needs a reason." }
        rules.forEach { off[it] = because }
    }

    /**
     * Keeps [names] as reviewed exceptions to [rule], and says why. A name is a class, a function or a file without
     * `.kt`; one with a `/` is a folder or a file from the project's root. An exception that no longer breaks its rule
     * fails, so the list only shrinks.
     */
    public fun allow(rule: String, vararg names: String, because: String) {
        require(because.isNotBlank()) { "allow(\"$rule\", ${names.joinToString()}) needs a reason." }
        allowed.getOrPut(rule) { mutableListOf() } += names.map { Allowed(it.trim('/'), because) }
    }

    /**
     * Leaves every file under [paths] unchecked. Each is a folder like `legacy/`, from the project's root, or from the
     * layout's root when that is outside the project, or an absolute path; `..` is allowed.
     */
    public fun ignore(vararg paths: String) {
        ignored += paths.map { it.trimEnd('/', '\\') }
    }

    /**
     * A rule of this project's own: nothing imports [imported] (a name, or a package ending in a dot). [read] says
     * where to read more, such as the project's own docs, and is printed with the rule when it is broken. [id] must
     * be the project's own: one of a built-in rule or of another ban is refused.
     */
    public fun ban(id: String, imported: String, says: String, why: String, read: String? = null) {
        require(id !in BUILT_IN) { "ban(\"$id\"): $id is a built-in rule. A project's own rule needs an id of its own." }
        require(bans.none { it.first.id == id }) { "ban(\"$id\"): another ban already has this id." }
        bans += AnateroRule(id, says, why, read, Family.Project) to imported
    }
}

/** The package prefix of each layer of [AnateroRulesConfig.layered]. Every one must be set. */
public class LayeredPackages internal constructor() {
    /** The apps' package prefix, such as `com.example.apps`. */
    public var apps: String = ""

    /** The UI modules' package prefix: a module under `ui/` outside it is a shared UI library. */
    public var ui: String = ""

    /** The ViewModels' package prefix: each area's ViewModels are in `<presentation>.<area>`. */
    public var presentation: String = ""

    /** The data layer's package prefix: its use cases are in a `domain` package under it. */
    public var data: String = ""
}

private val BUILT_IN: Set<String> by lazy { Catalog(FourTrees(""), "", emptyList()).rules.map { it.id }.toSet() }

/** The Anatero rules over one project, read with Konsist: no compile, only the sources. */
public class AnateroRules internal constructor(private val config: AnateroRulesConfig) {
    private val catalog = Catalog(config.layout, config.viewModelBase, config.bans.map { it.first })

    private val active: List<AnateroRule> = catalog.rules.filter { rule ->
        when (rule) {
            catalog.packageIsPath -> config.layout.packageIsPath
            catalog.viewModelsInPresentation -> config.layout.viewModels != null
            catalog.koinModules -> config.layout.koin
            catalog.screensInUi -> config.layout.screens != null
            catalog.composeInUi -> config.layout.composeFree.isNotEmpty() || config.composeFree.isNotEmpty()
            catalog.onePackage -> config.builds.any { it.kind == BuildKind.OnePackage }
            catalog.modelsOnly -> config.builds.any { it.kind == BuildKind.Models }
            else -> when (rule.family) {
                Family.Server -> config.builds.any { it.kind == BuildKind.Server }
                else -> rule.family in config.layout.families
            }
        }
    }

    init {
        val known = active.map { it.id }.toSet()
        (config.off.keys + config.allowed.keys).filterNot { it in known }.let { unknown ->
            require(unknown.isEmpty()) { "Not a rule of the ${config.layout.name} layout: $unknown. The rules: ${known.sorted()}" }
        }
    }

    /** Every rule that is on. */
    public val rules: List<AnateroRule> get() = active.filterNot { it.id in config.off }

    /** Every place that breaks a rule, the allowed ones left out, and every allowed one that no longer breaks its rule. */
    public fun violations(): List<RuleViolation> {
        val on = rules.map { it.id }.toSet()
        val found = Checker(config, catalog).violations().filter { it.rule.id in on }.distinctBy { Triple(it.rule.id, it.what, it.path) }
        val used = mutableSetOf<Allowed>()
        val kept = found.filterNot { violation ->
            val match = config.allowed[violation.rule.id].orEmpty().filter { it.covers(violation) }
            used += match
            match.isNotEmpty()
        }
        val stale = config.allowed.filterKeys { it in on }.flatMap { (rule, exceptions) ->
            exceptions.filterNot { it in used }.map { RuleViolation(catalog.exceptions, "allow(\"$rule\", \"${it.name}\")", "it no longer breaks the rule: remove it", "") }
        }
        return kept + if (catalog.exceptions.id in on) stale else emptyList()
    }

    /**
     * Checks every rule. Broken rules throw [AnateroRulesBroken] in strict mode and print a warning otherwise, each
     * with the rule, why it exists and the places that break it.
     */
    public fun check() {
        val violations = violations()
        if (violations.isEmpty()) return
        val message = report(violations)
        if (config.strict) throw AnateroRulesBroken(message, violations)
        System.err.println("warning: $message")
    }
}

private fun Allowed.covers(violation: RuleViolation): Boolean =
    if ('/' in name) "/${violation.path}".let { it.startsWith("/$name/") || it.removeSuffix(".kt") == "/$name" } else name == violation.what

/**
 * The Anatero rules for the project this test runs in.
 *
 * ```kotlin
 * class AnateroRulesTest {
 *     @Test fun `the code follows the Anatero rules`() = anateroRules { strict = true }.check()
 * }
 * ```
 */
public fun anateroRules(configure: AnateroRulesConfig.() -> Unit = {}): AnateroRules =
    AnateroRules(AnateroRulesConfig().apply(configure))

internal fun report(violations: List<RuleViolation>): String = buildString {
    val byRule = violations.groupBy { it.rule }
    appendLine("${byRule.size} Anatero rule${if (byRule.size == 1) "" else "s"} broken (com.anatero.kmp:konsist-rules).")
    byRule.forEach { (rule, broken) ->
        appendLine()
        appendLine("[${rule.id}] ${rule.says}")
        appendLine("  Why: ${rule.why}")
        rule.read?.let { appendLine("  Read: $it") }
        broken.forEach { appendLine("  - ${it.what}  ${it.where}") }
    }
    appendLine()
    append(
        "Fix the code. A rule is never silenced where it is broken: to keep one place as it is, a person adds " +
            "allow(\"<rule>\", \"<name>\", because = \"...\") to the rules test and says why in the pull request.",
    )
}
