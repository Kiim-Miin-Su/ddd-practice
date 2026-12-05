package jpabook.jpashop.eurekaserver;

import com.netflix.eureka.EurekaServerContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.netflix.eureka.EurekaClientConfigBean;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EurekaServerApplicationTests {

	@Autowired
	private EurekaServerContext serverContext;

	@Autowired
	private EurekaClientConfigBean clientConfig;

	@Test
	void startsStandaloneWithoutRegisteringWithAnotherServer() {
		assertThat(serverContext.getRegistry()).isNotNull();
		assertThat(clientConfig.shouldRegisterWithEureka()).isFalse();
		assertThat(clientConfig.shouldFetchRegistry()).isFalse();
	}
}
