package com.anatero.konsist.rules

internal class Catalog(layout: Layout, base: String, bans: List<AnateroRule>) {
    private val w = layout.words
    private val koin = layout.koin
    val rules = mutableListOf<AnateroRule>()

    private fun rule(family: Family, id: String, says: String, why: String) =
        AnateroRule(id, says, why, read = null, family).also { rules += it }

    val viewModels = rule(
        Family.Mvi, "view-models",
        if (koin) "A <Name>ViewModel is a @KoinViewModel class that extends $base." else "A <Name>ViewModel is a class that extends $base.",
        "Every screen has one state and one way in, and tools read every ViewModel through the same base.",
    )
    val viewModelTypes = rule(
        Family.Mvi, "view-model-types",
        "<Name>ViewModel extends $base<<Name>UiState, <Name>UiEvent>, and both types exist.",
        "Anyone finds a screen's state and its events from its name, and every UI reads them the same way.",
    )
    val uiState = rule(
        Family.Mvi, "ui-state",
        "<Name>UiState is a data class whose fields are vals: no var, in its constructor or its body, no Mutable collection, no lambda.",
        "State only changes through update { copy(...) }, so two events never lose each other's change and the screen redraws on every one.",
    )
    val uiEvent = rule(
        Family.Mvi, "ui-event",
        "<Name>UiEvent is a sealed interface.",
        "handleEvent's when has no else, so a new event fails the build until it is handled.",
    )
    val oneDoor = rule(
        Family.Mvi, "one-door",
        "A ViewModel overrides handleEvent and has no other public function.",
        "Everything a person does arrives as an event, so tests, analytics and every UI go through one door.",
    )
    val loadNotInit = rule(
        Family.Mvi, "load-not-init",
        "A ViewModel has no init block: data comes from load().",
        "init runs before anyone looks and can't run again; load() runs while the screen collects and restarts on reload().",
    )
    val stateValue = rule(
        Family.Mvi, "state-value",
        "A ViewModel reads state.value, never uiState.value, and keeps no MutableStateFlow of its own.",
        "uiState follows the state only while the screen collects, and a second flow is a second state.",
    )
    val injectedDispatchers = rule(
        Family.Mvi, "injected-dispatchers",
        "A ViewModel never names Dispatchers.Default, IO, Main or Unconfined: it takes a CoroutineDispatcher.",
        "A test can't control a hard-coded dispatcher.",
    )
    val viewModelDependencies = rule(
        Family.Mvi, "view-model-dependencies",
        "A ViewModel's constructor takes only use cases, repositories and providers (<Thing>UseCase, <Thing>Repository, <Thing>Provider), the values its navigation key brings (@InjectedParam) and a CoroutineDispatcher. Never the network or database client.",
        "Everything a screen does goes through a use case or a repository, so each is faked in a test, and anything else a ViewModel needs comes from where the screen was opened.",
    )

    val useCases = rule(
        Family.Code, "use-cases",
        if (koin) "A <Verb><Thing>UseCase is a class annotated @Factory (or @Single when it holds state), in ${w.useCases}." else "A <Verb><Thing>UseCase is a class, in ${w.useCases}.",
        "A use case must be injectable and fakeable, which a top-level function or an object is not.",
    )
    val implementations = rule(
        Family.Code, "implementations",
        if (koin) {
            "A repository or data source is an interface; its class is Default<Interface>, bound with @Single(binds = [...]) or @Factory(binds = [...])."
        } else {
            "A repository or data source is an interface; its class is Default<Interface>, and a Fake<Interface> lives only in a module named <library>-testing."
        },
        if (koin) {
            "Tests and platforms swap the implementation, and one name per interface says which class Koin gives."
        } else {
            "Tests and platforms swap the implementation, one name per interface says which class is the real one, and a fake never ships inside the library."
        },
    )
    val callsGoDown = rule(
        Family.Code, "calls-go-down",
        "A use case never takes the network or database client, and a repository never takes a use case.",
        "Screen → ViewModel → use case → repository → data source: never up and never past a layer, so each is tested over a fake of the one below.",
    )
    val noResult = rule(
        Family.Code, "no-result",
        "No function of a repository, a data source or a use case returns Result<T>.",
        "Errors are exceptions, each of a type the screen can tell apart, so one catch on the flow handles them and cancellation is never swallowed.",
    )
    val noObjects = rule(
        Family.Code, "no-objects",
        "An object only marks a @KoinApplication, anchors a class loader (no members), or implements an interface with no state of its own (no property and no function it doesn't override). Never an expect object. A companion object, a data object, an actual object and an external one are not checked.",
        "Behaviour in an object can't be injected, faked in a test or swapped per platform. Pure functions and constants are top-level.",
    )
    val noPrintln = rule(
        Family.Code, "no-println",
        "No println outside a program's own module (one with a top-level main): the app logs through its Logger.",
        "println skips the log's levels and its redaction, and ships to production.",
    )
    val noGlobalScope = rule(
        Family.Code, "no-global-scope",
        "No GlobalScope: a ViewModel uses viewModelScope, anything longer the app's injected scope.",
        "Work in GlobalScope can't be cancelled or awaited by a test.",
    )
    val noServiceLocator = rule(
        Family.Code, "no-service-locator",
        "Outside apps/, nothing asks Koin for a dependency (KoinComponent, by inject(), getKoin(), koinInject(), GlobalContext): it arrives through the constructor.",
        "A constructor shows what a class needs, and a test passes it a fake without starting Koin.",
    )
    val fileNames = rule(
        Family.Code, "file-names",
        "A file whose only top-level declaration that isn't private is one class, interface or object (public or internal) is named after it.",
        "Anyone finds a class by its file.",
    )
    val koinModules = rule(
        Family.Code, "koin-modules",
        "A Koin module is @Module @ComponentScan @Configuration class <Name>Module, and scans only its own Gradle module's package.",
        "A module without @Configuration is silently left out, and a shared prefix rediscovers every other module's classes.",
    )
    val noDi = rule(
        Family.Library, "no-di",
        "Library code imports no dependency-injection framework (Koin, Metro, Kodein, Dagger, Hilt); only an adapter module named <library>-<framework> (koin, metro, kodein, dagger or hilt, such as mvi-koin) imports its own framework.",
        "A library that knows no DI framework works with all of them, and an app picks its own; the glue for one framework lives in its own optional artifact.",
    )
    val exceptions = rule(
        Family.Project, "exceptions",
        "An exception to a rule is an allow(rule, name, because = ...) in the rules test: none is left once the code follows the rule, and no file silences a rule with @Suppress.",
        "A review sees every exception in one place with its reason, and the list only shrinks.",
    )

    val screensInUi = rule(
        Family.Screens, "screens-in-ui",
        "A @Composable <Name>Screen lives in ${w.screens}",
        "Screens are the only type pinned to a feature: the app maps each Route to one, and libraries hold only shared UI.",
    )
    val screenShape = rule(
        Family.Screens, "screen-shape",
        "A <Name>Screen that takes a ViewModel draws a <Name>Content from its file, and no <Name>Content takes a ViewModel.",
        "Content takes the state and lambdas only, so previews and tests draw it with any state.",
    )
    val screenViewModel = rule(
        Family.Screens, "screen-view-model",
        if (koin) {
            "A screen's ViewModel is a parameter that defaults to koinMviViewModel() (mvi-koin), the only place a ViewModel is taken from Koin."
        } else {
            "A screen takes its ViewModel as a parameter and never makes one."
        },
        if (koin) {
            "The app and a test can hand a screen its ViewModel, nothing else makes one, and dev tools see every ViewModel."
        } else {
            "The app and a test hand a screen its ViewModel, made however the app makes its classes."
        },
    )
    val screenCollects = rule(
        Family.Screens, "screen-collects",
        "A screen collects uiState with collectAsStateWithLifecycle(), never collectAsState().",
        "It is what starts the ViewModel's load() and stops it when the screen leaves or the app goes to the background.",
    )
    val screenOneDoor = rule(
        Family.Screens, "screen-one-door",
        "A screen touches two things on its ViewModel: uiState and handleEvent.",
        "Anything else is a second state or a second door, which SwiftUI and React would each have to copy.",
    )
    val oneScreenPerFile = rule(
        Family.Screens, "one-screen-per-file",
        "A <Name>Screen lives in <Name>Screen.kt, one screen per file. Private parts may stay beside it.",
        "Anyone opens a screen by its name.",
    )
    val navigationLambdas = rule(
        Family.Screens, "navigation-lambdas",
        "A screen takes navigation as lambdas (onOpenNote, onBack), never a Navigator or a back stack, and nothing but the Navigator calls backStack.add.",
        "No feature depends on the app's routes, and every move goes through the Navigator, the one place that decides where it leads.",
    )
    val routesSerializable = rule(
        Family.Screens, "routes-serializable",
        "Every case of Route is @Serializable.",
        "Navigation 3 restores the back stack after process death only if every key is serializable.",
    )
    val noUiText = rule(
        Family.Screens, "no-ui-text",
        "No Text(\"...\") with words in it outside a preview or a sample: strings come from resources.",
        "A literal ships in English to every language.",
    )
    val noRawType = rule(
        Family.Screens, "no-raw-type",
        "No fontSize = <n>.sp in a screen's module: type comes from the theme.",
        "A theme change restyles the whole app, and a size picked on one screen drifts from every other.",
    )
    val logicalEdges = rule(
        Family.Screens, "logical-edges",
        "Layout uses start and end, never left and right or an Absolute variant, and directional icons are Icons.AutoMirrored.",
        "Arabic and Hebrew mirror the screen, and a fixed edge or arrow then points the wrong way.",
    )

    val layers = rule(
        Family.Layout, "layers", w.layers,
        "Each layer builds and is tested without the ones above it.",
    )
    val dataInServices = rule(
        Family.Layout, "data-in-services",
        "The network and the database are imported only in ${w.network}.",
        "All backend and database access sits behind repositories, with the client's tokens, failures and fakes.",
    )
    val packageIsPath = rule(
        Family.Layout, "package-is-path",
        "A file's package is its folder, holds <tree>.<module> (dashes dropped or as dots), and has no build segment.",
        "Anyone finds a class from its import, and .gitignore's build/ never hides a source.",
    )
    val viewModelsInPresentation = rule(
        Family.Layout, "view-models-in-presentation",
        "A ViewModel lives in ${w.viewModels}.",
        "Compose, SwiftUI and React draw the same ViewModels, so none can sit in one UI's module.",
    )
    val dataPackages = rule(
        Family.Layout, "data-packages",
        "A <Thing>Repository interface lives in ${w.data} under .repository. Every data source interface is a <Thing>RemoteDataSource, under .sources.remote, or a <Thing>LocalDataSource, under .sources.local.",
        "Anyone opening an area knows where its data is, and a data source's name says whether it is the wire or the device.",
    )
    val clientInSources = rule(
        Family.Layout, "client-in-sources",
        "The project's network or database client is imported only by a file under a sources/ folder${if (layout.appDi) " or the app's di/" else ""}, and in the module that declares it.",
        "The server is reached in one place per area, so a call's failure, retry and fake are written once.",
    )
    val sourcesStayInData = rule(
        Family.Layout, "sources-stay-in-data", w.sources,
        "A repository is the one way to an area's data. What a screen needs from a source's file (a constant, a model) belongs beside the repository.",
    )
    val composeInUi = rule(
        Family.Layout, "compose-in-ui", w.compose,
        "The layers under the UI are drawn by more than one UI and tested without one.",
    )

    val pgRepositories = rule(
        Family.Server, "pg-repositories",
        "On the server, <Area>Repository is an interface and its Postgres class is Pg<Area>Repository, a Koin @Single.",
        "Routes are tested with no database over Fake<Area>Repository, and one contract test holds both to the same answers.",
    )
    val serverDataSources = rule(
        Family.Server, "server-data-sources",
        "On the server, every <Thing>DataSource class implements a <Thing>DataSource interface.",
        "Tests and local runs swap the real service for another implementation without touching its callers.",
    )
    val serverUseCases = rule(
        Family.Server, "server-use-cases",
        "On the server, a <Verb><Thing>UseCase is a class, a Koin @Single or @Factory.",
        "A use case holds a rule, not a choice of source: tests build the real one over fake repositories.",
    )
    val fakesInTests = rule(
        Family.Server, "fakes-in-tests",
        "Fake<Interface> lives in the server's tests, never in src/main.",
        "A fake that ships can be bound by Koin in production.",
    )
    val databaseTests = rule(
        Family.Server, "database-tests",
        "A test that starts a database lives in src/integrationTest; src/test holds only tests that need none.",
        "Pull requests run the fast tests on every push, and they stay fast only with no database in them.",
    )
    val onePackage = rule(
        Family.Server, "one-package",
        "A build declared with onePackage() keeps every file in that package (its test fakes in .fakes).",
        "One package per build: its classes are imported by one name everywhere.",
    )
    val modelsOnly = rule(
        Family.Server, "models-only",
        "A models build imports nothing of the apps or the server, and no Compose, Koin or Ktor.",
        "Every app and the server include it, so whatever it pulls in lands in all of them.",
    )

    init {
        rules += bans
    }
}
