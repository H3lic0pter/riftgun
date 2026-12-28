plugins {
    java
    id("net.neoforged.moddev") version "2.0.144"
}

group = property("mod_group_id") as String
// Jar name carries the Minecraft version and a v-prefixed mod version so the
// two nodes never collide (riftgun-1.21.1-v0.1.0-rc.1.jar vs
// riftgun-26.1.2-v0.1.0-beta.6.jar); mods.toml still expands the bare mod_version.
version = "${property("minecraft_version")}-v${property("mod_version")}"

base {
    archivesName = property("mod_id") as String
}

// Each node declares its own JDK via java_version in versions/<node>/gradle.properties.
java.toolchain.languageVersion = JavaLanguageVersion.of(property("java_version") as String)

repositories {
    mavenCentral()
    maven {
        name = "Gegy"
        url = uri("https://maven.gegy.dev")
        content { includeGroup("dev.lambdaurora.lambdynamiclights") }
    }
    maven {
        name = "Modrinth"
        url = uri("https://api.modrinth.com/maven")
        content { includeGroup("maven.modrinth") }
    }
    maven {
        name = "Jared Maven"
        url = uri("https://maven.blamejared.com")
        content {
            includeGroup("mezz.jei")
            includeGroup("info.journeymap")
        }
    }
    maven {
        name = "Xaero Maven"
        url = uri("https://chocolateminecraft.com/maven")
        content {
            includeGroup("xaero.minimap")
            includeGroup("xaero.lib")
        }
    }
}

val optionalClientCompileOnly = configurations.create("optionalClientCompileOnly")
val optionalClientRuntimeOnly = configurations.create("optionalClientRuntimeOnly")
configurations.compileOnly.get().extendsFrom(optionalClientCompileOnly)
// ModDevGradle wires Minecraft/NeoForge into the main source set only; tests that
// touch Minecraft types need the same dependencies on their compile and runtime paths.
configurations.configureEach {
    if (name == "modDevCompileDependencies") {
        configurations.testCompileClasspath.get().extendsFrom(this)
    }
    if (name == "modDevRuntimeDependencies") {
        configurations.testRuntimeClasspath.get().extendsFrom(this)
    }
}

neoForge {
    version = property("neoforge_version") as String
    mods {
        create("riftgun") {
            sourceSet(sourceSets.main.get())
        }
    }
    runs {
        create("client") {
            client()
            additionalRuntimeClasspathConfiguration.extendsFrom(optionalClientRuntimeOnly)
            systemProperty("riftgun.guiCapture", System.getProperty("riftgun.guiCapture", "false"))
            systemProperty("riftgun.guiCaptureScale", System.getProperty("riftgun.guiCaptureScale", "0"))
            systemProperty("riftgun.radialCapture", System.getProperty("riftgun.radialCapture", "false"))
            loadedMods.set(mods)
        }
        create("server") {
            server()
            loadedMods.set(mods)
        }
    }
}

// Per-version private sources (versions/<node>/src): same-FQCN files here
// override the shared tree. Only mounted when the directory exists.
val node = sc.current.project
sourceSets.main {
    if (file("versions/$node/src/main/java").isDirectory) {
        java.srcDir("versions/$node/src/main/java")
    }
    // Keep game resource IDs stable. Enable each shared art folder with its registrations.
    val groups = findProperty("adventure_assets")?.toString().orEmpty()
    for (group in groups.split(',').map { it.trim() }.filter { it.isNotEmpty() }) {
        val folder = rootProject.file("src/adventure/$group")
        require(folder.resolve("assets/riftgun").isDirectory) { "Missing adventure assets: $group" }
        resources.srcDir(folder)
    }
    if (file("versions/$node/src/main/resources").isDirectory) {
        // Node resources shadow shared ones (e.g. version-specific item
        // models), so mount them first and let processResources exclude
        // duplicates in favour of the node copy.
        resources.setSrcDirs(listOf(file("versions/$node/src/main/resources")) + resources.srcDirs)
    }
}

dependencies {
    val infinityVersion = findProperty("infinity_version") as String?
    if (infinityVersion != null) {
        compileOnly("maven.modrinth:infinite-dimensions:$infinityVersion") { isTransitive = false }
        testImplementation("maven.modrinth:infinite-dimensions:$infinityVersion") { isTransitive = false }
        if (providers.gradleProperty("withInfinity").orNull == "true") {
            runtimeOnly("maven.modrinth:infinite-dimensions:$infinityVersion") { isTransitive = false }
            runtimeOnly("maven.modrinth:architectury-api:13.0.11+neoforge") { isTransitive = false }
            runtimeOnly("maven.modrinth:cloth-config:15.0.140+neoforge") { isTransitive = false }
        }
    }
    // Optional client integrations are never bundled. Each node declares its
    // own versions; nodes without a property simply skip that integration.
    val lambDynamicLightsVersion = findProperty("lambdynamiclights_version") as String?
    if (lambDynamicLightsVersion != null) {
        val coordinate =
            "dev.lambdaurora.lambdynamiclights:lambdynamiclights-api:$lambDynamicLightsVersion"
        if ((property("minecraft_version") as String).startsWith("1.")) {
            // LambDynamicLights publishes a dedicated Mojmap API variant before 26.1.
            val mappingsAttribute = org.gradle.api.attributes.Attribute.of(
                "net.minecraft.mappings", String::class.java)
            attributesSchema { attribute(mappingsAttribute) }
            add(optionalClientCompileOnly.name, coordinate) {
                attributes { attribute(mappingsAttribute, "mojmap") }
            }
        } else {
            optionalClientCompileOnly(coordinate)
        }
    }
    val immersivePortalsVersion = findProperty("immersive_portals_version") as String?
    if (immersivePortalsVersion != null) {
        optionalClientCompileOnly(
            "maven.modrinth:immersive-portals-neoforge:$immersivePortalsVersion"
        )
    }
    val jeiVersion = findProperty("jei_version") as String?
    if (jeiVersion != null) {
        val jeiApi = "mezz.jei:jei-${property("minecraft_version")}-neoforge-api:$jeiVersion"
        val jeiFull = "mezz.jei:jei-${property("minecraft_version")}-neoforge:$jeiVersion"
        // Present only in development runs.
        optionalClientCompileOnly(jeiApi)
        optionalClientRuntimeOnly(jeiFull)
        // The JEI bridge and its registration tests compile against the API.
        testImplementation(jeiApi)
    }
    val journeyMapApiVersion = findProperty("journeymap_api_version") as String?
    if (journeyMapApiVersion != null) {
        optionalClientCompileOnly(
            "info.journeymap:journeymap-api-neoforge:$journeyMapApiVersion"
        )
    }
    val xaeroArtifact = findProperty("xaero_minimap_artifact") as String?
    val xaeroVersion = findProperty("xaero_minimap_version") as String?
    if (xaeroArtifact != null && xaeroVersion != null) {
        optionalClientCompileOnly("xaero.minimap:$xaeroArtifact:$xaeroVersion")
    }
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.9.2")
    testImplementation("org.mockito:mockito-core:5.21.0")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.9.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.9.2")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    systemProperty("riftgun.processedAssets", layout.buildDirectory.dir("resources/main/assets").get().asFile)
    systemProperty("riftgun.node", node)
    // Tests reference root-relative paths (src/main/java, src/main/resources);
    // node builds run from versions/<node>/, so anchor the working dir at the tree root.
    workingDir(rootProject.projectDir)
}

tasks.jar {
    val fixtures = rootProject.fileTree("tools/acid-gametest") { include("**/*.java") }
        .files.map { it.nameWithoutExtension }.toSet()
    inputs.property("excludedGameTests", fixtures.sorted())
    eachFile {
        if (name.endsWith(".class") && name.removeSuffix(".class").substringBefore('$') in fixtures)
            throw GradleException("GameTest class in production jar: $path")
    }
    // Stonecutter nodes run this script from versions/<node>/; the LICENSE lives at the tree root.
    from(rootProject.layout.projectDirectory.file("LICENSE")) { into("META-INF") }
}

val apiJar = tasks.register<Jar>("apiJar") {
    group = "build"
    description = "Builds the standalone Rift Gun integration API artifact."
    archiveClassifier.set("api")
    from(sourceSets.main.get().output)
    from(rootProject.layout.projectDirectory.file("LICENSE")) { into("META-INF") }
    include("dev/riftgun/api/**")
    include("LICENSE")
    dependsOn(tasks.classes)
}

val apiSourcesJar = tasks.register<Jar>("apiSourcesJar") {
    group = "build"
    description = "Builds sources for the standalone Rift Gun integration API."
    archiveClassifier.set("api-sources")
    from(sourceSets.main.get().allSource)
    from(rootProject.layout.projectDirectory.file("LICENSE")) { into("META-INF") }
    include("dev/riftgun/api/**")
    include("LICENSE")
}

artifacts {
    add("archives", apiJar)
    add("archives", apiSourcesJar)
}

tasks.named<Test>("test") {
    val apiArchive = apiJar.flatMap { it.archiveFile }
    val apiSourcesArchive = apiSourcesJar.flatMap { it.archiveFile }
    dependsOn(apiJar, apiSourcesJar)
    inputs.files(apiArchive, apiSourcesArchive)
    doFirst {
        systemProperty("riftgun.apiJar", apiArchive.get().asFile.absolutePath)
        systemProperty("riftgun.apiSourcesJar", apiSourcesArchive.get().asFile.absolutePath)
    }
}

// NeoGradle expanded these placeholders in mods.toml; ModDevGradle does not.
tasks.processResources {
    val metadata = mapOf(
        "mod_id" to project.property("mod_id") as String,
        "mod_version" to project.property("mod_version") as String,
        "mod_name" to project.property("mod_name") as String,
        "neoforge_version" to project.property("neoforge_version") as String,
        "minecraft_version" to project.property("minecraft_version") as String,
    )
    inputs.properties(metadata)
    // Node resource dirs shadow shared ones per version (see sourceSets above).
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(metadata)
    }
}
