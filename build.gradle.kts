plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.jetbrains.compose) apply false
    alias(libs.plugins.kotlin.compose.compiler) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.detekt) apply false
}

group = "com.chobantonov.jsonfroms"
version = "0.1.0-SNAPSHOT"

subprojects {
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        pluginManager.apply("dev.detekt")
        extensions.configure<dev.detekt.gradle.extensions.DetektExtension>("detekt") {
            failOnSeverity = dev.detekt.gradle.extensions.FailOnSeverity.Never
            basePath.set(rootProject.projectDir)
        }
        tasks.named("check").configure {
            setDependsOn(dependsOn.filterNot {
                it is org.gradle.api.tasks.TaskProvider<*> && it.name == "detekt"
            })
        }
    }
}

tasks.register("kotlinCodeHealth") {
    group = "verification"
    description = "Generate Detekt reports for production Kotlin on JVM and other source sets."
    dependsOn(subprojects.filter { it.name != "examples-compose-android" }.map { module ->
        module.tasks.matching { task ->
            task.name == "detektMainJvm" ||
                (task.name.startsWith("detekt") && !task.name.startsWith("detektBaseline") &&
                    task.name.endsWith("MainSourceSet") &&
                    task.name != "detektCommonMainSourceSet" && task.name != "detektJvmMainSourceSet") ||
                (module.name == "webcomponent" && task.name == "detektCommonMainSourceSet")
        }
    })
}
