package heimdall.architecture.fixtures.application

import heimdall.architecture.fixtures.domainapi.DomainApiFixture

/**
 * Fixture representing application behavior that depends on the domain API.
 *
 * @property domainApi the domain API dependency
 */
class ApplicationFixture(
    val domainApi: DomainApiFixture,
)
