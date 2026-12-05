import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension

plugins {
    base
    id("org.springframework.boot") version "4.2.0" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

allprojects {
    group = "jpabook"
    version = "0.0.1-SNAPSHOT"

    repositories {
        mavenCentral()
    }

    // 서비스는 다른 프로젝트의 코드나 테스트에 의존할 수 없다.
    configurations.configureEach {
        dependencies.whenObjectAdded {
            if (this is ProjectDependency) {
                throw GradleException("Project dependencies are forbidden: ${project.path} -> $this")
            }
        }
    }
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "io.spring.dependency-management")

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(21)
        }
    }

    extensions.configure<DependencyManagementExtension> {
        imports {
            mavenBom("org.springframework.cloud:spring-cloud-dependencies:2026.0.0")
        }
    }

    dependencies {
        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    tasks.named("jar") {
        enabled = false
    }
}

val verifyModuleIsolation = tasks.register("verifyModuleIsolation") {
    group = "verification"
    description = "Checks that no module declares a project dependency."
    doLast {
        allprojects.forEach { module ->
            module.configurations.forEach { configuration ->
                check(configuration.dependencies.none { it is ProjectDependency }) {
                    "Project dependency found in ${module.path}:${configuration.name}"
                }
            }
        }
    }
}

tasks.named("assemble") {
    dependsOn(subprojects.map { "${it.path}:assemble" })
}

tasks.named("check") {
    dependsOn(verifyModuleIsolation)
    dependsOn(subprojects.map { "${it.path}:check" })
}
