package com.anatero.konsist.rules

internal enum class Family { Mvi, Code, Screens, Layout, Library, Server, Project }

internal enum class Role { App, Feature, Service, Ui, UiLibrary, Presentation, Domain, Data, Library }

/**
 * Where a project keeps its code. Every rule is the same in each; only the places differ. A set that is null means
 * "anywhere".
 */
internal sealed class Layout {
    abstract val name: String
    abstract val trees: Map<String, Role>
    abstract val families: Set<Family>
    abstract val screens: Set<Role>?
    abstract val viewModels: Set<Role>?
    abstract val useCases: Set<Role>?
    abstract val data: Set<Role>?
    abstract val network: Set<Role>?
    abstract val composeFree: Set<Role>
    abstract val aboveData: Set<Role>
    abstract val screenModules: Set<Role>?
    abstract val ui: Set<Role>?
    abstract val appDi: Boolean
    abstract val koin: Boolean
    abstract val packageIsPath: Boolean
    abstract val words: Words
    open val viewModelPackage: String? = null
    open val testingSuffix: String? = null

    open fun role(tree: Role, pack: String): Role = tree
    abstract fun importsUp(role: Role, tree: String, module: String, pack: String, imports: List<String>): Boolean
}

/** How a layout words the rules that name its folders. */
internal class Words(
    val screens: String,
    val viewModels: String,
    val useCases: String,
    val data: String,
    val network: String,
    val compose: String,
    val sources: String,
    val layers: String,
)

internal class FourTrees(root: String) : Layout() {
    private val base = root.trim('/').let { if (root.startsWith("/")) "/$it" else it }
    private fun tree(name: String) = if (base.isEmpty()) name else "$base/$name"

    override val name = "four trees"
    override val trees = mapOf(tree("apps") to Role.App, tree("features") to Role.Feature, tree("services") to Role.Service, tree("libraries") to Role.Library)
    override val families = setOf(Family.Mvi, Family.Code, Family.Screens, Family.Layout, Family.Project)
    override val screens = setOf(Role.Feature)
    override val viewModels: Set<Role>? = null
    override val useCases: Set<Role>? = null
    override val data = setOf(Role.Service)
    override val network = setOf(Role.Service)
    override val composeFree = emptySet<Role>()
    override val aboveData = setOf(Role.Feature, Role.Library)
    override val screenModules = setOf(Role.Feature)
    override val ui = setOf(Role.App, Role.Feature, Role.Library)
    override val appDi = true
    override val koin = true
    override val packageIsPath = true
    override val words = Words(
        screens = "features/",
        viewModels = "features/",
        useCases = "a domain package",
        data = "services/",
        network = "services/ and the app's di/",
        compose = "Nothing in the folders named with noCompose() imports Compose.",
        sources = "Nothing in features/ or libraries/ imports from a .sources package: they call repositories.",
        layers = "A feature never imports another feature, a service never a feature, a library never a feature or a service.",
    )

    override fun importsUp(role: Role, tree: String, module: String, pack: String, imports: List<String>): Boolean {
        val root = pack.rootBefore(tree) ?: return false
        val own = pack.removePrefix("$root.$tree.").substringBefore('.')
        return imports.filter { it.startsWith("$root.") }.map { it.removePrefix("$root.") }.any { import ->
            when (role) {
                Role.Feature -> import.startsWith("features.") && import.removePrefix("features.").substringBefore('.') != own
                Role.Service -> import.startsWith("features.")
                Role.Library -> import.startsWith("features.") || import.startsWith("services.")
                else -> false
            }
        }
    }
}

internal class Layered(root: String, private val packages: LayeredPackages) : Layout() {
    private val base = root.trim('/').let { if (root.startsWith("/")) "/$it" else it }
    private fun tree(name: String) = if (base.isEmpty()) name else "$base/$name"

    override val name = "layers"
    override val trees = mapOf(
        tree("apps") to Role.App, tree("ui") to Role.Ui, tree("presentation") to Role.Presentation,
        tree("domain") to Role.Domain, tree("data") to Role.Data, tree("libraries") to Role.Library,
    )
    override val families = setOf(Family.Mvi, Family.Code, Family.Screens, Family.Layout, Family.Project)
    override val screens = setOf(Role.Ui)
    override val viewModels = setOf(Role.Presentation)
    override val useCases = setOf(Role.Domain)
    override val data = setOf(Role.Data)
    override val network = setOf(Role.Data, Role.Library)
    override val composeFree = setOf(Role.Presentation, Role.Domain, Role.Data, Role.Library)
    override val aboveData = setOf(Role.App, Role.Ui, Role.UiLibrary, Role.Presentation, Role.Domain)
    override val screenModules = setOf(Role.Ui)
    override val ui = setOf(Role.App, Role.Ui, Role.UiLibrary)
    override val appDi = false
    override val koin = true
    override val packageIsPath = false
    override val viewModelPackage = packages.presentation
    override val words = Words(
        screens = "ui/",
        viewModels = "presentation/<area>, in ${packages.presentation}.<area>",
        useCases = "domain/<area>, in a domain package",
        data = "data/",
        network = "data/ and libraries/",
        compose = "Nothing in presentation/, domain/, data/ or libraries/ imports Compose, and neither does an app drawn without it.",
        sources = "Nothing in apps/, ui/, presentation/ or domain/ imports from a .sources package: they call repositories.",
        layers = "Calls only go down: apps → ui → presentation → domain → data → libraries. A presentation module never uses another one, a repository never a use case.",
    )

    override fun role(tree: Role, pack: String): Role =
        if (tree == Role.Ui && !pack.startsWith("${packages.ui}.") && pack != packages.ui) Role.UiLibrary else tree

    override fun importsUp(role: Role, tree: String, module: String, pack: String, imports: List<String>): Boolean {
        val above = listOf("${packages.ui}.", "${packages.apps}.", "${packages.presentation}.")
        val area = module.substringAfterLast('/').replace("-", "")
        return imports.any { import ->
            when (role) {
                Role.Presentation -> import.startsWith("${packages.ui}.") || import.startsWith("${packages.apps}.") ||
                    (import.startsWith("${packages.presentation}.") && !import.startsWith("${packages.presentation}.$area."))
                Role.Domain, Role.Library -> above.any(import::startsWith)
                Role.Data -> above.any(import::startsWith) || (import.startsWith("${packages.data}.") && ".domain." in import)
                else -> false
            }
        }
    }
}

/**
 * A library's own repository: no layers to place anything in, so only what a class is gets checked. It knows no DI
 * framework: an adapter module named `<library>-<framework>` holds the glue, and a `-testing` module the fakes.
 */
internal class LibraryRepo(root: String) : Layout() {
    override val name = "library"
    override val trees = mapOf(root.trimEnd('/') to Role.Library)
    override val families = setOf(Family.Mvi, Family.Code, Family.Screens, Family.Library, Family.Project)
    override val screens: Set<Role>? = null
    override val viewModels: Set<Role>? = null
    override val useCases: Set<Role>? = null
    override val data: Set<Role>? = null
    override val network: Set<Role>? = null
    override val composeFree = emptySet<Role>()
    override val aboveData = emptySet<Role>()
    override val screenModules: Set<Role>? = null
    override val ui: Set<Role>? = null
    override val appDi = false
    override val koin = false
    override val testingSuffix = "-testing"
    override val packageIsPath = false
    override val words = Words("", "", "a domain package", "", "", "", "", "")

    override fun importsUp(role: Role, tree: String, module: String, pack: String, imports: List<String>) = false
}

private fun String.rootBefore(tree: String): String? {
    val segments = split('.')
    val at = segments.indexOf(tree)
    return if (at > 0) segments.take(at).joinToString(".") else null
}
