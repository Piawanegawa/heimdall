package heimdall.architecture.fixtures.domainrules

import heimdall.architecture.fixtures.domainapi.DomainApiFixture

/**
 * Fixture representing a concrete rule that depends on the domain API.
 *
 * @property domainApi the domain API dependency
 */
class DomainRulesFixture(
    val domainApi: DomainApiFixture,
)
