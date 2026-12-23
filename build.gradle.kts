// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.spotless)
}

// Formatting and style checks. Run `./gradlew spotlessApply` to fix, `./gradlew spotlessCheck` to verify.
// Kotlin style rules come from ktlint and the settings in .editorconfig.
spotless {
    val ktlintVersion = libs.versions.ktlint.get()

    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        ktlint(ktlintVersion)
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**")
        ktlint(ktlintVersion)
    }
    format("xml") {
        target("app/src/**/*.xml")
        targetExclude("**/build/**")
        trimTrailingWhitespace()
        endWithNewline()
    }
    format("misc") {
        target(
            ".gitignore",
            ".gitattributes",
            ".editorconfig",
            "gradle.properties",
            "gradle/*.toml",
            ".github/**/*.yml",
        )
        trimTrailingWhitespace()
        endWithNewline()
    }
}
