package heimdall.architecture.fixtures.bootstrap

import heimdall.architecture.fixtures.adapter.AdapterFixture
import heimdall.architecture.fixtures.application.ApplicationFixture
import heimdall.architecture.fixtures.domainapi.DomainApiFixture
import heimdall.architecture.fixtures.domainrules.DomainRulesFixture

/**
 * Fixture representing bootstrap wiring that depends on all runtime components.
 *
 * @property adapter the adapter dependency
 * @property application the application dependency
 * @property domainApi the domain API dependency
 * @property domainRules the concrete rule dependency
 */
class BootstrapFixture(
    val adapter: AdapterFixture,
    val application: ApplicationFixture,
    val domainApi: DomainApiFixture,
    val domainRules: DomainRulesFixture,
)
