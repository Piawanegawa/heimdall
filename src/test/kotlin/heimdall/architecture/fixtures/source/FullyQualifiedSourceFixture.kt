package heimdall.architecture.fixtures.source

/**
 * Kotlin fixture that uses a fully qualified target type without an import declaration.
 *
 * @property target the permitted target component dependency
 */
class FullyQualifiedSourceFixture(
    val target: heimdall.architecture.fixtures.target.TargetFixture,
)
