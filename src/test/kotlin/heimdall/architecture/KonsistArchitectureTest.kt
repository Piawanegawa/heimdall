package heimdall.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Verifies package declarations and source locations for production Kotlin files.
 */
class KonsistArchitectureTest {
    /**
     * Checks that the production Kotlin scope is non-empty and contains no test files.
     */
    @Test
    fun `production Kotlin scope is non-empty and excludes tests`() {
        val productionFiles = productionScope.files
        val sourceRoot = productionSourceRoot()

        assertTrue(productionFiles.isNotEmpty(), "Production Kotlin source scope must not be empty.")
        assertTrue(
            productionFiles.all {
                Path
                    .of(it.path)
                    .toAbsolutePath()
                    .normalize()
                    .startsWith(sourceRoot)
            },
            "Production Kotlin scope must contain only files under $sourceRoot.",
        )
    }

    /**
     * Checks that every production Kotlin source declares a package.
     */
    @Test
    fun `production Kotlin files declare a package`() {
        productionScope.files.forEach { file ->
            assertNotNull(file.packagee, "Production Kotlin file has no package declaration: ${file.path}")
        }
    }

    /**
     * Checks that production packages remain inside the established Heimdall namespace.
     */
    @Test
    fun `production Kotlin packages use the Heimdall namespace`() {
        productionScope.files.forEach { file ->
            val packageName = file.packagee?.name ?: return@forEach
            assertTrue(
                packageName == "heimdall" || packageName.startsWith("heimdall."),
                "Production Kotlin file ${file.path} declares package '$packageName' outside 'heimdall'.",
            )
        }
    }

    /**
     * Checks that each package declaration matches its directory below the Kotlin production source root.
     */
    @Test
    fun `production Kotlin package matches source directory`() {
        val sourceRoot = productionSourceRoot()

        productionScope.files.forEach { file ->
            assertEquals(
                expectedPackage(sourceRoot, file),
                file.packagee?.name ?: return@forEach,
                "Production Kotlin file ${file.path} must declare the package that matches its source directory.",
            )
        }
    }

    /**
     * Creates the single production-only Konsist source scope.
     *
     * @return all Kotlin files under `src/main/kotlin`
     */
    private val productionScope by lazy { Konsist.scopeFromDirectory("src/main/kotlin") }

    /**
     * Returns the normalized production Kotlin source root for path checks.
     *
     * @return absolute source root
     */
    private fun productionSourceRoot(): Path = Path.of("src/main/kotlin").toAbsolutePath().normalize()

    /**
     * Derives the package name that corresponds to a source file's parent directory.
     *
     * @param sourceRoot the root of production Kotlin sources
     * @param file the source file to inspect
     * @return the expected package name
     */
    private fun expectedPackage(
        sourceRoot: Path,
        file: KoFileDeclaration,
    ): String =
        sourceRoot
            .relativize(Path.of(file.path).toAbsolutePath().normalize())
            .parent
            ?.joinToString(".") { it.toString() }
            .orEmpty()
}
