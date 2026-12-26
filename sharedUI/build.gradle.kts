@file:OptIn(ExperimentalWasmDsl::class)

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.metro)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ktorfit)
}

ktorfit {
    compilerPluginVersion.set("2.3.5")
}

kotlin {
    jvmToolchain(21)
    android {
        namespace = "com.daniebeler.pfpixelix"
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 26

        androidResources { enable = true }
        compilerOptions { jvmTarget = JvmTarget.JVM_17 }

        withHostTest {}
    }

    jvm()

    listOf(
        iosArm64(), iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    wasmJs {
        browser()

        binaries.executable()
    }

    sourceSets {
        applyDefaultHierarchyTemplate()

        val skikoMain by creating {
            dependsOn(commonMain.get())
            iosMain.get().dependsOn(this)
            jvmMain.get().dependsOn(this)
            webMain.get().dependsOn(this)
        }

        val nonWebMain by creating {
            dependsOn(commonMain.get())
            androidMain.get().dependsOn(this)
            iosMain.get().dependsOn(this)
            jvmMain.get().dependsOn(this)
        }

        commonMain.dependencies {
            //compose
            api(libs.runtime)
            implementation(libs.ui)
            implementation(libs.jetbrains.material)
            implementation(libs.material3)
            implementation(libs.components.resources)
            implementation(libs.compose.ui.graphics)
            implementation(libs.compose.navigationevent)
            implementation(libs.compose.preview)
            //logger
            implementation(libs.kermit)

            //html parser
            implementation(libs.ksoup)

            //kotlinx
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.collections.immutable)

            //ktor
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.serialization)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.logging)

            //ktorfit
            implementation(libs.ktorfit)
            implementation(libs.ktorfit.call)

            //DI
            implementation(libs.metro.viewmodel.compose)

            //datastore
            implementation(libs.androidx.datastore.preferences)

            //database
            implementation(libs.androidx.room.runtime)

            //file picker
            implementation(libs.filekit.compose)

            //lifecycle
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.savedstate)

            //navigation
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.jetbrains.lifecycle.viewmodel.navigation3)

            //annotation
            implementation(libs.androidx.annotation)

            //disk io
            implementation(libs.okio)

            //image loader
            implementation(libs.coil.compose)
            implementation(libs.coil.network)
            implementation(libs.coil.svg)

            //image crop
            implementation(libs.krop)

            //video player
            implementation(libs.mediamp.all)
        }

        nonWebMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }

        webMain.dependencies {
            implementation(libs.navigation3.browser)
            implementation(libs.androidx.sqlite.web)
            npm("@sqlite.org/sqlite-wasm", libs.versions.sqliteWasm.get())
        }

        androidMain.dependencies {
            implementation(libs.androidx.exifinterface)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)

            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.browser)

            implementation(libs.material)

            //media
            implementation(libs.coil.gif)
            implementation(libs.coil.video)

            // widget
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.androidx.glance.material3)
            // work Manager
            implementation(libs.androidx.work.runtime.ktx)

            //blurhash
            implementation(libs.vanniktech.blurhash)
            implementation(libs.unifiedpush.connector)
            implementation(libs.embedded.fcm.distributor)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)

            //blurhash
            implementation(libs.vanniktech.blurhash)
        }

        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.slf4j.simple)
            implementation(libs.metadata.extractor)
            runtimeOnly(libs.mediamp.mpv.runtime)
            //blurhash
            implementation(libs.vanniktech.blurhash)
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}

val generateVersionResources = tasks.register("generateVersionResources") {
    // The Flatpak sandbox has no .git directory, so CI passes the hash as a Gradle property
    val commitHash = providers.gradleProperty("app.commitHash").orElse(
        providers.exec {
            workingDir(rootProject.layout.projectDirectory)
            commandLine("git", "rev-parse", "HEAD")
            isIgnoreExitValue = true
        }.standardOutput.asText.map { it.trim().ifEmpty { "unknown" } }
    )

    inputs.property("versionName", providers.gradleProperty("app.versionName"))
    inputs.property("versionCode", providers.gradleProperty("app.versionCode"))
    inputs.property("commitHash", commitHash)
    outputs.file(layout.projectDirectory.file("src/commonMain/composeResources/values/version.xml"))

    doLast {
        fun xmlEscape(value: String) = value.replace("&", "&amp;")
            .replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")

        outputs.files.singleFile.apply {
            parentFile.mkdirs()
            writeText(
                """
                <resources>
                    <string name="version_name">${xmlEscape(inputs.properties.getValue("versionName").toString())}</string>
                    <string name="version_code">${xmlEscape(inputs.properties.getValue("versionCode").toString())}</string>
                    <string name="version_commit_hash">${xmlEscape(inputs.properties.getValue("commitHash").toString().take(8))}</string>
                </resources>
                """.trimIndent() + "\n"
            )
        }
    }
}

// Refreshes the bundled server list. Run it by hand before a release and commit the result, it is
// deliberately not part of the build: ./gradlew :sharedUI:updateServerList
tasks.register("updateServerList") {
    group = "pixelix"
    description = "Updates files/servers.json with the active servers known to Fedisea"

    val serversFile = layout.projectDirectory.file("src/commonMain/composeResources/files/servers.json").asFile
    val allowShrinking = providers.gradleProperty("allowShrinking").isPresent

    doLast {
        // Key in servers.json to the case-sensitive software name on Fedisea
        val platforms = mapOf(
            "mastodon" to "mastodon",
            "pixelfed" to "pixelfed",
            "vernissage" to "Vernissage",
            "lemmy" to "lemmy",
            "loops" to "loops",
            "misskey" to "misskey",
            "peertube" to "peertube"
        )
        // Most of these servers don't report active users, so a missing count doesn't mean inactive
        val platformsWithoutActivity = setOf("misskey")
        val pageSize = 1000
        val domainRegex = Regex("[a-z0-9-]+(\\.[a-z0-9-]+)+")
        val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build()

        fun fetchPage(software: String, page: Int): Map<*, *> {
            val url = "https://api.fedisea.surf/v1/instances" +
                "?software=$software&size=$pageSize&page=$page&sort=activeUsersMonth&order=desc"
            val request = HttpRequest.newBuilder(URI(url)).timeout(Duration.ofSeconds(60)).build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() != 200) throw GradleException("$url returned ${response.statusCode()}")
            return JsonSlurper().parseText(response.body()) as Map<*, *>
        }

        fun fetchActiveDomains(software: String, keepUnknownActivity: Boolean): Set<String> {
            val domains = sortedSetOf<String>()
            var page = 0
            while (true) {
                val response = fetchPage(software, page++)
                val servers = (response["data"] as List<*>).map { it as Map<*, *> }
                val active = servers.filter {
                    (it["activeUsersMonth"] as? Number)?.let { users -> users.toInt() > 0 } ?: keepUnknownActivity
                }
                active.map { it["domain"].toString().lowercase() }.filterTo(domains) { domainRegex.matches(it) }
                // Sorted by activity with unknown counts last, so the first inactive server ends the list
                val reachedInactive = !keepUnknownActivity && active.size < servers.size
                if (reachedInactive || response["hasNext"] != true) return domains
            }
        }

        val oldDomains = (JsonSlurper().parse(serversFile) as Map<*, *>).mapValues { (it.value as List<*>).size }
        val newDomains = platforms.mapValues { (platform, software) ->
            fetchActiveDomains(software, keepUnknownActivity = platform in platformsWithoutActivity)
        }

        // Nothing is written if the response looks broken
        newDomains.forEach { (platform, domains) ->
            val oldSize = oldDomains[platform] ?: 0
            logger.lifecycle("$platform: $oldSize -> ${domains.size} servers")
            if (domains.isEmpty()) throw GradleException("Fedisea returned no active $platform servers")
            if (domains.size < oldSize / 2 && !allowShrinking) {
                throw GradleException("$platform lost more than half of its servers, pass -PallowShrinking if that is correct")
            }
        }
        val duplicates = newDomains.values.flatten().groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        if (duplicates.isNotEmpty()) throw GradleException("Listed for several platforms: $duplicates")

        serversFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(newDomains)) + "\n")
    }
}

// Xcode consumes these generated plists after its Gradle build phase.
tasks.register("generateIosInfoPlist") {
    val appPlist = rootProject.layout.projectDirectory.file("iosApp/iosApp/Info.plist")
    val nsePlist = rootProject.layout.projectDirectory.file("iosApp/NotificationServiceExtension/Info.plist")
    val appOut = rootProject.layout.projectDirectory.file("iosApp/build/generated/Info.plist")
    val nseOut = rootProject.layout.projectDirectory.file("iosApp/build/generated/NotificationServiceExtension-Info.plist")

    inputs.files(appPlist, nsePlist)
    inputs.property("versionName", providers.gradleProperty("app.versionName"))
    inputs.property("versionCode", providers.gradleProperty("app.versionCode"))
    outputs.files(appOut, nseOut)

    doLast {
        val versionName = inputs.properties.getValue("versionName").toString()
        val versionCode = inputs.properties.getValue("versionCode").toString()
        listOf(appPlist to appOut, nsePlist to nseOut).forEach { (inputFile, outputFile) ->
            val template = inputFile.asFile.readText()
            outputFile.asFile.apply {
                parentFile.mkdirs()
                writeText(
                    template.replace("@APP_VERSION_NAME@", versionName)
                        .replace("@APP_VERSION_CODE@", versionCode)
                )
            }
        }
    }
}

compose.resources {
    packageOfResClass = "pixelix.app.generated.resources"
}

dependencies {
    androidRuntimeClasspath(libs.ui.tooling)

    listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64", "kspWasmJs").forEach {
        add(it, libs.androidx.room.compiler)
    }
}

tasks.configureEach {
    if (name == "convertXmlValueResourcesForCommonMain") dependsOn(generateVersionResources)
}
