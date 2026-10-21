package siis.jdbc.api.test.functional;

import siis.jdbc.api.test.core.ApiResponse;
import siis.jdbc.api.test.core.JdbcApiClient;
import siis.jdbc.api.test.core.TestConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

/**
 * 요청 본문 검증 / YAML 설정 검증 / SQL 파라미터 바인딩을 API 호출로 검증한다.
 *
 * 예전 unit 패키지의 InputValidatorTest, JdbcConfigLoaderTest, ParseNamedParametersTest 는
 * 테스트 프로젝트 안의 별도 구현(커넥터와 동작이 다름)을 검사하고 있었다. 이 클래스는 같은 관심사를
 * 실제 MI 에 배포된 커넥터를 호출해 검증한다. API 로 관찰할 수 없는 내부 동작(설정 기본값 등)은
 * 커넥터 저장소의 단위 테스트로 옮겼다.
 *
 * 사전 조건: deploy-test-registry.ps1 로 src/test/resources/registry/jdbc/apitest_*.yaml 을
 * 대상 MI 의 registry/config/jdbc 에 배포해야 한다. (apitest_pg_cast 는 PostgreSQL, 나머지는 Oracle)
 *
 * 응답 코드 메모: 설정 검증 오류는 code=E400, 요청 본문 검증 오류(BadRequestException)는 현재
 * code=E500 으로 응답된다. 본문 오류의 코드는 확인 중이라 여기서는 HTTP 상태와 메시지만 검증한다.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ApiValidationTest {

    private static final Logger log = LoggerFactory.getLogger(ApiValidationTest.class);
    private static JdbcApiClient apiClient;

    /** 본문 검증용: 기존 SELECT API (부작용 없음) */
    private static final String SELECT_API = "select_tb_user_v2_in_param/dbconnector";

    @BeforeAll
    static void setUp() {
        apiClient = new JdbcApiClient(TestConfig.getBaseUrl());
        log.info("Test setup completed - Base URL: {}", TestConfig.getBaseUrl());
    }

    @AfterAll
    static void tearDown() {
        if (apiClient != null) {
            apiClient.close();
        }
    }

    private static ApiResponse call(String apiName, String body) {
        return apiClient.callApiRaw(apiName + "/dbconnector", body);
    }

    private static int intValue(Object v) {
        return ((Number) v).intValue();
    }

    // ==========================================================
    // TC-API-01 ~ 10 : 요청 본문 검증 (InputValidator)
    // ==========================================================

    static Stream<Arguments> invalidBodies() {
        return Stream.of(
            Arguments.of("TC-API-01 빈 본문", "", "Request body is missing or empty"),
            Arguments.of("TC-API-02 공백 본문", "   ", "Request body is missing or empty"),
            Arguments.of("TC-API-03 빈 객체 {}", "{}", "Request body is missing or empty"),
            Arguments.of("TC-API-04 깨진 JSON", "{bad json", "Request body is not valid JSON"),
            Arguments.of("TC-API-05 JSON 배열 []", "[]", "Request body must contain 'operations' field"),
            Arguments.of("TC-API-06 JSON 리터럴 null", "null", "Request body must contain 'operations' field"),
            Arguments.of("TC-API-07 operations 키 없음", "{\"x\":1}", "Request body must contain 'operations' field"),
            Arguments.of("TC-API-08 operations 가 null", "{\"operations\":null}", "Request body must contain 'operations' field"),
            Arguments.of("TC-API-09 operations 가 배열", "{\"operations\":[1]}", "'operations' must be a JSON object, but got: ARRAY"),
            Arguments.of("TC-API-10 설정에 없는 operation 이름", "{\"operations\":{\"nope\":{\"data\":[]}}}",
                    "[nope] is not defined in the interface configuration")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidBodies")
    @Order(1)
    @DisplayName("TC-API-01~10 - 잘못된 요청 본문은 실행 전에 거부된다")
    void invalidRequestBodyIsRejected(String caseName, String body, String expectedMessage) {
        ApiResponse response = apiClient.callApiRaw(SELECT_API, body);

        assertThat(response.getStatusCode()).as(caseName).isEqualTo(500);
        assertThat(response.getJsonResponse().path("success").asBoolean(true)).as(caseName).isFalse();
        assertThat(response.getMessage()).as(caseName)
                .contains("BadRequestException")
                .contains(expectedMessage);
        assertThat(response.getJsonResponse().path("operations").isMissingNode()
                || response.getJsonResponse().path("operations").isEmpty())
                .as("%s - 어떤 operation 도 실행되지 않아야 함", caseName).isTrue();
    }

    @Test
    @Order(2)
    @DisplayName("TC-API-11 - operations 가 빈 객체면 설정의 operation 은 모두 선택이므로 정상(S000) 처리된다")
    void emptyOperationsObjectIsAccepted() {
        ApiResponse response = apiClient.callApiRaw(SELECT_API, "{\"operations\":{}}");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
    }

    // ==========================================================
    // TC-API-20 ~ 35 : YAML 설정 검증 (JdbcConfigLoader) → E400
    // ==========================================================

    static Stream<Arguments> invalidConfigs() {
        return Stream.of(
            Arguments.of("TC-API-20", "apitest_invalid_no_api_name", "Required field 'api_name' is missing"),
            Arguments.of("TC-API-21", "apitest_invalid_no_jndi", "Required field 'target_jndi_name' is missing"),
            Arguments.of("TC-API-22", "apitest_invalid_no_operations", "No operations defined"),
            Arguments.of("TC-API-23", "apitest_invalid_empty_operations", "No operations defined"),
            Arguments.of("TC-API-24", "apitest_invalid_no_operation_name", "Required field 'Operation #1.operation_name' is missing"),
            Arguments.of("TC-API-25", "apitest_invalid_no_data_record", "Required field 'Operation 'sel'.data_record' is missing"),
            Arguments.of("TC-API-26", "apitest_invalid_no_sql", "Required field 'Operation 'sel'.sql' is missing"),
            Arguments.of("TC-API-27", "apitest_invalid_undefined_param",
                    "SQL uses ':NOT_DEFINED', but it is not defined in 'fields' or 'inherit_fields'"),
            Arguments.of("TC-API-28", "apitest_invalid_insert_out_direction",
                    "Only SELECT or PROCEDURE action can have OUT or INOUT direction"),
            Arguments.of("TC-API-29", "apitest_invalid_bulk_select", "bulk=true is not allowed for SELECT"),
            Arguments.of("TC-API-30", "apitest_invalid_negative_chunk", "chunk_commit_size must be 0 or greater, got -1"),
            Arguments.of("TC-API-31", "apitest_invalid_negative_fetch", "fetch_size must be 0 or greater, got -100"),
            Arguments.of("TC-API-32", "apitest_invalid_row_scope_select", "commit_scope=ROW is only allowed"),
            Arguments.of("TC-API-33", "apitest_invalid_has_detail_without_details",
                    "has_detail=true but detail_operations is missing or empty"),
            Arguments.of("TC-API-34", "apitest_invalid_invalid_yaml", "Invalid YAML format")
        );
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("invalidConfigs")
    @Order(10)
    @DisplayName("TC-API-20~34 - 잘못된 YAML 설정은 E400 으로 거부된다")
    void invalidConfigIsRejected(String tc, String apiName, String expectedMessage) {
        ApiResponse response = call(apiName, "{\"operations\":{}}");

        assertThat(response.getStatusCode()).as(tc).isEqualTo(500);
        assertThat(response.getCode()).as(tc).isEqualTo("E400");
        assertThat(response.getMessage()).as(tc)
                .contains("ConfigValidationException")
                .contains(expectedMessage);
    }

    @Test
    @Order(11)
    @DisplayName("TC-API-35 - 설정 오류가 여러 개면 한 번에 모두 보고된다")
    void multipleConfigErrorsAreReportedTogether() {
        ApiResponse response = call("apitest_invalid_multi_error", "{\"operations\":{}}");

        assertThat(response.getCode()).isEqualTo("E400");
        assertThat(response.getMessage())
                .contains("Required field 'target_jndi_name' is missing")
                .contains("SQL uses ':NOT_DEFINED'");
    }

    @Test
    @Order(12)
    @DisplayName("TC-API-36 - DELETE 의 commit_scope=ROW 는 허용되어 행 단위로 처리된다")
    void rowCommitScopeOnDeleteIsAccepted() {
        ApiResponse response = call("apitest_row_scope_delete",
                "{\"operations\":{\"del\":{\"data\":[{\"USER_ID\":\"APITEST_NONE_1\"},{\"USER_ID\":\"APITEST_NONE_2\"}]}}}");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.getOperation("del").path("successCount").asInt()).isEqualTo(2);
        assertThat(response.getAffectedRows("del")).isZero();
    }

    // ==========================================================
    // TC-API-40 ~ 49 : SQL 파라미터 바인딩 (BaseDbStrategy.parseNamedParameters)
    // ==========================================================

    @Test
    @Order(20)
    @DisplayName("TC-API-40 - param→data_field 매핑, 같은 파라미터 반복, 문자열 리터럴 안의 :xx 는 바인딩하지 않음")
    void namedParametersAreBoundByFieldMapping() {
        ApiResponse response = call("apitest_sql_params",
                "{\"operations\":{\"sel\":{\"data\":[{\"in_a\":\"x\",\"in_b\":\"y\"}]}}}");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultValue("sel", 0, "A")).isEqualTo("x");
        assertThat(response.getResultValue("sel", 0, "B")).isEqualTo("y");
        assertThat(response.getResultValue("sel", 0, "A2")).as(":P_A 가 두 번 나오면 두 자리 모두 같은 값").isEqualTo("x");
        assertThat(response.getResultValue("sel", 0, "LIT")).isEqualTo(":P_A");
        assertThat(response.getResultValue("sel", 0, "LIT2")).as("'' 이스케이프가 있는 리터럴").isEqualTo("it's :P_B");
    }

    @Test
    @Order(21)
    @DisplayName("TC-API-41 - 요청 데이터에 없는 파라미터는 NULL 로 바인딩된다")
    void missingParameterIsBoundAsNull() {
        ApiResponse response = call("apitest_sql_params",
                "{\"operations\":{\"sel\":{\"data\":[{\"in_a\":\"x\"}]}}}");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultValue("sel", 0, "A")).isEqualTo("x");
        assertThat(response.getResultValue("sel", 0, "B")).isNull();
    }

    @Test
    @Order(22)
    @DisplayName("TC-API-42 - 요청 데이터의 키는 data_field 와 대소문자까지 같아야 한다 (IN_A ≠ in_a → NULL)")
    void dataFieldMatchingIsCaseSensitive() {
        ApiResponse response = call("apitest_sql_params",
                "{\"operations\":{\"sel\":{\"data\":[{\"IN_A\":\"x\",\"in_b\":\"y\"}]}}}");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultValue("sel", 0, "A")).isNull();
        assertThat(response.getResultValue("sel", 0, "B")).isEqualTo("y");
    }

    @Test
    @Order(23)
    @DisplayName("TC-API-43 - SELECT 는 data 배열의 첫 번째 행만 조건으로 사용한다")
    void selectUsesOnlyFirstDataRow() {
        ApiResponse response = call("apitest_sql_params",
                "{\"operations\":{\"sel\":{\"data\":[{\"in_a\":\"x\",\"in_b\":\"y\"},{\"in_a\":\"z\",\"in_b\":\"w\"}]}}}");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultRowCount("sel")).isEqualTo(1);
        assertThat(response.getResultValue("sel", 0, "A")).isEqualTo("x");
    }

    static Stream<Arguments> inListCases() {
        return Stream.of(
            Arguments.of("TC-API-44 다건", "[\"a\",\"b\"]", 2),
            Arguments.of("TC-API-45 단건", "[\"a\"]", 1),
            Arguments.of("TC-API-46 빈 목록 → IN (NULL) → 0건", "[]", 0),
            Arguments.of("TC-API-47 스칼라 값", "\"a\"", 1),
            Arguments.of("TC-API-48 일부만 존재", "[\"a\",\"zz\",\"c\"]", 2)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("inListCases")
    @Order(24)
    @DisplayName("TC-API-44~48 - IN (:VALS) 는 컬렉션 크기만큼 ? 로 확장된다")
    void collectionParameterExpandsInList(String caseName, String valsJson, int expectedCount) {
        ApiResponse response = call("apitest_sql_in",
                "{\"operations\":{\"sel\":{\"data\":[{\"vals\":" + valsJson + "}]}}}");

        assertThat(response.isSuccess()).as(caseName).isTrue();
        assertThat(intValue(response.getResultValue("sel", 0, "CNT"))).as(caseName).isEqualTo(expectedCount);
    }

    @Test
    @Order(25)
    @DisplayName("TC-API-49 - 파라미터 없는 SQL 은 data 가 비어 있어도 그대로 실행된다")
    void sqlWithoutParametersRunsAsIs() {
        ApiResponse withEmptyRow = call("apitest_sql_no_param", "{\"operations\":{\"sel\":{\"data\":[{}]}}}");
        ApiResponse withNoRows = call("apitest_sql_no_param", "{\"operations\":{\"sel\":{\"data\":[]}}}");

        assertThat(withEmptyRow.isSuccess()).isTrue();
        assertThat(intValue(withEmptyRow.getResultValue("sel", 0, "ONE"))).isEqualTo(1);
        assertThat(withNoRows.isSuccess()).isTrue();
        assertThat(intValue(withNoRows.getResultValue("sel", 0, "ONE"))).isEqualTo(1);
    }

    @Test
    @Order(26)
    @DisplayName("TC-API-50 - (PostgreSQL) :: 타입 캐스트는 파라미터로 오인되지 않는다")
    void postgresCastOperatorIsNotAParameter() {
        ApiResponse response = call("apitest_pg_cast",
                "{\"operations\":{\"sel\":{\"data\":[{\"in_v\":\"hello\"}]}}}");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultValue("sel", 0, "V")).isEqualTo("hello");
        assertThat(intValue(response.getResultValue("sel", 0, "N"))).isEqualTo(7);
    }
}
