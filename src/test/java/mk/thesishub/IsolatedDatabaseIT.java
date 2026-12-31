package mk.thesishub;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@ActiveProfiles("demo")
abstract class IsolatedDatabaseIT {
  @DynamicPropertySource
  static void isolatedPostgres(DynamicPropertyRegistry registry) {
    var database = TestDatabase.connection();
    registry.add("spring.datasource.url", database::url);
    registry.add("spring.datasource.username", database::username);
    registry.add("spring.datasource.password", database::password);
    registry.add("spring.datasource.hikari.jdbc-url", database::url);
    registry.add("spring.datasource.hikari.username", database::username);
    registry.add("spring.datasource.hikari.password", database::password);
    registry.add("spring.flyway.url", database::url);
    registry.add("spring.flyway.user", database::username);
    registry.add("spring.flyway.password", database::password);
  }
}
