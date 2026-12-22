pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("androidx.*")
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("androidx.*")
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "XRadioStream"
include(":app")

// ---------------------------------------------------------------------------
// Security pins for vulnerable transitive dependencies.
//
// The Android Gradle Plugin, its tooling (lint, test platform, gRPC) and Media3 pull in
// Netty, Bouncy Castle and Guava versions with known vulnerabilities (Dependabot
// alerts). These rules raise them to patched releases for every project's
// plugin classpath and configurations. A pin only ever raises a version; it
// never downgrades one that is already newer.
// ---------------------------------------------------------------------------
val patchedNetty = "4.1.142.Final"
val patchedBouncyCastle = "1.87"
val patchedGuava = "33.8.0"

fun isOlderThan(current: String, target: String): Boolean {
    val a = Regex("\\d+").findAll(current).map { it.value.toLongOrNull() ?: 0L }.toList()
    val b = Regex("\\d+").findAll(target).map { it.value.toLongOrNull() ?: 0L }.toList()
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0L }
        val y = b.getOrElse(i) { 0L }
        if (x != y) return x < y
    }
    return false
}

fun DependencyResolveDetails.applySecurityPins() {
    val module = requested
    val version = module.version?.takeIf { it.isNotBlank() } ?: return
    val target = when {
        // Netty 4.1.x modules (netty-tcnative uses its own version line, so skip it).
        module.group == "io.netty" &&
            module.name.startsWith("netty-") &&
            !module.name.startsWith("netty-tcnative") &&
            version.startsWith("4.1.") -> patchedNetty

        // Bouncy Castle (bcprov, bcpkix, bcutil) kept on one aligned version.
        module.group == "org.bouncycastle" && module.name.endsWith("-jdk18on") -> patchedBouncyCastle

        // Guava: keep the requested flavor (-android or -jre).
        module.group == "com.google.guava" && module.name == "guava" &&
            (version.endsWith("-android") || version.endsWith("-jre")) ->
            "$patchedGuava-${version.substringAfterLast('-')}"

        else -> return
    }
    if (isOlderThan(version, target)) {
        useVersion(target)
        because("Security fix: upgrade vulnerable transitive build dependency")
    }
}

gradle.allprojects {
    buildscript.configurations.configureEach {
        resolutionStrategy.eachDependency { applySecurityPins() }
    }
    configurations.configureEach {
        resolutionStrategy.eachDependency { applySecurityPins() }
    }
}
