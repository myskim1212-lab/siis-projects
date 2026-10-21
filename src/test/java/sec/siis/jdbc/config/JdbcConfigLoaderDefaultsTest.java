package sec.siis.jdbc.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import sec.siis.jdbc.execution.CommitAction;
import sec.siis.jdbc.execution.CommitScope;

/**
 * JdbcConfigLoader 의 기본값 적용과 파싱 결과 검증.
 *
 * 설정 검증 오류(필수값 누락, 금지 조합 등)는 API 로 관찰할 수 있어 테스트 프로젝트의
 * ApiValidationTest 에서 검증한다. 여기서는 응답에 드러나지 않는 기본값/파싱 결과만 다룬다.
 */
class JdbcConfigLoaderDefaultsTest {

    private static final String HEADER = """
            api_name: TestApi
            target_system_key: TESTKEY
            target_jndi_name: jdbc/TEST
            """;

    private static final String SELECT_OP = """
            operations:
              - operation_name: sel
                action_type: SELECT
                data_record: data
                sql: "SELECT :ID AS ONE FROM DUAL"
                fields:
                  - { data_field: id,  param: ID,  type: STRING, direction: IN }
                  - { data_field: ONE, param: ONE, type: INT }
            """;

    private static JdbcConfig load(String extra, String operations) {
        return JdbcConfigLoader.loadFromString(HEADER + extra + operations);
    }

    @Test
    void appliesGlobalDefaults_whenOmitted() {
        JdbcConfig cfg = load("", SELECT_OP);

        assertEquals(JdbcConfigDefaults.DEFAULT_BATCH_SIZE, cfg.getBatch_size());
        assertEquals(JdbcConfigDefaults.DEFAULT_DATA_RECORD_PATH, cfg.getData_record_path());
        assertEquals(JdbcConfigDefaults.DEFAULT_STOP_ON_OPERATION_ERROR, cfg.getStop_on_operation_error());
        assertEquals(JdbcConfigDefaults.DEFAULT_STOP_ON_ROW_ERROR, cfg.getStop_on_row_error());
        assertFalse(cfg.getData_dump());
        assertEquals(JdbcConfigDefaults.DEFAULT_DATE_FORMATS, cfg.getDate_formats());
        assertEquals(JdbcConfigDefaults.DEFAULT_TIMESTAMP_TZ_FORMATS, cfg.getTimestamp_formats());
        assertEquals(JdbcConfigDefaults.DEFAULT_TIMESTAMP_NTZ_FORMATS, cfg.getTimestamp_ntz_formats());
        assertEquals(JdbcConfigDefaults.DEFAULT_TIMESTAMP_ZONE_STRATEGY, cfg.getTimestamp_zone_strategy());
    }

    @Test
    void batchSizeFallsBackToDefault_whenZeroOrNegative() {
        assertEquals(JdbcConfigDefaults.DEFAULT_BATCH_SIZE, load("batch_size: 0\n", SELECT_OP).getBatch_size());
        assertEquals(JdbcConfigDefaults.DEFAULT_BATCH_SIZE, load("batch_size: -5\n", SELECT_OP).getBatch_size());
    }

    @Test
    void keepsExplicitGlobalValues() {
        JdbcConfig cfg = load("""
                batch_size: 50
                data_record_path: /payload
                stop_on_operation_error: false
                stop_on_row_error: false
                data_dump: true
                date_formats:
                  - yyyyMMdd
                timestamp_zone_strategy: FIXED
                fixed_zone_id: "Asia/Seoul"
                """, SELECT_OP);

        assertEquals(50, cfg.getBatch_size());
        assertEquals("/payload", cfg.getData_record_path());
        assertFalse(cfg.getStop_on_operation_error());
        assertFalse(cfg.getStop_on_row_error());
        assertTrue(cfg.getData_dump());
        assertEquals(List.of("yyyyMMdd"), cfg.getDate_formats());
        assertEquals(JdbcConfigDefaults.TimestampZoneStrategy.FIXED, cfg.getTimestamp_zone_strategy());
        assertEquals("Asia/Seoul", cfg.getFixed_zone_id());
    }

    @Test
    void appliesOperationDefaults_whenOmitted() {
        OperationConfig op = load("", SELECT_OP).getOperations().get(0);

        assertEquals(CommitAction.CONTINUE, op.getCommit_action());
        assertEquals(CommitScope.ALL, op.getCommit_scope());
    }

    @Test
    void fieldDirectionDefaultsToOut_forSelect_andIn_forOtherActions() {
        JdbcConfig cfg = load("", """
                operations:
                  - operation_name: sel
                    action_type: SELECT
                    data_record: data
                    sql: "SELECT 1 AS ONE FROM DUAL"
                    fields:
                      - { data_field: ONE, param: ONE, type: INT }
                  - operation_name: ins
                    action_type: INSERT
                    data_record: data
                    sql: "INSERT INTO T (ID) VALUES (:ID)"
                    fields:
                      - { data_field: ID, param: ID, type: STRING }
                """);

        assertEquals(Direction.OUT, cfg.getOperations().get(0).getFields().get(0).getDirection());
        assertEquals(Direction.IN, cfg.getOperations().get(1).getFields().get(0).getDirection());
    }

    @Test
    void appliesDefaultsToDetailOperations() {
        JdbcConfig cfg = load("", """
                operations:
                  - operation_name: master
                    action_type: INSERT
                    data_record: data
                    has_detail: true
                    sql: "INSERT INTO M (ID) VALUES (:ID)"
                    fields:
                      - { data_field: ID, param: ID, type: STRING }
                    detail_operations:
                      - operation_name: detail
                        action_type: INSERT
                        data_record: details
                        sql: "INSERT INTO D (ID) VALUES (:ID)"
                        fields:
                          - { data_field: ID, param: ID, type: STRING }
                """);

        OperationConfig detail = cfg.getOperations().get(0).getDetail_operations().get(0);
        assertEquals(CommitAction.CONTINUE, detail.getCommit_action());
        assertEquals(CommitScope.ALL, detail.getCommit_scope());
        assertEquals(Direction.IN, detail.getFields().get(0).getDirection());
    }

    @Test
    void parsesFieldTypesAsWritten() {
        OperationConfig op = load("", SELECT_OP).getOperations().get(0);

        assertEquals("STRING", op.getFields().get(0).getType());
        assertEquals("INT", op.getFields().get(1).getType());
        assertEquals(Direction.IN, op.getFields().get(0).getDirection());
    }

    // ---- max_row_limit: 기본값은 0(제한 없음), op 값이 전역 값보다 우선 ----

    private static int effectiveMaxRowLimit(String globalExtra, String opExtra) {
        JdbcConfig cfg = load(globalExtra,
                "operations:\n"
                + "  - operation_name: sel\n"
                + "    action_type: SELECT\n"
                + "    data_record: data\n"
                + opExtra
                + "    sql: \"SELECT 1 AS ONE FROM DUAL\"\n");
        return new EffectiveOperationConfig(cfg, cfg.getOperations().get(0)).getEffectiveMaxRowLimit();
    }

    @Test
    void maxRowLimitIsUnlimited_whenNotConfigured() {
        assertEquals(0, effectiveMaxRowLimit("", ""));
    }

    @Test
    void maxRowLimitUsesGlobalValue_whenOperationValueIsMissingOrZero() {
        assertEquals(5, effectiveMaxRowLimit("max_row_limit: 5\n", ""));
        assertEquals(5, effectiveMaxRowLimit("max_row_limit: 5\n", "    max_row_limit: 0\n"));
    }

    @Test
    void maxRowLimitPrefersOperationValue() {
        assertEquals(3, effectiveMaxRowLimit("max_row_limit: 5\n", "    max_row_limit: 3\n"));
        assertEquals(7, effectiveMaxRowLimit("", "    max_row_limit: 7\n"));
    }
}
