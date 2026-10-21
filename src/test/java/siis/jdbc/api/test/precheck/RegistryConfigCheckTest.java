package siis.jdbc.api.test.precheck;

import siis.jdbc.api.test.core.ApiResponse;
import siis.jdbc.api.test.core.JdbcApiClient;
import siis.jdbc.api.test.core.TestConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

/**
 * 배포 전/후 점검: 이 프로젝트가 관리하는 registry YAML(src/test/resources/registry/jdbc)을 MI 가
 * 오류 없이 읽는지 API 로 확인한다. 기능 테스트보다 먼저 돌린다.
 *
 *   1) deploy-test-registry.ps1 -RegistryJdbcDir &lt;MI_HOME&gt;\registry\config\jdbc
 *   2) mvn test -Dtest=RegistryConfigCheckTest -Dapi.base.url=...
 *
 * 각 API 를 설정에 없는 operation 이름 하나만 담아 호출한다. 커넥터는 YAML 을 읽고 검증한 뒤 요청 본문을
 * 검사하므로, 설정이 정상이면 "[__registry_check__] is not defined" 로 거부되고 SQL 은 한 줄도 실행되지
 * 않는다. 설정이 잘못됐으면 ConfigValidationException(E400) 이 먼저 나온다.
 *
 * apitest_invalid_*.yaml 은 일부러 잘못 만든 설정이라 제외한다(ApiValidationTest 가 E400 을 검증).
 */
public class RegistryConfigCheckTest {

    private static final Logger log = LoggerFactory.getLogger(RegistryConfigCheckTest.class);
    private static final String CHECK_OPERATION = "__registry_check__";
    private static JdbcApiClient apiClient;

    @BeforeAll
    static void setUp() {
        apiClient = new JdbcApiClient(TestConfig.getBaseUrl());
        log.info("Registry check - Base URL: {}", TestConfig.getBaseUrl());
    }

    @AfterAll
    static void tearDown() {
        if (apiClient != null) {
            apiClient.close();
        }
    }

    static Stream<String> registryApiNames() throws IOException, URISyntaxException {
        URL dir = RegistryConfigCheckTest.class.getClassLoader().getResource("registry/jdbc");
        assertThat(dir).as("src/test/resources/registry/jdbc 가 클래스패스에 있어야 함").isNotNull();
        Path path = Paths.get(dir.toURI());
        try (Stream<Path> files = Files.list(path)) {
            return files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".yaml"))
                    .filter(n -> !n.startsWith("apitest_invalid_"))
                    .map(n -> n.substring(0, n.length() - ".yaml".length()))
                    .sorted()
                    .toList()
                    .stream();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("registryApiNames")
    @DisplayName("registry YAML 을 MI 가 설정 오류 없이 읽는다 (SQL 실행 없음)")
    void registryYamlIsAcceptedByMi(String apiName) {
        ApiResponse response = apiClient.callApiRaw(apiName + "/dbconnector",
                "{\"operations\":{\"" + CHECK_OPERATION + "\":{}}}");

        assertThat(response.getJsonResponse())
                .as("%s: JSON 응답이 아님 - registry 에 배포되지 않았을 수 있음 (body=%s)",
                        apiName, response.getResponseBody())
                .isNotNull();
        assertThat(response.getCode())
                .as("%s: 설정 검증 오류 - %s", apiName, response.getMessage())
                .isNotEqualTo("E400");
        assertThat(response.getMessage())
                .as("%s: 설정은 통과하고 본문 검사에서만 거부되어야 함", apiName)
                .contains("[" + CHECK_OPERATION + "] is not defined in the interface configuration");
    }
}
