package com.anatero.konsist.rules

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration
import com.lemonappdev.konsist.api.declaration.KoObjectDeclaration
import com.lemonappdev.konsist.api.provider.KoContainingFileProvider
import com.lemonappdev.konsist.api.provider.KoLocationProvider
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.KoParentProvider
import java.io.File

private val SOURCE_SET = Regex("/src/([A-Za-z0-9]+)/")
private val SOURCE_ROOT = Regex("/src/[A-Za-z0-9]+/kotlin/")
private val SUPPRESSED = Regex("""Suppress\([^)]*"(konsist\.|anatero\.[a-z-]+")""")
private val DISPATCHERS = Regex("""\bDispatchers\.(Default|IO|Main|Unconfined)\b""")
private val RESULT = Regex("""\bResult<""")
private val EXPECT = Regex("""\bexpect\b""")
private val ACTUAL = Regex("""\bactual\b""")
private val EXTERNAL = Regex("""\bexternal\b""")
private val MAIN = Regex("""^(?:(?:public|internal|suspend)\s+)*fun\s+main\(""", RegexOption.MULTILINE)
private val SAMPLE = Regex("""(^|/)(sample|samples|example|examples)/""")
private val PRINTLN = Regex("""(?<![.\w])println\(""")
private val GLOBAL_SCOPE = Regex("""\bGlobalScope\b""")
private val KOIN_VIEW_MODEL = Regex("""\bkoin(?:Mvi)?ViewModel\s*[<({]""")
private val MAKES_VIEW_MODEL = Regex("""\b(?:[A-Z]\w*ViewModel|viewModel)\s*(?:<[^>\n]*>)?\s*[({]""")
private val MVI_ADAPTER = Regex("""\bfun\b[^(\n]*\bkoinMviViewModel\s*\(""")
private val VIEW_MODEL_MEMBER = Regex("""\b(?:viewModel|vm)(?:\.|::)(\w+)""")
private val BACK_STACK = Regex("""\bbackStack\.add\(""")
private val UI_TEXT = Regex("""\bText\(\s*(?:text\s*=\s*)?"[^"$]*[A-Za-z]{2,}""")
private val FONT_SIZE = Regex("""\bfontSize\s*=\s*\d+(\.\d+)?\.sp\b""")
private val EDGES = Regex("""\babsolutePadding\(|\bAbsoluteAlignment\.|\bAbsoluteArrangement\.|\bPaddingValues\.Absolute\(|\bTextAlign\.(Left|Right)\b""")
private const val ARROW = "(ArrowBack|ArrowForward|ArrowBackIos|ArrowForwardIos|KeyboardArrowLeft|KeyboardArrowRight|ChevronLeft|ChevronRight|NavigateBefore|NavigateNext|Send)"
private val ARROWS = Regex("""\bIcons\.(Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.$ARROW\b""")
private val ARROW_IMPORT = Regex("""\.material\.icons\.(filled|outlined|rounded|sharp|twotone)\.$ARROW$""")
private val LOCATORS = listOf("org.koin.core.component.", "org.koin.mp.KoinPlatform", "org.koin.java.", "org.koin.compose.koinInject", "org.koin.compose.getKoin", "org.koin.core.context.GlobalContext")
private val DI_FRAMEWORKS = mapOf(
    "koin" to listOf("org.koin."),
    "metro" to listOf("dev.zacsweers.metro."),
    "kodein" to listOf("org.kodein.di."),
    "dagger" to listOf("dagger."),
    "hilt" to listOf("dagger."),
)
private val COMPOSE = listOf("androidx.compose.", "org.jetbrains.compose.")
private val DOOR = setOf("uiState", "handleEvent", "class")
private val VIEW_MODEL_TAKES = listOf("UseCase", "Repository", "Provider")

internal class Checker(private val config: AnateroRulesConfig, private val rules: Catalog) {
    private val layout = config.layout
    private val home = Konsist.projectRootPath.unix.trimEnd('/')
    private val trees = layout.trees.map { (folder, role) -> abs(folder) to role }
    private val outside = (trees.map { it.first } + config.builds.map { abs(it.folder) }).filterNot { it == home || it.startsWith("$home/") }
    private val ignored = config.ignored.flatMap { path ->
        val relative = !path.unix.startsWith("/") && !File(path).isAbsolute
        listOf(abs(path)) + if (relative) outside.map { abs("$it/$path") } else emptyList()
    }
    private val found = mutableListOf<RuleViolation>()
    private val bare = HashMap<String, String>()
    private val worded = HashMap<String, String>()

    private fun abs(folder: String): String {
        val path = folder.unix.let { if (it.startsWith("/") || File(it).isAbsolute) it else "$home/$it" }
        return File(path).normalize().path.unix.trimEnd('/')
    }

    private fun scan(folder: String): KoScope? {
        val path = abs(folder)
        if (!File(path).isDirectory) return null
        val scope = when {
            path == home -> Konsist.scopeFromProject()
            path.startsWith("$home/") -> Konsist.scopeFromDirectory(path.removePrefix("$home/"))
            else -> Konsist.scopeFromExternalDirectory(path)
        }
        return scope.slice { file -> ignored.none { file.at == it || file.at.startsWith("$it/") } }
    }

    /** The file's path with forward slashes, which every rule matches against, on Windows too. */
    private val KoFileDeclaration.at: String get() = path.unix
    private val KoFileDeclaration.rel: String get() = at.removePrefix("$home/")
    private val KoFileDeclaration.sourceSet: String get() = SOURCE_SET.find(at)?.groupValues?.get(1).orEmpty()
    private val KoFileDeclaration.isTest: Boolean get() = sourceSet.contains("test", ignoreCase = true)
    private val KoFileDeclaration.pack: String get() = packagee?.name.orEmpty()
    private val KoFileDeclaration.tree: Pair<String, Role>? get() = trees.firstOrNull { at.startsWith(it.first + "/") }
    private val KoFileDeclaration.role: Role? get() = tree?.let { layout.role(it.second, pack) }
    private val KoFileDeclaration.module: String get() = SOURCE_ROOT.find(rel)?.let { rel.substring(0, it.range.first) } ?: rel.substringBefore("/src/")
    private val KoFileDeclaration.folder: String get() = module.substringAfterLast('/')
    private val KoFileDeclaration.imported: List<String> get() = imports.map { it.name }
    private val KoFileDeclaration.code: String get() = bare.getOrPut(path) { strip(text, strings = false) }
    private val KoFileDeclaration.words: String get() = worded.getOrPut(path) { strip(text, strings = true) }

    private fun <T> T.breaks(rule: AnateroRule) where T : KoNameProvider, T : KoContainingFileProvider =
        record(rule, name, containingFile, (this as? KoLocationProvider)?.location)

    private fun KoFileDeclaration.breaks(rule: AnateroRule) = record(rule, name.removeSuffix(".kt"), this, null)

    private fun record(rule: AnateroRule, name: String, file: KoFileDeclaration, location: String?) {
        found += RuleViolation(rule, name, (location ?: file.path).unix, file.rel)
    }

    private class Sources(val scope: KoScope) {
        val files = scope.files
        val classes = scope.classes()
        val types = scope.classesAndInterfacesAndObjects()
        val names = types.map { it.name }.toSet()
        val functions = scope.functions()
        val composables = functions.filter { it.isTopLevel && it.hasAnnotationWithName("Composable") }
    }

    fun violations(): List<RuleViolation> {
        val all = layout.trees.keys.mapNotNull(::scan).reduceOrNull { tree, next -> tree + next }
        if (all != null) {
            suppressions(all)
            val sources = Sources(all.slice { !it.isTest })
            mvi(sources)
            code(sources)
            screens(sources)
            if (Family.Library in layout.families) library(sources)
            if (Family.Layout in layout.families) placement(sources)
            config.bans.forEach { (rule, imported) ->
                sources.files.filter { file -> file.imported.any { it == imported || (imported.endsWith('.') && it.startsWith(imported)) } }.forEach { it.breaks(rule) }
            }
        }
        config.builds.forEach(::build)
        return found
    }

    private fun suppressions(scope: KoScope) = scope.files.filter { SUPPRESSED.containsMatchIn(it.words) }.forEach { it.breaks(rules.exceptions) }

    private fun String.plain() = substringBefore('<').removeSuffix("?")
    private fun KoClassDeclaration.takes() = primaryConstructor?.parameters.orEmpty().map { it.type.name.plain() }
    private fun KoClassDeclaration.takesOnlyWhatItMay() = primaryConstructor?.parameters.orEmpty().all { parameter ->
        val type = parameter.type.name.plain().substringAfterLast('.')
        parameter.annotations.any { it.name.substringAfterLast('.') == "InjectedParam" } ||
            (type !in config.clients && (VIEW_MODEL_TAKES.any(type::endsWith) || type == "CoroutineDispatcher"))
    }

    private fun KoFunctionDeclaration.isPublic() = !hasPrivateModifier && !hasInternalModifier && !hasProtectedModifier

    private fun mvi(s: Sources) {
        s.classes.filter { it.name.endsWith("ViewModel") && !it.hasAbstractModifier }.forEach { viewModel ->
            val parent = viewModel.parents().firstOrNull { it.name.substringBefore('<') == config.viewModelBase }
            if (parent == null || (layout.koin && !viewModel.hasAnnotationWithName("KoinViewModel"))) viewModel.breaks(rules.viewModels)
            if (parent != null) {
                val name = viewModel.name.removeSuffix("ViewModel")
                val types = parent.name.substringAfter('<', "").substringBeforeLast('>').replace(" ", "")
                if (types != "${name}UiState,${name}UiEvent" || "${name}UiState" !in s.names || "${name}UiEvent" !in s.names) viewModel.breaks(rules.viewModelTypes)
            }
            val own = viewModel.functions(includeNested = false, includeLocal = false)
            if (own.none { it.name == "handleEvent" && it.hasOverrideModifier } || own.any { !it.hasOverrideModifier && it.isPublic() }) viewModel.breaks(rules.oneDoor)
            if (viewModel.hasInitBlocks()) viewModel.breaks(rules.loadNotInit)
            val body = strip(viewModel.text, strings = false)
            if ("uiState.value" in body || "MutableStateFlow" in body) viewModel.breaks(rules.stateValue)
            if (DISPATCHERS.containsMatchIn(body)) viewModel.breaks(rules.injectedDispatchers)
            if (!viewModel.takesOnlyWhatItMay()) viewModel.breaks(rules.viewModelDependencies)
            layout.viewModels?.let { places ->
                val packaged = layout.viewModelPackage?.let { viewModel.containingFile.pack.startsWith("$it.") } ?: true
                if (viewModel.containingFile.role !in places || !packaged) viewModel.breaks(rules.viewModelsInPresentation)
            }
        }
        s.types.filter { it.name.endsWith("UiState") }.forEach { state ->
            val fields = (state as? KoClassDeclaration)?.primaryConstructor?.parameters.orEmpty()
            val data = state is KoClassDeclaration && state.hasDataModifier
            val body = (state as? KoClassDeclaration)?.properties(includeNested = false).orEmpty()
            if (!data || fields.any { it.isVar || it.type.name.startsWith("Mutable") || "->" in it.type.name } || body.any { it.isVar }) state.breaks(rules.uiState)
        }
        s.types.filter { it.name.endsWith("UiEvent") }.forEach { event ->
            if (event !is KoInterfaceDeclaration || !event.hasSealedModifier) event.breaks(rules.uiEvent)
        }
    }

    private fun code(s: Sources) {
        s.types.filter { it.name.endsWith("UseCase") }.forEach { useCase ->
            val file = useCase.containingFile
            val injectable = useCase is KoClassDeclaration && (!layout.koin || useCase.hasAnnotationWithName("Factory") || useCase.hasAnnotationWithName("Single"))
            val placed = "domain" in file.pack.split('.') && (layout.useCases == null || file.role in layout.useCases.orEmpty())
            if (!injectable || !placed) useCase.breaks(rules.useCases)
            if (useCase is KoClassDeclaration && useCase.takes().any { it in config.clients }) useCase.breaks(rules.callsGoDown)
        }

        val contracts = listOf("Repository", "DataSource")
        val interfaces = s.scope.interfaces().toSet()
        s.types.forEach { type ->
            val contract = (type as? KoClassDeclaration)?.parents()?.map { it.name.substringBefore('<') }
                ?.firstOrNull { parent -> contracts.any(parent::endsWith) }
            if (contracts.none { (contract ?: type.name).endsWith(it) }) return@forEach
            val wrong = when (type) {
                is KoClassDeclaration -> {
                    val fake = layout.testingSuffix?.let { type.name == "Fake$contract" && type.containingFile.folder.endsWith(it) } ?: false
                    val bound = !layout.koin || type.annotations.any { (it.name == "Single" || it.name == "Factory") && "binds" in it.text }
                    contract == null || !(fake || (type.name == "Default$contract" && bound))
                }
                else -> type !in interfaces
            }
            if (wrong) type.breaks(rules.implementations)
            if (type is KoClassDeclaration && type.name.endsWith("Repository") && type.takes().any { it.endsWith("UseCase") }) type.breaks(rules.callsGoDown)
        }

        s.types.filter { type -> (contracts + "UseCase").any(type.name::endsWith) }.forEach { type ->
            val returns = when (type) {
                is KoClassDeclaration -> type.functions(includeNested = false, includeLocal = false)
                is KoInterfaceDeclaration -> type.functions(includeNested = false, includeLocal = false)
                is KoObjectDeclaration -> type.functions(includeNested = false, includeLocal = false)
                else -> emptyList()
            }.mapNotNull { it.returnType?.name }
            if (returns.any(RESULT::containsMatchIn)) type.breaks(rules.noResult)
        }

        s.scope.objects().filterNot { it.hasDataModifier || it.hasCompanionModifier }.forEach { item ->
            val header = strip(item.text, strings = false).substringBefore('{')
            if (EXTERNAL.containsMatchIn(header) || ACTUAL.containsMatchIn(header)) return@forEach
            val marker = item.hasAnnotationWithName("KoinApplication") || (item.functions().isEmpty() && item.properties().isEmpty())
            val stateless = item.parents().isNotEmpty() && item.properties().none { !it.hasOverrideModifier } &&
                item.functions(includeNested = false, includeLocal = false).all { it.hasOverrideModifier }
            if (EXPECT.containsMatchIn(header) || !(marker || stateless)) item.breaks(rules.noObjects)
        }

        s.classes.filter { it.hasAnnotationWithName("Module") }.forEach { module ->
            val scan = module.annotations.firstOrNull { it.name == "ComponentScan" }
            val shaped = module.name.endsWith("Module") && scan != null && module.hasAnnotationWithName("Configuration")
            val scanned = scan?.arguments.orEmpty().mapNotNull { it.value }.ifEmpty { listOf(module.containingFile.pack) }
            val home = module.containingFile.module
            val reaches = s.files.any { file -> file.module != home && scanned.any { file.pack == it || file.pack.startsWith("$it.") } }
            if (!shaped || reaches) module.breaks(rules.koinModules)
        }

        val programs = s.files.filter { MAIN.containsMatchIn(it.code) }.map { it.module }.toSet()
        s.files.forEach { file ->
            if (file.module !in programs && PRINTLN.containsMatchIn(file.code)) file.breaks(rules.noPrintln)
            if (GLOBAL_SCOPE.containsMatchIn(file.code)) file.breaks(rules.noGlobalScope)
            if (file.role != Role.App && file.imported.any { import -> LOCATORS.any(import::startsWith) }) file.breaks(rules.noServiceLocator)
            if ('.' !in file.name.removeSuffix(".kt")) {
                val types = file.classesAndInterfacesAndObjects().filter { it.isTopLevel && !it.hasPrivateModifier }
                val others = file.functions().count { it.isTopLevel && !it.hasPrivateModifier } + file.properties().count { it.isTopLevel && !it.hasPrivateModifier }
                if (types.size == 1 && others == 0 && file.typeAliases.isEmpty() && types.single().name != file.name.removeSuffix(".kt")) file.breaks(rules.fileNames)
            }
        }
    }

    private fun screens(s: Sources) {
        fun KoFunctionDeclaration.viewModels() = parameters.filter { it.type.name.plain().endsWith("ViewModel") }
        val screens = s.composables.filter { it.name.endsWith("Screen") && it.name != "Screen" }
        val contents = s.composables.filter { it.name.endsWith("Content") }
        val contentsIn = contents.groupBy({ it.containingFile.path }, { it.name })

        screens.forEach { screen ->
            val file = screen.containingFile
            layout.screens?.let { if (file.role !in it) screen.breaks(rules.screensInUi) }
            if (screen.viewModels().isNotEmpty() && "${screen.name.removeSuffix("Screen")}Content" !in contentsIn[file.path].orEmpty()) screen.breaks(rules.screenShape)
            val made = if (layout.koin) screen.viewModels().any { "koinMviViewModel" !in it.defaultValue.orEmpty() } else MAKES_VIEW_MODEL.containsMatchIn(strip(screen.text, strings = false))
            if (made) screen.breaks(rules.screenViewModel)
            if (!screen.hasPrivateModifier && file.name.removeSuffix(".kt") != screen.name) screen.breaks(rules.oneScreenPerFile)
            if (screen.parameters.any { parameter -> listOf("Navigator", "BackStack").any { it in parameter.type.name } }) screen.breaks(rules.navigationLambdas)
        }
        contents.filter { it.viewModels().isNotEmpty() }.forEach { it.breaks(rules.screenShape) }

        val defaults = s.functions.groupBy { it.containingFile.path }
            .mapValues { (_, functions) -> functions.sumOf { function -> function.parameters.count { "koinMviViewModel" in it.defaultValue.orEmpty() } } }
        s.files.filter { layout.koin && it.role != Role.App && !MVI_ADAPTER.containsMatchIn(it.code) }.forEach { file ->
            if (KOIN_VIEW_MODEL.findAll(file.code).count() > (defaults[file.path] ?: 0)) file.breaks(rules.screenViewModel)
        }

        s.types.filter { type -> (type as? KoParentProvider)?.parents().orEmpty().any { it.name == "Route" } }
            .filterNot { it.hasAnnotationWithName("Serializable") }
            .forEach { it.breaks(rules.routesSerializable) }

        val ui = s.files.filter { file -> layout.ui?.let { file.role in it } ?: true }
        ui.forEach { file ->
            if ("uiState.collectAsState(" in file.code) file.breaks(rules.screenCollects)
            val navigator = file.classesAndInterfacesAndObjects().any { it.name == "Navigator" }
            if (!navigator && BACK_STACK.containsMatchIn(file.code)) file.breaks(rules.navigationLambdas)
            if (EDGES.containsMatchIn(file.code) || ARROWS.containsMatchIn(file.code) || file.imported.any(ARROW_IMPORT::containsMatchIn)) file.breaks(rules.logicalEdges)
        }
        val shown = ui.map { it.path }.toSet()
        s.functions.filter { it.isTopLevel && it.containingFile.path in shown && !SAMPLE.containsMatchIn(it.containingFile.module + "/") && "Preview" !in it.name && it.annotations.none { annotation -> "Preview" in annotation.name } }
            .filter { UI_TEXT.containsMatchIn(strip(it.text, strings = true)) }
            .forEach { it.breaks(rules.noUiText) }

        val drawing = s.composables.map { it.containingFile.path }.toSet()
        s.files.filter { file -> layout.screenModules?.let { file.role in it } ?: true }.forEach { file ->
            if (file.path in drawing && !MVI_ADAPTER.containsMatchIn(file.code) && VIEW_MODEL_MEMBER.findAll(file.code).any { it.groupValues[1] !in DOOR }) file.breaks(rules.screenOneDoor)
            if (FONT_SIZE.containsMatchIn(file.code)) file.breaks(rules.noRawType)
        }
    }

    private fun library(s: Sources) {
        s.files.forEach { file ->
            val own = DI_FRAMEWORKS[file.folder.substringAfterLast('-', "")].orEmpty()
            val foreign = DI_FRAMEWORKS.values.flatten().filterNot { prefix -> own.any(prefix::startsWith) }
            if (file.imported.any { import -> foreign.any(import::startsWith) }) file.breaks(rules.noDi)
        }
    }

    private fun placement(s: Sources) {
        val declared = s.types.filter { it.name in config.clients }.associate { it.name to it.containingFile.module }

        s.files.forEach { file ->
            val role = file.role ?: return@forEach
            val imports = file.imported
            val treeName = file.tree?.first.orEmpty().substringAfterLast('/')
            val inDi = layout.appDi && role == Role.App && "/di/" in file.rel

            if (layout.importsUp(role, treeName, file.module, file.pack, imports)) file.breaks(rules.layers)
            if (role !in layout.network.orEmpty() && !inDi && imports.any { import -> config.dataImports.any(import::startsWith) }) file.breaks(rules.dataInServices)
            if ((role in layout.composeFree || config.composeFree.any(file.rel.trimStart('/')::startsWith)) && imports.any { import -> COMPOSE.any(import::startsWith) }) file.breaks(rules.composeInUi)

            val project = file.pack.split('.').take(2).joinToString(".")
            if (role in layout.aboveData && project.isNotEmpty() && imports.any { it.startsWith("$project.") && ".sources." in it }) file.breaks(rules.sourcesStayInData)

            val foreign = imports.map { it.substringAfterLast('.') }.any { name -> declared[name]?.let { it != file.module } ?: false }
            if (foreign && "/sources/" !in file.rel && !inDi) file.breaks(rules.clientInSources)

            val sourceRoot = SOURCE_ROOT.find(file.at)
            if (layout.packageIsPath && role != Role.App && sourceRoot != null) {
                val folder = file.at.substring(sourceRoot.range.last + 1).substringBeforeLast('/', "").replace('/', '.')
                val module = file.at.substring(0, sourceRoot.range.first).removePrefix(file.tree?.first.orEmpty() + "/")
                val holdsModule = listOf(module.replace("-", ""), module.replace('-', '.')).map { it.replace('/', '.') }.any { ".$treeName.$it." in ".${file.pack}." }
                if (folder != file.pack || !holdsModule || "build" in file.pack.split('.')) file.breaks(rules.packageIsPath)
            }
        }

        s.types.filterNot { it is KoClassDeclaration }.filter { it.name.endsWith("Repository") || it.name.endsWith("DataSource") }.forEach { contract ->
            val file = contract.containingFile
            val packaged = when {
                contract.name.endsWith("Repository") -> file.pack.endsWith(".repository")
                contract.name.endsWith("RemoteDataSource") -> file.pack.endsWith(".sources.remote")
                contract.name.endsWith("LocalDataSource") -> file.pack.endsWith(".sources.local")
                else -> false
            }
            if (!packaged || file.role !in layout.data.orEmpty()) contract.breaks(rules.dataPackages)
        }
    }

    private fun build(build: Build) {
        val all = scan(build.folder) ?: return
        suppressions(all)
        val code = all.slice { !it.isTest }
        when (build.kind) {
            BuildKind.OnePackage -> all.files
                .filterNot { it.pack == build.pack || (it.isTest && it.pack == "${build.pack}.fakes") }
                .forEach { it.breaks(rules.onePackage) }

            BuildKind.Models -> {
                val project = build.pack.substringBeforeLast('.') + "."
                val never = COMPOSE + listOf("org.koin.", "io.ktor.")
                code.files.filter { file ->
                    file.imported.any { import -> never.any(import::startsWith) || (import.startsWith(project) && !import.startsWith("${build.pack}.")) }
                }.forEach { it.breaks(rules.modelsOnly) }
            }

            BuildKind.Server -> {
                val interfaces = code.interfaces().map { it.name }.toSet()
                code.classes().filter { it.name.endsWith("Repository") }.filterNot { repository ->
                    repository.name.startsWith("Pg") && repository.hasAnnotationWithName("Single") &&
                        repository.parents().any { it.name == repository.name.removePrefix("Pg") }
                }.forEach { it.breaks(rules.pgRepositories) }
                code.classes().filter { it.name.endsWith("DataSource") }
                    .filterNot { source -> source.parents().any { it.name.endsWith("DataSource") && it.name in interfaces } }
                    .forEach { it.breaks(rules.serverDataSources) }
                code.classesAndInterfacesAndObjects().filter { it.name.endsWith("UseCase") }
                    .filterNot { it is KoClassDeclaration && (it.hasAnnotationWithName("Single") || it.hasAnnotationWithName("Factory")) }
                    .forEach { it.breaks(rules.serverUseCases) }
                code.classesAndInterfacesAndObjects().filter { it.name.startsWith("Fake") }.forEach { it.breaks(rules.fakesInTests) }
                all.slice { it.sourceSet == "test" }.files
                    .filter { file -> file.imported.any { import -> config.databaseImports.any(import::startsWith) } }
                    .forEach { it.breaks(rules.databaseTests) }
            }
        }
    }
}

/** Konsist gives Windows paths with backslashes; the rules compare paths with forward slashes. */
private val String.unix: String get() = replace('\\', '/')
