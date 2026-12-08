buildscript {
    configurations.classpath {
        resolutionStrategy.eachDependency {
            when {
                requested.group == "io.netty" && !requested.name.startsWith("netty-tcnative") -> useVersion("4.1.137.Final")
                requested.group == "com.google.guava" && requested.name == "guava" -> useVersion("33.7.2-jre")
                requested.group == "org.apache.commons" && requested.name == "commons-compress" -> useVersion("1.27.1")
                requested.group == "org.apache.commons" && requested.name == "commons-lang3" -> useVersion("3.18.0")
                requested.group == "org.bitbucket.b_c" && requested.name == "jose4j" -> useVersion("0.9.6")
                requested.group == "org.bouncycastle" && requested.name in setOf("bcprov-jdk18on", "bcpkix-jdk18on", "bcutil-jdk18on") -> useVersion("1.85")
                requested.group == "org.jdom" && requested.name == "jdom2" -> useVersion("2.0.6.1")
            }
        }
    }
}

plugins {
    id("com.google.devtools.ksp") version "2.3.12" apply false
    id("androidx.room") version "2.8.4" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.4.20" apply false
    id("org.jetbrains.kotlin.android") version "2.4.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
    id("org.jetbrains.compose") version "1.9.3" apply false
    id("com.android.application") version "8.13.2" apply false
    id("com.android.library") version "8.13.2" apply false
}

// Tooling configurations run only during compilation or instrumented tests.
subprojects {
    configurations.configureEach {
        if (name.startsWith("ksp") || name.startsWith("_internal-unified-test-platform") || name == "swiftExportClasspathResolvable") {
            resolutionStrategy.eachDependency {
                when {
                    requested.group == "io.netty" && !requested.name.startsWith("netty-tcnative") -> useVersion("4.1.137.Final")
                    requested.group == "com.google.guava" && requested.name == "guava" -> useVersion("33.7.2-jre")
                    requested.group == "com.google.protobuf" && requested.name in setOf("protobuf-java", "protobuf-javalite", "protobuf-kotlin", "protobuf-kotlin-lite") && requested.version?.startsWith("3.24.") == true -> useVersion("3.25.5")
                    requested.group == "io.opentelemetry" && requested.name in setOf("opentelemetry-api", "opentelemetry-context") -> useVersion("1.67.0")
                }
            }
        }
    }
}
