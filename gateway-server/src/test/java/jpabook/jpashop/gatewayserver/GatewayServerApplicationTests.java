package jpabook.jpashop.gatewayserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest(properties = "spring.cloud.config.enabled=false")
class GatewayServerApplicationTests {

	@Autowired
	private RouteDefinitionLocator routes;

	@Test
	void loadsAllServiceRoutesWithOriginalPaths() {
		var definitions = routes.getRouteDefinitions().collectList().block(Duration.ofSeconds(5));

		assertThat(definitions).extracting(route -> route.getId(), route -> route.getUri().toString())
				.containsExactlyInAnyOrder(
						tuple("member-service", "http://localhost:8081"),
						tuple("item-service", "http://localhost:8082"),
						tuple("order-service", "http://localhost:8083"));
		assertThat(definitions).allSatisfy(route -> {
			String domain = route.getId().replace("-service", "");
			assertThat(route.getPredicates()).singleElement().satisfies(predicate -> {
				assertThat(predicate.getName()).isEqualTo("Path");
				assertThat(predicate.getArgs()).containsValues("/" + domain, "/" + domain + "/**");
			});
			assertThat(route.getFilters()).isEmpty();
		});
	}
}
