package heimdall.architecture.fixtures.adapter

import heimdall.architecture.fixtures.application.ApplicationFixture
import heimdall.architecture.fixtures.domainapi.DomainApiFixture

/**
 * Fixture representing an adapter that depends on application and domain API contracts.
 *
 * @property application the application dependency
 * @property domainApi the domain API dependency
 */
class AdapterFixture(
    val application: ApplicationFixture,
    val domainApi: DomainApiFixture,
)
