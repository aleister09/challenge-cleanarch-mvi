package com.aleister09.challenge.architecture

import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/**
 * Checks the imports between the layers of each feature.
 *
 * The layers are packages of one module, so the compiler allows what these rules forbid.
 */
class LayersTest {
    @Test
    fun `every feature respects its layers`() {
        // Gradle runs the tests of a module from the folder of that module.
        val sources = File("../feature").walk().filter {
            it.extension == "kt" &&
                "/src/main/" in it.invariantSeparatorsPath
        }
        val layers = sources.mapNotNull { file ->
            LAYER_PATH.find(file.invariantSeparatorsPath)?.destructured?.let { (feature, layer) ->
                Triple(feature, layer, file)
            }
        }.toList()

        // Without this, a wrong path would make the test pass without reading anything.
        assertThat(layers.map { (feature, layer) -> feature to layer })
            .containsAtLeast(
                "auth" to "domain",
                "auth" to "data",
                "auth" to "presentation",
                "transactions" to "domain",
                "transactions" to "data",
            )
        assertThat(
            layers.flatMap { (feature, layer, file) ->
                forbiddenImports(feature, layer, file.readText()).map { "${file.name}: $it" }
            },
        ).isEmpty()
    }

    @Test
    fun `domain only sees pure Kotlin and the shared domain`() {
        val source = """
            import android.content.Context
            import androidx.compose.runtime.Composable
            import com.aleister09.challenge.core.data.bank.BankApi
            import com.aleister09.challenge.core.domain.Outcome
            import com.aleister09.challenge.feature.auth.data.BankAuthRepository
            import com.aleister09.challenge.feature.auth.domain.model.LoginAttempts
            import com.aleister09.challenge.feature.auth.presentation.LoginScreen
            import java.time.Clock
            import javax.inject.Inject
            import kotlinx.coroutines.flow.Flow
        """.trimIndent()

        assertThat(forbiddenImports("auth", "domain", source)).containsExactly(
            "android.content.Context",
            "androidx.compose.runtime.Composable",
            "com.aleister09.challenge.core.data.bank.BankApi",
            "com.aleister09.challenge.feature.auth.data.BankAuthRepository",
            "com.aleister09.challenge.feature.auth.presentation.LoginScreen",
        )
    }

    @Test
    fun `presentation does not see data`() {
        val source = """
            import androidx.compose.runtime.Composable
            import com.aleister09.challenge.core.data.bank.BankApi
            import com.aleister09.challenge.feature.auth.data.BankAuthRepository
            import com.aleister09.challenge.feature.auth.domain.usecase.LoginUseCase
        """.trimIndent()

        assertThat(forbiddenImports("auth", "presentation", source)).containsExactly(
            "com.aleister09.challenge.core.data.bank.BankApi",
            "com.aleister09.challenge.feature.auth.data.BankAuthRepository",
        )
    }

    @Test
    fun `data does not see presentation`() {
        val source = """
            import com.aleister09.challenge.core.data.bank.BankApi
            import com.aleister09.challenge.feature.auth.domain.repository.AuthRepository
            import com.aleister09.challenge.feature.auth.presentation.LoginState
        """.trimIndent()

        assertThat(forbiddenImports("auth", "data", source))
            .containsExactly("com.aleister09.challenge.feature.auth.presentation.LoginState")
    }

    private fun forbiddenImports(feature: String, layer: String, source: String): List<String> {
        val imports = IMPORT.findAll(source).map { it.groupValues[1] }
        val own = "$ROOT.feature.$feature"
        return imports.filterNot { import ->
            when (layer) {
                "domain" -> (PURE_KOTLIN + "$ROOT.core.domain." + "$own.domain.").any(import::startsWith)
                "data" -> !import.startsWith("$own.presentation.")
                "presentation" -> listOf("$own.data.", "$ROOT.core.data.").none(import::startsWith)
                else -> error("Unknown layer: $layer")
            }
        }.toList()
    }

    private companion object {
        const val ROOT = "com.aleister09.challenge"
        val PURE_KOTLIN = listOf("java.", "javax.inject.", "kotlin.", "kotlinx.coroutines.")
        val IMPORT = Regex("""^import (\S+)""", RegexOption.MULTILINE)
        val LAYER_PATH = Regex("""/challenge/feature/(\w+)/(\w+)/""")
    }
}
