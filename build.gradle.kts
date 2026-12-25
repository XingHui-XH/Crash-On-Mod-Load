plugins {
    java
}

sourceSets.main {
    java.setSrcDirs(listOf("src"))
}

val mindustryVersion = "v160.8"
val isWindows = System.getProperty("os.name").lowercase().contains("windows")
val sdkRoot: String? = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
val projectName = project.name

repositories {
    mavenCentral()

    ivy {
        url = uri("https://github.com/")
        patternLayout {
            val pattern = when(mindustryVersion){
                "latest" -> "/[organisation]/[module]/releases/[revision]/download/dependencies.jar"
                "be" -> "/[organisation]/[module]/releases/download/master/[revision].jar"
                else -> "/[organisation]/[module]/releases/download/[revision]/dependencies.jar"
            }
            val path = pattern.substring(0, pattern.lastIndexOf('/'))

            artifact("$path/[classifier].jar")
            artifact(pattern.replaceFirst(Regex("""\.jar$"""), "(-[classifier]).jar"))
        }
        metadataSources { artifact() }

        content {
            if(mindustryVersion == "be"){
                includeVersion("Anuken", "MindustryBuilds", "latest")
            }else{
                includeVersion("Anuken", "Mindustry", mindustryVersion)
            }
        }
    }

    maven { url = uri("https://jitpack.io") }
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

dependencies {
    compileOnly(if(mindustryVersion == "be") "Anuken:MindustryBuilds:latest" else "Anuken:Mindustry:$mindustryVersion")
    compileOnly("com.github.Anuken.Arc:arc-core:$mindustryVersion")
    compileOnly("org.jetbrains:annotations:26.0.2")
}

tasks.jar {
    archiveFileName.set("${projectName}Desktop.jar")

    from(configurations.runtimeClasspath.map { files ->
        files.map { if(it.isDirectory) it else zipTree(it) }
    })

    from(projectDir) {
        include("mod.hjson")
        include("icon.png")
    }

    from("assets/") {
        include("**")
    }
}

val jarAndroid = tasks.register("jarAndroid") {
    description = "寻找D8和Android SDK"
    dependsOn(tasks.jar)

    doLast {
        val sdk = sdkRoot?.let { File(it) }
        if (sdk == null || !sdk.exists()) {
            throw GradleException("找不到 Android SDK。请确保在 ~/.bashrc 中设置了 ANDROID_HOME")
        }

        val buildToolsDir = File(sdk, "build-tools").listFiles()
            ?.filter { it.isDirectory }
            ?.sortedDescending()
            ?.firstOrNull { File(it, if (isWindows) "d8.bat" else "d8").exists() }
            ?: throw GradleException("在 SDK 中找不到 build-tools。请确认是否安装了 build-tools。")

        val d8 = File(buildToolsDir, if (isWindows) "d8.bat" else "d8").absolutePath

        val platformRoot = File(sdk, "platforms").listFiles()
            ?.filter { it.isDirectory }
            ?.sortedDescending()
            ?.firstOrNull { File(it, "android.jar").exists() }
            ?: throw GradleException("找不到 android.jar。请确认安装了 platforms。")

        val classpath = buildSet {
            addAll(configurations.compileClasspath.get().files)
            addAll(configurations.runtimeClasspath.get().files)
            add(File(platformRoot, "android.jar"))
        }

        val command = buildList {
            add(d8)
            classpath.forEach { addAll(listOf("--classpath", it.path)) }
            addAll(listOf("--min-api", "21")) // Mindustry 要求最低 21
            addAll(listOf("--output", "${projectName}Android.jar"))
            add("${projectName}Desktop.jar")
        }

        println("正在使用 D8: $d8")
        val exitCode = ProcessBuilder(command)
            .directory(layout.buildDirectory.dir("libs").get().asFile)
            .inheritIO()
            .start()
            .waitFor()

        if (exitCode != 0) throw GradleException("D8 执行失败，退出码: $exitCode")
    }
}

tasks.register<Jar>("deploy") {
    description = "构建"
    dependsOn(jarAndroid, tasks.jar)
    archiveFileName.set("$projectName.jar")

    val libs = layout.buildDirectory.dir("libs")
    from(provider {
        listOf(
            zipTree(libs.get().file("${projectName}Desktop.jar")),
            zipTree(libs.get().file("${projectName}Android.jar"))
        )
    })

    doLast {
        libs.get().file("${projectName}Android.jar").asFile.delete()
    }
}

val jarFileProvider = layout.buildDirectory.file("libs/${projectName}.jar")

val modsDir = if (isWindows) {
    File(System.getenv("APPDATA"), "Mindustry/mods")
} else {
    File(System.getProperty("user.home"), ".local/share/Mindustry/mods")
}
val desktopDir = File(System.getProperty("user.home"), "Desktop")

val copyToMods = tasks.register<Copy>("copyToMods") {
    description = "将 mod 复制到 Mindustry 的 mods 目录"
    dependsOn("deploy")
    from(jarFileProvider)
    into(modsDir)
}

val copyToDesktop = tasks.register<Copy>("copyToDesktop") {
    description = "将 mod 复制到桌面"
    dependsOn("deploy")
    from(jarFileProvider)
    into(desktopDir)
}

tasks.register("installMod") {
    dependsOn(copyToMods, copyToDesktop)
    group = "build"
    description = "打包完成后自动复制到 Mindustry 的 mods 目录和桌面"
    doLast {
        println("模组已成功复制到:")
        println("   -> ${modsDir.absolutePath}")
        println("   -> ${desktopDir.absolutePath}")
    }
}