package jpabook.jpashop.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.config.server.environment.EnvironmentRepository;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ConfigServerApplicationTests {

	@Autowired
	private EnvironmentRepository repository;

	@Test
	void servesSharedConfigWithoutOverridingServiceIdentity() {
		var environment = repository.findOne("member-service", "default", null);

		assertThat(environment.getName()).isEqualTo("member-service");
		assertThat(environment.getPropertySources()).isNotEmpty();
		assertThat(environment.getPropertySources()).anySatisfy(source ->
				assertThat(source.getSource().get("logging.pattern.console")).isNotNull());
		assertThat(environment.getPropertySources()).allSatisfy(source -> {
			assertThat(source.getSource().containsKey("spring.application.name")).isFalse();
			assertThat(source.getSource().containsKey("server.port")).isFalse();
		});
	}
}
