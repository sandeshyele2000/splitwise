// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

val checkDesignSystemUsage =
    tasks.register("checkDesignSystemUsage") {
        group = "verification"
        description = "Requires app and Storybook UI primitives to come from :designsystem."
        val sources =
            files(
                fileTree("app/src") { include("**/*.kt") },
                fileTree("storybook/src") { include("**/*.kt") },
            )
        val root = layout.projectDirectory.asFile
        val legacyComponents = file("app/src/main/java/com/sandesh/spliteasy/core/designsystem")
        inputs.files(sources)
        doLast {
            val material = Regex("""\bandroidx\.compose\.material(?:3)?\.""")
            val basicText = Regex("""\bandroidx\.compose\.foundation\.text\.BasicText""")
            val localComponent = Regex("""\bfun\s+SE[A-Z]\w*\s*\(""")
            val violations =
                sources.files.filter { source ->
                    val text = source.readText()
                    material.containsMatchIn(text) ||
                        basicText.containsMatchIn(text) ||
                        localComponent.containsMatchIn(text)
                }
            check(violations.isEmpty()) {
                "Use :designsystem components; define new SE primitives there:\n" +
                    violations.joinToString("\n") { it.relativeTo(root).path }
            }
            check(!legacyComponents.exists()) { "Remove app-local design-system copies." }
        }
    }

subprojects {
    plugins.withId("com.android.application") {
        tasks.named("preBuild") { dependsOn(rootProject.tasks.named("checkDesignSystemUsage")) }
    }
}
