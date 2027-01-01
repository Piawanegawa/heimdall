package heimdall.architecture

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.domain.PackageMatcher
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition
import com.tngtech.archunit.library.plantuml.rules.PlantUmlArchCondition.Configuration.consideringOnlyDependenciesInDiagram
import com.tngtech.archunit.library.plantuml.rules.PlantUmlArchCondition.adhereToPlantUmlDiagram
import heimdall.HeimdallServer
import heimdall.architecture.fixtures.source.FullyQualifiedSourceFixture
import heimdall.architecture.fixtures.source.SourceFixture
import heimdall.architecture.fixtures.target.FullyQualifiedReverseDependencyFixture
import heimdall.architecture.fixtures.target.ReverseDependencyFixture
import heimdall.architecture.fixtures.target.TargetFixture
import heimdall.architecture.fixtures.unmapped.UnmappedFixture
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertFails
import kotlin.test.assertTrue

/**
 * Verifies the production bytecode against the authoritative PlantUML diagram and exercises failure cases.
 */
class PlantUmlArchitectureTest {
    /**
     * Checks every compiled production class against the repository diagram.
     */
    @Test
    fun `production classes adhere to the PlantUML architecture`() {
        val classes = ArchUnitArchitectureVerifier.importProductionClasses()
        val diagram = Path.of(requireNotNull(javaClass.getResource("/architecture.puml")).toURI())

        ArchUnitArchitectureVerifier.verify(classes, diagram)

        assertTrue(classes.any { it.name == "heimdall.HeimdallServer" })
        assertTrue(classes.any { it.name == "heimdall.HeimdallServerMain" })
        assertTrue(classes.none { it.name == PlantUmlArchitectureTest::class.java.name })
    }

    /**
     * Checks that an allowed dependency between two fixture components passes.
     */
    @Test
    fun `diagram permits a declared component dependency`() {
        val classes =
            ClassFileImporter().importClasses(
                FullyQualifiedSourceFixture::class.java,
                TargetFixture::class.java,
            )

        withTemporaryDiagram(ALLOWED_COMPONENTS) { diagram ->
            ArchUnitArchitectureVerifier.verify(classes, diagram)
        }
    }

    /**
     * Checks that a dependency in the direction omitted from the diagram fails.
     */
    @Test
    fun `diagram rejects an undeclared component dependency`() {
        val classes =
            ClassFileImporter().importClasses(
                SourceFixture::class.java,
                TargetFixture::class.java,
                ReverseDependencyFixture::class.java,
                FullyQualifiedReverseDependencyFixture::class.java,
            )

        withTemporaryDiagram(ALLOWED_COMPONENTS) { diagram ->
            val failure = assertFails { ArchUnitArchitectureVerifier.verify(classes, diagram) }
            assertTrue(failure.message.orEmpty().contains("FullyQualifiedReverseDependencyFixture"))
        }
    }

    /**
     * Checks that a production class outside all diagram stereotypes fails verification.
     */
    @Test
    fun `diagram rejects an unmapped class`() {
        val classes =
            ClassFileImporter().importClasses(
                SourceFixture::class.java,
                TargetFixture::class.java,
                UnmappedFixture::class.java,
            )

        withTemporaryDiagram(ALLOWED_COMPONENTS) { diagram ->
            assertFails { ArchUnitArchitectureVerifier.verify(classes, diagram) }
        }
    }

    /**
     * Checks that overlapping component stereotypes cannot claim the same class.
     */
    @Test
    fun `diagram rejects ambiguous component ownership`() {
        val classes = ClassFileImporter().importClasses(SourceFixture::class.java, TargetFixture::class.java)

        withTemporaryDiagram(AMBIGUOUS_COMPONENTS) { diagram ->
            assertFails { ArchUnitArchitectureVerifier.verify(classes, diagram) }
        }
    }

    /**
     * Checks that a missing diagram path fails with an actionable diagnostic.
     */
    @Test
    fun `missing diagram fails verification`() {
        val directory = Files.createTempDirectory("heimdall-architecture-test")
        val missingDiagram = directory.resolve("missing.puml")

        try {
            val failure =
                assertFails {
                    ArchUnitArchitectureVerifier.verify(
                        ClassFileImporter().importClasses(TargetFixture::class.java),
                        missingDiagram,
                    )
                }
            assertTrue(failure.message.orEmpty().contains(missingDiagram.toString()))
        } finally {
            Files.deleteIfExists(directory)
        }
    }

    /**
     * Checks that malformed PlantUML fails instead of being treated as a valid diagram.
     */
    @Test
    fun `invalid diagram fails verification`() {
        val classes = ClassFileImporter().importClasses(TargetFixture::class.java)

        withTemporaryDiagram(
            """
            @startuml
            [Target] <<..architecture.fixtures.target..>>
            [Target] ..> [Target]
            @enduml
            """.trimIndent(),
        ) { diagram ->
            assertFails { ArchUnitArchitectureVerifier.verify(classes, diagram) }
        }
    }

    /**
     * Checks that an empty production directory list cannot pass as a valid analysis.
     */
    @Test
    fun `empty production input fails verification`() {
        val failure = assertFails { ArchUnitArchitectureVerifier.importClasses(emptyList<Path>()) }

        assertTrue(failure.message.orEmpty().contains("No production class directories"))
    }

    /**
     * Writes and removes a temporary diagram used by an isolated architecture fixture.
     *
     * @param contents the PlantUML content to verify
     * @param verify the verification action that consumes the temporary diagram
     */
    private fun withTemporaryDiagram(
        contents: String,
        verify: (Path) -> Unit,
    ) {
        val diagram = Files.createTempFile("heimdall-architecture-test", ".puml")

        try {
            Files.writeString(diagram, contents)
            verify(diagram)
        } finally {
            Files.deleteIfExists(diagram)
        }
    }

    /**
     * PlantUML fixture allowing source to depend on target.
     */
    private companion object {
        private val ALLOWED_COMPONENTS =
            """
            @startuml
            [Source] <<..architecture.fixtures.source..>>
            [Target] <<..architecture.fixtures.target..>>
            [Source] --> [Target]
            @enduml
            """.trimIndent()

        private val AMBIGUOUS_COMPONENTS =
            """
            @startuml
            [Source] <<..architecture.fixtures.source..>>
            [FixtureGroup] <<..architecture.fixtures..>>
            [Target] <<..architecture.fixtures.target..>>
            [Source] --> [Target]
            @enduml
            """.trimIndent()
    }
}

/**
 * Imports production output directories and verifies their component relationships against PlantUML.
 */
internal object ArchUnitArchitectureVerifier {
    /**
     * Imports compiled production class directories supplied by Gradle or the IDE.
     *
     * @return all imported production classes
     */
    fun importProductionClasses(): JavaClasses {
        val configuredDirectories = System.getProperty("heimdall.mainClassDirs")
        val directories =
            if (configuredDirectories != null) {
                configuredDirectories
                    .split(java.io.File.pathSeparator)
                    .filter(String::isNotBlank)
                    .map(Path::of)
            } else {
                listOf(
                    HeimdallServer::class.java.protectionDomain.codeSource.location
                        .toURI(),
                    Class
                        .forName("heimdall.HeimdallServerMain", false, HeimdallServer::class.java.classLoader)
                        .protectionDomain.codeSource.location
                        .toURI(),
                ).map(Path::of).distinct()
            }

        return importClasses(directories)
    }

    /**
     * Imports only the supplied production class directories and rejects empty or missing inputs.
     *
     * @param classDirectories the production class directories to analyze
     * @return the imported production classes
     */
    fun importClasses(classDirectories: Iterable<Path>): JavaClasses {
        val directories = classDirectories.toList()
        check(directories.isNotEmpty()) { "No production class directories were provided for architecture analysis." }
        directories.forEach { directory ->
            check(Files.isDirectory(directory)) { "Production class directory does not exist: $directory" }
        }

        val classes = ClassFileImporter().importPaths(directories)
        check(!classes.isEmpty()) { "No production classes were found in: $directories" }
        return classes
    }

    /**
     * Enforces the PlantUML component ownership and dependency rules for imported classes.
     *
     * @param classes the compiled classes to verify
     * @param diagram the canonical or temporary PlantUML diagram
     */
    fun verify(
        classes: JavaClasses,
        diagram: Path,
    ) {
        check(!classes.isEmpty()) { "No classes were imported for PlantUML architecture verification." }
        check(Files.isRegularFile(diagram)) { "PlantUML architecture diagram is missing: $diagram" }
        verifyComponentOwnership(classes, diagram)
        ArchRuleDefinition
            .classes()
            .should(
                adhereToPlantUmlDiagram(
                    diagram,
                    consideringOnlyDependenciesInDiagram(),
                ),
            ).check(classes)
    }

    /**
     * Checks that each imported class matches exactly one component stereotype read from PlantUML.
     *
     * ArchUnit's public PlantUML rule verifies dependencies but does not check classes without internal
     * dependencies for component ownership. Its parser is package-private, so this reads only the supported
     * bracket-component stereotype lines and delegates package matching to ArchUnit's PackageMatcher.
     *
     * @param classes the compiled classes to map
     * @param diagram the canonical or temporary PlantUML diagram
     */
    private fun verifyComponentOwnership(
        classes: JavaClasses,
        diagram: Path,
    ) {
        val componentPatterns = readComponentPatterns(diagram)
        check(componentPatterns.isNotEmpty()) { "PlantUML diagram contains no component stereotypes: $diagram" }
        val matchers = componentPatterns.map(PackageMatcher::of)

        classes.forEach { javaClass ->
            val matches = matchers.count { it.matches(javaClass.packageName) }
            check(matches == 1) {
                "Class ${javaClass.name} matched $matches PlantUML component stereotypes; expected exactly one. " +
                    "Diagram: $diagram"
            }
        }
    }

    /**
     * Reads component package stereotypes while rejecting unsupported or malformed diagram lines.
     *
     * @param diagram the canonical or temporary PlantUML diagram
     * @return the package patterns declared by components
     */
    private fun readComponentPatterns(diagram: Path): List<String> {
        val lines = Files.readAllLines(diagram).map(String::trim).filterNot(::isDiagramComment)
        check(lines.firstOrNull() == "@startuml") { "PlantUML diagram must start with @startuml: $diagram" }
        check(lines.lastOrNull() == "@enduml") { "PlantUML diagram must end with @enduml: $diagram" }

        val componentReferences = mutableSetOf<String>()
        val componentPatterns = mutableListOf<String>()
        lines.drop(1).dropLast(1).forEachIndexed { index, line ->
            if (line.isBlank() || line.startsWith("title ")) return@forEachIndexed

            val component = COMPONENT_STEREOTYPE.matchEntire(line)
            if (component != null) {
                val name = component.groupValues[1].trim()
                val packagePattern = component.groupValues[2].trim()
                val alias = component.groupValues[3]
                check(componentReferences.add(name)) { "Duplicate PlantUML component name '$name' in $diagram" }
                if (alias.isNotEmpty()) {
                    check(componentReferences.add(alias)) { "Duplicate PlantUML component alias '$alias' in $diagram" }
                }
                componentPatterns += packagePattern
                return@forEachIndexed
            }

            val dependency =
                checkNotNull(COMPONENT_DEPENDENCY.matchEntire(line)) {
                    "Unsupported or malformed PlantUML line ${index + 2} in $diagram: '$line'"
                }
            val source = dependency.groupValues[1].ifEmpty { dependency.groupValues[2] }
            val target = dependency.groupValues[4].ifEmpty { dependency.groupValues[5] }
            check(source in componentReferences) {
                "PlantUML dependency source '$source' is not a declared component in $diagram"
            }
            check(target in componentReferences) {
                "PlantUML dependency target '$target' is not a declared component in $diagram"
            }
        }

        return componentPatterns
    }

    /**
     * Determines whether a PlantUML line is a supported comment.
     *
     * @param line the line to inspect
     * @return whether the line is blank or a supported comment
     */
    private fun isDiagramComment(line: String): Boolean =
        line.isBlank() || line.startsWith("'") || line.startsWith("//")

    /**
     * PlantUML component line format required by ArchUnit for package stereotypes.
     */
    private val COMPONENT_STEREOTYPE = Regex("""\[([^\]\r\n]+)]\s*<<([^<>\r\n]+)>>(?:\s+as\s+([A-Za-z0-9_]+))?""")

    /**
     * Supported direct PlantUML dependency line format.
     */
    private val COMPONENT_DEPENDENCY =
        Regex("""(?:\[([^\]\r\n]+)]|([A-Za-z0-9_]+))\s*(<--|-->)\s*(?:\[([^\]\r\n]+)]|([A-Za-z0-9_]+))""")
}
