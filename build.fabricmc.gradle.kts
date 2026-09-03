plugins {
	id("mod-platform")
	id("net.fabricmc.fabric-loom")
}

val projectVersion = stonecutter.current.version
val semver = if (stonecutter.current.version == "26.3") "26.3-alpha.10" else stonecutter.current.version
val realver = if (stonecutter.current.version == "26.3") "26.3-snapshot-10" else stonecutter.current.version
val jeiMcVersion = "26.2"

platform {
	loader = "fabric"
	dependencies {
		required("minecraft") {
			versionRange = semver
		}
		required("fabric-api") {
			slug("fabric-api")
			versionRange = ">=${prop("fabric_api_version")}"
		}
		required("factory_api") {
			slug("factory-api")
			versionRange = ">=${prop("factory_api_version")}"
		}
		required("fabricloader") {
			versionRange = ">=${libs.fabric.loader.get().version}"
		}
		optional("modmenu") {}
	}
}

configurations.configureEach {
	resolutionStrategy {
		force("net.fabricmc:fabric-loader:${prop("fabric_loader_version")}")
	}
}

loom {
	// Input in the shared `src/` directory; output in `versions/.../build/`
	val awFile = rootProject.file(platform.awFile)
	accessWidenerPath = sc.process(awFile, "build/processed.aw")
	runs.named("client") {
		client()
		ideConfigGenerated(true)
		runDir = "run/"
		environment = "client"
		programArgs("--username=Dev")
		configName = "Fabric Client"
	}
	runs.named("server") {
		server()
		ideConfigGenerated(true)
		runDir = "run/"
		environment = "server"
		configName = "Fabric Server"
	}
}

fabricApi {
	configureDataGeneration {
		outputDirectory = file("${rootDir}/versions/datagen/${projectVersion.split("-")[0]}/src/main/generated")
		client = true
	}
}

repositories {
	mavenCentral()
	if (projectVersion == "26.3") {
		strictMaven("https://maven.terraformersmc.com/repository/maven-releases", "com.terraformersmc") { name = "TerraformersMC" }
	} else {
		strictMaven("https://maven.terraformersmc.com/", "com.terraformersmc") { name = "TerraformersMC" }
	}
	strictMaven("https://api.modrinth.com/maven", "maven.modrinth") { name = "Modrinth" }
	mavenLocal()
	maven("https://raw.githubusercontent.com/Kyubion-Studios/Mod-Resources/main/maven/") { name = "Kyubion Mod Resources" }
	maven("https://maven.isxander.dev/releases")
	maven("https://maven.caffeinemc.net/releases") { name = "CaffeineMC" }
	maven("https://maven.blamejared.com/") { name = "Jared's maven" }
	maven("https://modmaven.dev") { name = "ModMaven" }
}

dependencies {
	minecraft("com.mojang:minecraft:${realver}")
	implementation(libs.fabric.loader)
	implementation("net.fabricmc.fabric-api:fabric-api:${prop("fabric_api_version")}")
	compileOnly("com.terraformersmc:modmenu:${prop("modmenu_version")}")
	if (projectVersion != "26.3") api(include(prop("sdl_dependency")) as Any)
	api("wily.factory_api:factory_api-fabric:${projectVersion}-${prop("factory_api_version")}") {
		exclude("com.terraformersmc")
	}

//	compileOnly("maven.modrinth:world-host:${prop("world_host_version")}")
	compileOnly("maven.modrinth:vivecraft:${prop("vivecraft_version")}")
	compileOnly("net.caffeinemc:sodium-fabric:${prop("sodium_version")}")
	compileOnly("maven.modrinth:iris:${prop("iris_version")}")
	compileOnly("maven.modrinth:nostalgic-tweaks:${prop("nt_version")}")
	compileOnly("maven.modrinth:flashback:${prop("flashback_version")}")
	compileOnly("maven.modrinth:bisect-mod:z62iwoR1")
	compileOnly("mezz.jei:jei-${jeiMcVersion}-fabric-api:${prop("jei_version")}") {
		exclude("net.fabricmc")
		exclude("net.fabricmc.fabric-api")
	}
	compileOnly("mezz.jei:jei-${jeiMcVersion}-fabric:${prop("jei_version")}") {
		exclude("net.fabricmc")
		exclude("net.fabricmc.fabric-api")
	}

	implementation(libs.moulberry.mixinconstraints)
	include(libs.moulberry.mixinconstraints)
	api(include("org.apache.httpcomponents:httpclient:4.5.14") as Any)
	api(include("org.apache.httpcomponents:httpcore:4.4.16") as Any)
	api(include("commons-logging:commons-logging:1.2") as Any)
	api(include("commons-codec:commons-codec:1.11") as Any)
}

tasks.withType<Javadoc> {
	enabled = false
}
