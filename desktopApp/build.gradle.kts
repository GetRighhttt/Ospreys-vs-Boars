import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/**
 * Configures the desktop JVM launcher and Compose desktop runtime.
 *
 * The shared module supplies the screen. Compose desktop supplies windowing
 * and the runtime for this operating system. mainClass points to the generated
 * JVM class containing the top-level main function in Main.kt.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        jvmMain.dependencies {
            implementation(project(":shared"))
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.resources)
        }
        jvmTest.dependencies {
            implementation(project(":gameCore"))
            implementation(kotlin("test"))
        }
    }
}

tasks.withType<Test>().configureEach {
    systemProperty(
        "java.util.prefs.PreferencesFactory",
        "com.stefan.floridaclassic.InMemoryPreferencesFactory",
    )
}

compose.desktop {
    application {
        mainClass = "com.stefan.floridaclassic.MainKt"

        nativeDistributions {
            val storeBuild = providers.gradleProperty("macAppStore").orNull == "true"
            if (storeBuild) {
                outputBaseDir.set(layout.buildDirectory.dir("compose/mac-app-store"))
            }

            targetFormats(TargetFormat.Pkg)
            packageName = "Ospreys vs Boars"
            packageVersion = "2.0.0"
            vendor = "Stefan Bayne"
            copyright = "Copyright © 2026 Stefan Bayne"
            modules("java.desktop", "java.prefs", "jdk.unsupported")

            macOS {
                appStore = storeBuild
                bundleID = "com.stefan.floridaclassic"
                appCategory = "public.app-category.sports-games"
                minimumSystemVersion = "13.0"
                packageBuildVersion = providers.gradleProperty("macBuildNumber").getOrElse("4")
                iconFile.set(project.file("packaging/macos/app-icon.icns"))

                if (storeBuild) {
                    provisioningProfile.set(project.file(
                        providers.gradleProperty("macProvisioningProfile")
                            .getOrElse("packaging/macos/profiles/embedded.provisionprofile"),
                    ))
                    runtimeProvisioningProfile.set(project.file(
                        providers.gradleProperty("macRuntimeProvisioningProfile")
                            .getOrElse("packaging/macos/profiles/runtime.provisionprofile"),
                    ))
                    entitlementsFile.set(project.file("packaging/macos/AppStore.entitlements"))
                    runtimeEntitlementsFile.set(project.file("packaging/macos/Runtime.entitlements"))
                    signing {
                        sign.set(true)
                    }
                }
            }
        }
    }
}
