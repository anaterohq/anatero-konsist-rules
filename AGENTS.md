# anatero-konsist-rules

Read the README first. Apache-2.0: a new dependency must be Apache-2.0, MIT or BSD.

- Public API needs `explicitApi()` modifiers and KDoc. No other comments.
- Context parameters are for scopes and other ambient UI context (such as a LookaheadScope, SharedTransitionScope or AnimatedVisibilityScope), never for injected dependencies: those stay constructor parameters. A property that exposes a read-only view of a mutable value uses an explicit backing field.
- Every rule says what it asks and why, never where to read more (only a project's own `ban(...)` may point at its own docs), and is tested on the fixture projects in `fixtures/`: `good/` breaks nothing, the others break each rule, each test naming exactly what breaks it.
- The README's list of rules is written from the code: after adding or changing a rule, run `./gradlew test -PupdateReadme=true` and commit README.md. `ReadmeTest` fails when it is out of date.
- The public API is recorded in `api/`. After changing it on purpose, run `./gradlew updateKotlinAbi` and commit `api/`; `check` fails on any change that is not recorded.
- Test: `./gradlew check`. The tests must pass on Linux and on Windows; CI runs them on Linux only. Versions live only in `gradle/libs.versions.toml`.
