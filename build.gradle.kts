import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("org.jetbrains.kotlin.jvm") version libs.versions.kotlin
    alias(libs.plugins.maven.publish)
}

group = "com.anatero.kmp"

kotlin {
    explicitApi()

    @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
    abiValidation {}
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget(libs.versions.jvmTarget.get()))
        apiVersion.set(KotlinVersion.KOTLIN_2_2)
        languageVersion.set(KotlinVersion.KOTLIN_2_2)
    }
}

java {
    sourceCompatibility = JavaVersion.toVersion(libs.versions.jvmTarget.get())
    targetCompatibility = JavaVersion.toVersion(libs.versions.jvmTarget.get())
}

dependencies {
    implementation(libs.konsist)
    testImplementation(libs.kotlin.test)
}

tasks.register<JavaExec>("checkLibrary") {
    description = "Checks the library repository at -Plibrary=<path> with the Anatero rules, strictly."
    mainClass.set("com.anatero.konsist.rules.CheckLibraryKt")
    classpath = sourceSets.main.get().runtimeClasspath
    val library = providers.gradleProperty("library").orElse(rootDir.path)
    argumentProviders.add(CommandLineArgumentProvider { listOf(library.get()) })
}

tasks.test {
    useJUnitPlatform()
    inputs.dir("fixtures")
    inputs.file("README.md")
    systemProperty("updateReadme", providers.gradleProperty("updateReadme").getOrElse("false"))
}

mavenPublishing {
    configure(
        com.vanniktech.maven.publish.KotlinJvm(
            javadocJar = com.vanniktech.maven.publish.JavadocJar.Empty(),
            sourcesJar = true,
        ),
    )
    coordinates(artifactId = "konsist-rules")
    if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()
}
