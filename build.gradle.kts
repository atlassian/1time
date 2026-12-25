import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.ktlint)
  alias(libs.plugins.dokka)
  id("maven-publish")
  id("signing")
}

repositories {
  mavenCentral()
}

java {
  withSourcesJar()
  withJavadocJar()
}

dependencies {
  implementation(libs.kotlin.stdlib)
  implementation(libs.commonsCodecs)
  implementation(libs.kotlinx.coroutinesCore)

  testImplementation(libs.mockk)
  testImplementation(libs.kotest.runnerJUnit5)
  testImplementation(libs.kotest.property)
}

group = "com.atlassian"
version = "2.2.0"
description = "onetime"

val javaVersion = JavaVersion.VERSION_1_8

tasks.withType<JavaCompile> {
  options.encoding = "UTF-8"
  sourceCompatibility = javaVersion.toString()
  targetCompatibility = javaVersion.toString()
}

tasks.withType<KotlinCompile> {
  compilerOptions {
    // Default to JVM 1.8 for main source (backward compatibility)
    jvmTarget.set(JvmTarget.JVM_1_8)
    freeCompilerArgs.addAll(
      listOf(
        "-progressive",
        "-java-parameters",
        "-opt-in=kotlin.time.ExperimentalTime",
        "-opt-in=kotlin.RequiresOptIn",
      ),
    )

    // https://youtrack.jetbrains.com/issue/KTIJ-1224
    // This is really an IDE bug.
    // Without explicit languageVersion the Gradle build does compile 1.5 structures (sealed interfaces). So, for Gradle the value is 1.5.
    // The wrong value is only in IDE settings.
    languageVersion.set(KotlinVersion.KOTLIN_2_2)
    apiVersion.set(KotlinVersion.KOTLIN_2_2)
  }
}

// Compile tests with JVM 17 to match test dependencies (mockk, kotest)
tasks.named<KotlinCompile>("compileTestKotlin") {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

// Compile test Java code with JVM 17 to match Kotlin tests
tasks.named<JavaCompile>("compileTestJava") {
  sourceCompatibility = JavaVersion.VERSION_17.toString()
  targetCompatibility = JavaVersion.VERSION_17.toString()
}

tasks {
  jar {
    manifest {
      attributes["Automatic-Module-Name"] = "onetime"
    }
  }

  // This task is added by Gradle when we use java.withJavadocJar()
  named<Jar>("javadocJar") {
    from(dokkaGenerate)
  }

  test {
    useJUnitPlatform()
    dependsOn(jar)
    systemProperty("onetime.jar", jar.get().archiveFile.get().asFile.absolutePath)
  }

  publishing {
    publications {
      create<MavenPublication>("release") {
        from(project.components["java"])
        pom {
          packaging = "jar"
          name.set(project.name)
          description.set("TOTP and HOTP generator and validator for multi-factor authentication")
          url.set("https://github.com/atlassian/1time")
          scm {
            connection.set("git@github.com:atlassian/1time.git")
            url.set("https://github.com/atlassian/1time.git")
          }
          developers {
            developer {
              id.set("docampoherrera")
              name.set("Diego Ocampo")
              email.set("docampoherrera@atlassian.com")
            }
          }
          licenses {
            license {
              name.set("Apache License 2.0")
              url.set("https://www.apache.org/licenses/LICENSE-2.0")
              distribution.set("repo")
            }
          }
        }
      }
    }

    repositories {
      maven {
        url = uri("https://packages.atlassian.com/maven-central")
        credentials {
          username = System.getenv("ARTIFACTORY_USERNAME")
          password = System.getenv("ARTIFACTORY_API_KEY")
        }
      }
    }
  }

  signing {
    useInMemoryPgpKeys(
      System.getenv("SIGNING_KEY"),
      System.getenv("SIGNING_PASSWORD"),
    )
    sign(publishing.publications["release"])
  }
}
