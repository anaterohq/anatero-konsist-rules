# anatero-konsist-rules

[![Maven Central](https://img.shields.io/maven-central/v/com.anatero.kmp/konsist-rules?label=Maven%20Central)](https://central.sonatype.com/artifact/com.anatero.kmp/konsist-rules)
[![CI](https://github.com/anaterohq/anatero-konsist-rules/actions/workflows/ci.yml/badge.svg)](https://github.com/anaterohq/anatero-konsist-rules/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https://raw.githubusercontent.com/anaterohq/anatero-konsist-rules/main/gradle/libs.versions.toml&query=%24.versions.kotlin&label=Kotlin&logo=kotlin&color=7F52FF)](https://kotlinlang.org)
[![Platforms](https://img.shields.io/badge/platforms-JVM-lightgrey)](#install)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

`com.anatero.kmp:konsist-rules`: the one set of code rules Anatero holds everything it makes to, as [Konsist](https://github.com/LemonAppDev/konsist) checks. Anatero's own app, every project made from a starter, and every library run the same rules: the layout and its layers, MVI ViewModels, Compose screens, use cases, repositories and data sources, Koin, and the server's.

## Use

A project runs it from one test, in a JVM module of its own (`konsist/`). It reads the sources and compiles nothing:

```kotlin
dependencies {
    testImplementation("com.anatero.kmp:konsist-rules:1.0.0")
    testImplementation(kotlin("test"))
}
```

```kotlin
class AnateroRulesTest {
    @Test
    fun `the code follows the Anatero rules`() = anateroRules {
        strict = true
        allow("screens-in-ui", "LoadingScreen", because = "the design system's loader, not a screen with a route")
    }.check()
}
```

Where the code is decides which rules run; the rules are the same everywhere:

| Where | Call | Rules |
|---|---|---|
| `apps/`, `features/`, `services/`, `libraries/` | `fourTrees()` (the default) | all but the layered ones |
| `apps/`, `ui/`, `presentation/`, `domain/`, `data/`, `libraries/` | `layered(root) { apps = "..."; ui = "..."; presentation = "..."; data = "..." }`, each layer's package prefix | all but `package-is-path` |
| A library's own repository | `library()` | MVI, screens and code: what a class is, not where, with no DI annotation asked; and `no-di` |
| A server, a one-package build, a models build | `server(folder)`, `onePackage(folder, pack)`, `models(folder, pack)` | added to any of the above |

The rules, each with what it asks and why, are listed under [Rules](#rules).

- A broken rule prints the rule, why it exists and each place with its `path:line`. It warns by default and fails with `strict = true`, or with the system property `anatero.rules.strict=true` on the test JVM (`tasks.test { systemProperty("anatero.rules.strict", "true") }`: a `-D` on the Gradle command line doesn't reach it).
- `allow(rule, name, because = ...)` keeps one reviewed exception (a name, or a folder from the root); one that no longer matches fails `exceptions`, and so does any `@Suppress` of a rule. `off(rule, because = ...)` turns a rule off, `ignore("legacy/")` leaves a folder unchecked (from the project's root, or from the layout's root when that is outside the project), `ban(id, import, says, why, read)` adds a rule of the project's own, with an optional pointer to the project's own docs, under an id no built-in rule has.
- A rule's id is part of the public API, since `allow` and `off` name it: renaming or removing one is a major version.
- `viewModelBase`, `clients`, `dataImports` and `databaseImports` name the project's own base class, clients and libraries. Test source sets are never checked, except by `database-tests`.
- `./gradlew checkLibrary -Plibrary=<path>` checks a library repository, strictly.
- A library knows no DI framework, so an app wires it with Koin, Metro, Kodein, Dagger, Hilt or by hand. The glue for one framework is an optional module named `<library>-<framework>` (such as `mvi-koin`), the only place that imports it, and fakes for an app's tests live in `<library>-testing`.
- Tested on fixture projects in `fixtures/`: `good/` breaks nothing; `bad/`, `layered/`, `server/` and `library/` break every rule, each test naming exactly what breaks it.

## Rules

Where a rule names folders, it is worded here for the four trees; the layered layout names its own.

<!-- rules:start: written by ReadmeTest, run ./gradlew test -PupdateReadme=true after changing a rule -->

### MVI

| Rule | What it asks | Why |
|---|---|---|
| `view-models` | A &lt;Name&gt;ViewModel is a @KoinViewModel class that extends MVIViewModel. | Every screen has one state and one way in, and tools read every ViewModel through the same base. |
| `view-model-types` | &lt;Name&gt;ViewModel extends MVIViewModel&lt;&lt;Name&gt;UiState, &lt;Name&gt;UiEvent&gt;, and both types exist. | Anyone finds a screen's state and its events from its name, and every UI reads them the same way. |
| `ui-state` | &lt;Name&gt;UiState is a data class whose fields are vals: no var, in its constructor or its body, no Mutable collection, no lambda. | State only changes through update { copy(...) }, so two events never lose each other's change and the screen redraws on every one. |
| `ui-event` | &lt;Name&gt;UiEvent is a sealed interface. | handleEvent's when has no else, so a new event fails the build until it is handled. |
| `one-door` | A ViewModel overrides handleEvent and has no other public function. | Everything a person does arrives as an event, so tests, analytics and every UI go through one door. |
| `load-not-init` | A ViewModel has no init block: data comes from load(). | init runs before anyone looks and can't run again; load() runs while the screen collects and restarts on reload(). |
| `state-value` | A ViewModel reads state.value, never uiState.value, and keeps no MutableStateFlow of its own. | uiState follows the state only while the screen collects, and a second flow is a second state. |
| `injected-dispatchers` | A ViewModel never names Dispatchers.Default, IO, Main or Unconfined: it takes a CoroutineDispatcher. | A test can't control a hard-coded dispatcher. |
| `view-model-dependencies` | A ViewModel's constructor takes only use cases, repositories and providers (&lt;Thing&gt;UseCase, &lt;Thing&gt;Repository, &lt;Thing&gt;Provider), the values its navigation key brings (@InjectedParam) and a CoroutineDispatcher. Never the network or database client. | Everything a screen does goes through a use case or a repository, so each is faked in a test, and anything else a ViewModel needs comes from where the screen was opened. |

### Screens

| Rule | What it asks | Why |
|---|---|---|
| `screens-in-ui` | A @Composable &lt;Name&gt;Screen lives in features/ | Screens are the only type pinned to a feature: the app maps each Route to one, and libraries hold only shared UI. |
| `screen-shape` | A &lt;Name&gt;Screen that takes a ViewModel draws a &lt;Name&gt;Content from its file, and no &lt;Name&gt;Content takes a ViewModel. | Content takes the state and lambdas only, so previews and tests draw it with any state. |
| `screen-view-model` | A screen's ViewModel is a parameter that defaults to koinMviViewModel() (mvi-koin), the only place a ViewModel is taken from Koin. | The app and a test can hand a screen its ViewModel, nothing else makes one, and dev tools see every ViewModel. |
| `screen-collects` | A screen collects uiState with collectAsStateWithLifecycle(), never collectAsState(). | It is what starts the ViewModel's load() and stops it when the screen leaves or the app goes to the background. |
| `screen-one-door` | A screen touches two things on its ViewModel: uiState and handleEvent. | Anything else is a second state or a second door, which SwiftUI and React would each have to copy. |
| `one-screen-per-file` | A &lt;Name&gt;Screen lives in &lt;Name&gt;Screen.kt, one screen per file. Private parts may stay beside it. | Anyone opens a screen by its name. |
| `navigation-lambdas` | A screen takes navigation as lambdas (onOpenNote, onBack), never a Navigator or a back stack, and nothing but the Navigator calls backStack.add. | No feature depends on the app's routes, and every move goes through the Navigator, the one place that decides where it leads. |
| `routes-serializable` | Every case of Route is @Serializable. | Navigation 3 restores the back stack after process death only if every key is serializable. |
| `no-ui-text` | No Text("...") with words in it outside a preview or a sample: strings come from resources. | A literal ships in English to every language. |
| `no-raw-type` | No fontSize = &lt;n&gt;.sp in a screen's module: type comes from the theme. | A theme change restyles the whole app, and a size picked on one screen drifts from every other. |
| `logical-edges` | Layout uses start and end, never left and right or an Absolute variant, and directional icons are Icons.AutoMirrored. | Arabic and Hebrew mirror the screen, and a fixed edge or arrow then points the wrong way. |

### Code

| Rule | What it asks | Why |
|---|---|---|
| `use-cases` | A &lt;Verb&gt;&lt;Thing&gt;UseCase is a class annotated @Factory (or @Single when it holds state), in a domain package. | A use case must be injectable and fakeable, which a top-level function or an object is not. |
| `implementations` | A repository or data source is an interface; its class is Default&lt;Interface&gt;, bound with @Single(binds = [...]) or @Factory(binds = [...]). | Tests and platforms swap the implementation, and one name per interface says which class Koin gives. |
| `calls-go-down` | A use case never takes the network or database client, and a repository never takes a use case. | Screen → ViewModel → use case → repository → data source: never up and never past a layer, so each is tested over a fake of the one below. |
| `no-result` | No function of a repository, a data source or a use case returns Result&lt;T&gt;. | Errors are exceptions, each of a type the screen can tell apart, so one catch on the flow handles them and cancellation is never swallowed. |
| `no-objects` | An object only marks a @KoinApplication, anchors a class loader (no members), or implements an interface with no state of its own (no property and no function it doesn't override). Never an expect object. A companion object, a data object, an actual object and an external one are not checked. | Behaviour in an object can't be injected, faked in a test or swapped per platform. Pure functions and constants are top-level. |
| `no-println` | No println outside a program's own module (one with a top-level main): the app logs through its Logger. | println skips the log's levels and its redaction, and ships to production. |
| `no-global-scope` | No GlobalScope: a ViewModel uses viewModelScope, anything longer the app's injected scope. | Work in GlobalScope can't be cancelled or awaited by a test. |
| `no-service-locator` | Outside apps/, nothing asks Koin for a dependency (KoinComponent, by inject(), getKoin(), koinInject(), GlobalContext): it arrives through the constructor. | A constructor shows what a class needs, and a test passes it a fake without starting Koin. |
| `file-names` | A file whose only top-level declaration that isn't private is one class, interface or object (public or internal) is named after it. | Anyone finds a class by its file. |
| `koin-modules` | A Koin module is @Module @ComponentScan @Configuration class &lt;Name&gt;Module, and scans only its own Gradle module's package. | A module without @Configuration is silently left out, and a shared prefix rediscovers every other module's classes. |

### Layout

| Rule | What it asks | Why |
|---|---|---|
| `layers` | A feature never imports another feature, a service never a feature, a library never a feature or a service. | Each layer builds and is tested without the ones above it. |
| `data-in-services` | The network and the database are imported only in services/ and the app's di/. | All backend and database access sits behind repositories, with the client's tokens, failures and fakes. |
| `package-is-path` | A file's package is its folder, holds &lt;tree&gt;.&lt;module&gt; (dashes dropped or as dots), and has no build segment. | Anyone finds a class from its import, and .gitignore's build/ never hides a source. |
| `data-packages` | A &lt;Thing&gt;Repository interface lives in services/ under .repository. Every data source interface is a &lt;Thing&gt;RemoteDataSource, under .sources.remote, or a &lt;Thing&gt;LocalDataSource, under .sources.local. | Anyone opening an area knows where its data is, and a data source's name says whether it is the wire or the device. |
| `client-in-sources` | The project's network or database client is imported only by a file under a sources/ folder or the app's di/, and in the module that declares it. | The server is reached in one place per area, so a call's failure, retry and fake are written once. |
| `sources-stay-in-data` | Nothing in features/ or libraries/ imports from a .sources package: they call repositories. | A repository is the one way to an area's data. What a screen needs from a source's file (a constant, a model) belongs beside the repository. |
| `view-models-in-presentation` | A ViewModel lives in presentation/&lt;area&gt;, in com.example.presentation.&lt;area&gt;. | Compose, SwiftUI and React draw the same ViewModels, so none can sit in one UI's module. |
| `compose-in-ui` | Nothing in presentation/, domain/, data/ or libraries/ imports Compose, and neither does an app drawn without it. | The layers under the UI are drawn by more than one UI and tested without one. |

### Libraries

| Rule | What it asks | Why |
|---|---|---|
| `no-di` | Library code imports no dependency-injection framework (Koin, Metro, Kodein, Dagger, Hilt); only an adapter module named &lt;library&gt;-&lt;framework&gt; (koin, metro, kodein, dagger or hilt, such as mvi-koin) imports its own framework. | A library that knows no DI framework works with all of them, and an app picks its own; the glue for one framework lives in its own optional artifact. |

In `library()`, no rule asks for a DI annotation, `koin-modules` is off, and these rules read:

| Rule | What it asks | Why |
|---|---|---|
| `view-models` | A &lt;Name&gt;ViewModel is a class that extends MVIViewModel. | Every screen has one state and one way in, and tools read every ViewModel through the same base. |
| `use-cases` | A &lt;Verb&gt;&lt;Thing&gt;UseCase is a class, in a domain package. | A use case must be injectable and fakeable, which a top-level function or an object is not. |
| `implementations` | A repository or data source is an interface; its class is Default&lt;Interface&gt;, and a Fake&lt;Interface&gt; lives only in a module named &lt;library&gt;-testing. | Tests and platforms swap the implementation, one name per interface says which class is the real one, and a fake never ships inside the library. |
| `screen-view-model` | A screen takes its ViewModel as a parameter and never makes one. | The app and a test hand a screen its ViewModel, made however the app makes its classes. |

### Server

| Rule | What it asks | Why |
|---|---|---|
| `pg-repositories` | On the server, &lt;Area&gt;Repository is an interface and its Postgres class is Pg&lt;Area&gt;Repository, a Koin @Single. | Routes are tested with no database over Fake&lt;Area&gt;Repository, and one contract test holds both to the same answers. |
| `server-data-sources` | On the server, every &lt;Thing&gt;DataSource class implements a &lt;Thing&gt;DataSource interface. | Tests and local runs swap the real service for another implementation without touching its callers. |
| `server-use-cases` | On the server, a &lt;Verb&gt;&lt;Thing&gt;UseCase is a class, a Koin @Single or @Factory. | A use case holds a rule, not a choice of source: tests build the real one over fake repositories. |
| `fakes-in-tests` | Fake&lt;Interface&gt; lives in the server's tests, never in src/main. | A fake that ships can be bound by Koin in production. |
| `database-tests` | A test that starts a database lives in src/integrationTest; src/test holds only tests that need none. | Pull requests run the fast tests on every push, and they stay fast only with no database in them. |
| `one-package` | A build declared with onePackage() keeps every file in that package (its test fakes in .fakes). | One package per build: its classes are imported by one name everywhere. |
| `models-only` | A models build imports nothing of the apps or the server, and no Compose, Koin or Ktor. | Every app and the server include it, so whatever it pulls in lands in all of them. |

### Exceptions

| Rule | What it asks | Why |
|---|---|---|
| `exceptions` | An exception to a rule is an allow(rule, name, because = ...) in the rules test: none is left once the code follows the rule, and no file silences a rule with @Suppress. | A review sees every exception in one place with its reason, and the list only shrinks. |

<!-- rules:end -->

## Release

Set `version` in `version.properties`, merge, then push the tag `v<version>`: the `publish` workflow tests it and publishes it to https://maven.anatero.com, signed; a person starts Maven Central by hand. `./gradlew publishToMavenLocal` installs it locally.

## Contribute

```bash
./gradlew check
```

See [CONTRIBUTING.md](CONTRIBUTING.md).
