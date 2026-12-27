import com.diffplug.spotless.LineEnding

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.google.services) apply false
}

subprojects {
    apply(plugin = "com.diffplug.spotless")
    configure<com.diffplug.gradle.spotless.SpotlessExtension> {
        lineEndings = LineEnding.UNIX
        kotlin {
            target("src/**/*.kt")
            ktlint("1.4.1").editorConfigOverride(
                mapOf(
                    "ktlint_code_style" to "intellij_idea",
                    "max_line_length" to "120",
                    "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
                    "ktlint_standard_no-wildcard-imports" to "disabled",
                    "ktlint_standard_indent" to "disabled",
                    "ktlint_standard_blank-line-before-declaration" to "disabled",
                    "ktlint_standard_function-expression-body" to "disabled",
                    "ktlint_standard_string-template-indent" to "disabled",
                    "ktlint_standard_class-signature" to "disabled",
                    "ktlint_standard_function-signature" to "disabled",
                    "ktlint_standard_multiline-expression-wrapping" to "disabled",
                    "ktlint_standard_property-wrapping" to "disabled",
                    "ktlint_standard_condition-wrapping" to "disabled",
                    "ktlint_standard_binary-expression-wrapping" to "disabled",
                    "ktlint_standard_chain-method-continuation" to "disabled",
                    "ktlint_standard_argument-list-wrapping" to "disabled",
                    "ktlint_standard_parameter-list-wrapping" to "disabled",
                    "ktlint_standard_if-else-wrapping" to "disabled",
                    "ktlint_standard_statement-wrapping" to "disabled",
                    "ktlint_standard_trailing-comma-on-call-site" to "disabled",
                    "ktlint_standard_trailing-comma-on-declaration-site" to "disabled",
                    "ktlint_standard_value-argument-comment" to "disabled",
                ),
            )
        }
        kotlinGradle {
            target("*.gradle.kts")
            ktlint("1.4.1")
        }
    }
}
