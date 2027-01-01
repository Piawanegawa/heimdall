package heimdall.architecture.fixtures.target

/**
 * Fixture that introduces a forbidden reverse dependency to the source component.
 *
 * @property source the source fixture
 */
class ReverseDependencyFixture(
    val source: heimdall.architecture.fixtures.source.SourceFixture,
)
