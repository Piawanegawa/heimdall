package heimdall.architecture.fixtures.target

/**
 * Kotlin fixture that uses a fully qualified source type without an import declaration.
 *
 * @property source the forbidden reverse component dependency
 */
class FullyQualifiedReverseDependencyFixture(
    val source: heimdall.architecture.fixtures.source.SourceFixture,
)
