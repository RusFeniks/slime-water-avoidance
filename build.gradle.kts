import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    `java-library`
    id("net.neoforged.moddev") version "2.0.144"
}

val modId = project.property("mod_id").toString()
val modVersion = project.property("mod_version").toString()
val minecraftVersion = project.property("minecraft_version").toString()
// Куда копировать готовый мод: задаётся в gradle.properties.
val modsDir = file(project.property("install_mods_dir").toString())

version = modVersion
group = project.property("mod_group_id").toString()

base {
    archivesName = modId
}

repositories {
    mavenCentral()
}

dependencies {
    // Slime Overhaul нужен только для компиляции миксинов, в jar не попадает.
    compileOnly(fileTree(modsDir) {
        include("slimeoverhaul-*.jar")
    })
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

neoForge {
    version = project.property("neo_version").toString()
    parchment {
        mappingsVersion = project.property("parchment_mappings_version").toString()
        minecraftVersion = project.property("parchment_minecraft_version").toString()
    }
    mods {
        create(modId) {
            sourceSet(sourceSets.main.get())
        }
    }

    // ModDevGradle не создаёт run-задачи сам: каждая запись здесь даёт задачу run<Имя>.
    runs {
        create("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        create("server") {
            server()
            programArgument("--nogui")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        create("gameTestServer") {
            type = "gameTestServer"
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        create("data") {
            data()
            programArguments.addAll(
                "--mod", modId, "--all",
                "--output", file("src/generated/resources/").absolutePath,
                "--existing", file("src/main/resources/").absolutePath
            )
        }
    }
}

// Общее правило имени файла: <mod_id>-<mod_version>-<minecraft_version>-neoforge.jar
tasks.named<Jar>("jar") {
    archiveFileName.set("$modId-$modVersion-$minecraftVersion-neoforge.jar")
}

// Подстановка ${...} в шаблон META-INF/neoforge.mods.toml
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val props = mapOf(
        "minecraft_version" to minecraftVersion,
        "minecraft_version_range" to project.property("minecraft_version_range").toString(),
        "neo_version" to project.property("neo_version").toString(),
        "loader_version_range" to project.property("loader_version_range").toString(),
        "mod_id" to modId,
        "mod_name" to project.property("mod_name").toString(),
        "mod_license" to project.property("mod_license").toString(),
        "mod_version" to modVersion,
        "slimeoverhaul_version_range" to project.property("slimeoverhaul_version_range").toString()
    )
    inputs.properties(props)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(props)
    }
    from("src/main/templates")
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}

sourceSets.main.get().resources.srcDir(generateModMetadata)

// Удаляет в mods/ только предыдущие версии этого же мода.
val cleanOldModJars = tasks.register<Delete>("cleanOldModJars") {
    delete(fileTree(modsDir) {
        include("$modId-*.jar")
    })
}

// Собирает jar, убирает предыдущие версии этого же мода и копирует свежий в mods.
tasks.register<Copy>("installMod") {
    dependsOn(tasks.named("jar"), cleanOldModJars)
    outputs.upToDateWhen { false }
    from(tasks.named<Jar>("jar").flatMap { it.archiveFile })
    into(modsDir)
}
