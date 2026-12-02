package sec.siis.jdbc.mediator.response;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import sec.siis.jdbc.config.ActionType;
import sec.siis.jdbc.config.JdbcConfig;
import sec.siis.jdbc.config.OperationConfig;
import sec.siis.jdbc.execution.JdbcExecutionOperationResult;
import sec.siis.jdbc.execution.JdbcExecutionResult;

/**
 * CUSTOM-LOG-recordcount 헤더 값 산정 로직(ApiResponseFactory.resolveRecordCountHeader) 검증.
 *
 * 규칙: 실제로 처리된 전송 건수(수신/응답 건수), 항상 숫자.
 *  - 대표 선정(실행된 최상위 오퍼레이션만, config 순서): 1) 첫 SELECT 2) 첫 INSERT/UPDATE/UPSERT 3) 첫 DELETE/PROCEDURE
 *  - 성공+커밋: SELECT 응답 건수 / 그 외 수신 건수, 성공+롤백: 0, 실패: 성공 건수(ROW 부분 성공), 대표 없음: 0
 */
class ApiResponseFactoryRecordCountHeaderTest {

    /** config 와 실행 결과의 이름/타입이 어긋나지 않도록 하나의 소스(results)에서 둘 다 만든다. */
    private static JdbcConfig jcfgFrom(JdbcExecutionOperationResult... results) {
        JdbcConfig jcfg = new JdbcConfig();
        List<OperationConfig> ops = Arrays.stream(results).map(r -> {
            OperationConfig op = new OperationConfig();
            op.setOperation_name(r.getOperationName());
            op.setAction_type(r.getActionType());
            return op;
        }).collect(Collectors.toList());
        jcfg.setOperations(ops);
        return jcfg;
    }

    /** 정상 실행 결과: 성공이면 커밋된 것으로 둔다(실행기는 트랜잭션 커밋 시 committed=true). */
    private static JdbcExecutionOperationResult opResult(String name, ActionType type,
            boolean success, boolean skipped, int requestRecordCount, int responseRecordCount) {
        JdbcExecutionOperationResult r = new JdbcExecutionOperationResult();
        r.setOperationName(name);
        r.setActionType(type);
        r.setSuccess(success);
        r.setSkipped(skipped);
        r.setCommitted(success && !skipped);
        r.setRequestRecordCount(requestRecordCount);
        r.setResponseRecordCount(responseRecordCount);
        r.setSuccessCount(success && !skipped && type != ActionType.SELECT ? requestRecordCount : 0);
        return r;
    }

    private static JdbcExecutionOperationResult rolledBack(JdbcExecutionOperationResult r) {
        r.setCommitted(false);
        return r;
    }

    private static JdbcExecutionResult execResult(JdbcExecutionOperationResult... results) {
        JdbcExecutionResult result = new JdbcExecutionResult();
        for (JdbcExecutionOperationResult r : results) {
            result.add(r);
        }
        return result;
    }

    private static String header(JdbcExecutionOperationResult... results) {
        return ApiResponseFactory.resolveRecordCountHeader(jcfgFrom(results), execResult(results));
    }

    // ---------- 단일 오퍼레이션 ----------

    @Test
    void insert_returnsRequestRecordCount() {
        assertEquals("5", header(opResult("ins", ActionType.INSERT, true, false, 5, 0)));
    }

    @Test
    void update_returnsRequestRecordCount() {
        assertEquals("10", header(opResult("upd", ActionType.UPDATE, true, false, 10, 0)));
    }

    @Test
    void updateWithoutData_returnsZero() {
        assertEquals("0", header(opResult("upd", ActionType.UPDATE, true, false, 0, 0)));
    }

    @Test
    void upsert_returnsRequestRecordCount() {
        assertEquals("2", header(opResult("ups", ActionType.UPSERT, true, false, 2, 0)));
    }

    @Test
    void select_returnsResponseRecordCount() {
        assertEquals("7", header(opResult("sel", ActionType.SELECT, true, false, 0, 7)));
    }

    @Test
    void deleteWithData_returnsRequestRecordCount() {
        assertEquals("10", header(opResult("del", ActionType.DELETE, true, false, 10, 0)));
    }

    @Test
    void deleteWithoutData_returnsZero() {
        assertEquals("0", header(opResult("del", ActionType.DELETE, true, false, 0, 0)));
    }

    @Test
    void procedureWithoutData_returnsZero_notInternalSuccessCountOne() {
        // 데이터 없이 호출한 프로시저는 실행기가 성공 1건으로 기록하지만, 전송 건수 기준이므로 0
        JdbcExecutionOperationResult proc = opResult("proc", ActionType.PROCEDURE, true, false, 0, 1);
        proc.setSuccessCount(1);
        assertEquals("0", header(proc));
    }

    @Test
    void procedureWithData_returnsRequestRecordCount() {
        assertEquals("2", header(opResult("proc", ActionType.PROCEDURE, true, false, 2, 1)));
    }

    // ---------- SELECT 우선 ----------

    @Test
    void updateWithoutDataThenSelect_returnsSelectCount() {
        assertEquals("10", header(
                opResult("upd", ActionType.UPDATE, true, false, 0, 0),
                opResult("sel", ActionType.SELECT, true, false, 0, 10)));
    }

    @Test
    void updateThenSelect_returnsSelectCount() {
        assertEquals("20", header(
                opResult("upd", ActionType.UPDATE, true, false, 10, 0),
                opResult("sel", ActionType.SELECT, true, false, 0, 20)));
    }

    @Test
    void updateSelectUpdate_returnsSelectCount() {
        assertEquals("5", header(
                opResult("upd1", ActionType.UPDATE, true, false, 1, 0),
                opResult("sel", ActionType.SELECT, true, false, 0, 5),
                opResult("upd2", ActionType.UPDATE, true, false, 1, 0)));
    }

    @Test
    void twoSelects_returnsFirstSelectCount() {
        assertEquals("5", header(
                opResult("sel1", ActionType.SELECT, true, false, 0, 5),
                opResult("sel2", ActionType.SELECT, true, false, 0, 8)));
    }

    @Test
    void skippedSelect_fallsBackToDml() {
        // 운영 로그(SDI_GIWMS_EC_IF_LL3063): SELECT(스킵) → UPSERT 3개 → PROCEDURE(스킵)
        assertEquals("1", header(
                opResult("SELECT_ECIWMS_MBPRCA01", ActionType.SELECT, true, true, 0, 0),
                opResult("UPSERT_ECIWMS_MBPRCA01", ActionType.UPSERT, true, false, 1, 0),
                opResult("UPSERT_ECIWMS_MBPRCA02", ActionType.UPSERT, true, false, 24, 0),
                opResult("UPSERT_ECIWMS_MBPRCA03", ActionType.UPSERT, true, false, 192, 0),
                opResult("ECIWMS_P_MB_PRC_UPDATE_PC", ActionType.PROCEDURE, true, true, 0, 0)));
    }

    // ---------- DML 우선순위 ----------

    @Test
    void multiMaster_returnsFirstDmlCount() {
        assertEquals("2", header(
                opResult("m1", ActionType.INSERT, true, false, 2, 0),
                opResult("m2", ActionType.INSERT, true, false, 9, 0)));
    }

    @Test
    void deleteThenInsert_returnsInsertCount() {
        assertEquals("1", header(
                opResult("del", ActionType.DELETE, true, false, 10, 0),
                opResult("ins", ActionType.INSERT, true, false, 1, 0)));
    }

    @Test
    void deletesThenUpdate_returnsUpdateCount() {
        assertEquals("4", header(
                opResult("d1", ActionType.DELETE, true, false, 3, 0),
                opResult("d2", ActionType.DELETE, true, false, 5, 0),
                opResult("upd", ActionType.UPDATE, true, false, 4, 0)));
    }

    @Test
    void onlyDeleteAndProcedure_returnsFirstExecutedCount() {
        assertEquals("3", header(
                opResult("del", ActionType.DELETE, true, false, 3, 0),
                opResult("proc", ActionType.PROCEDURE, true, false, 0, 1)));
    }

    @Test
    void skippedDelete_usesNextExecutedProcedure() {
        assertEquals("2", header(
                opResult("del", ActionType.DELETE, true, true, 0, 0),
                opResult("proc", ActionType.PROCEDURE, true, false, 2, 1)));
    }

    @Test
    void masterDetail_usesMasterCountOnly() {
        // detail 은 최상위 오퍼레이션 목록에 없고 실행 결과에만 있다
        JdbcExecutionOperationResult master = opResult("ins_master", ActionType.INSERT, true, false, 1, 0);
        JdbcExecutionOperationResult detail = opResult("ins_detail", ActionType.INSERT, true, false, 4, 0);
        assertEquals("1", ApiResponseFactory.resolveRecordCountHeader(jcfgFrom(master), execResult(master, detail)));
    }

    // ---------- 실패 / 롤백 / 부분 성공 ----------

    @Test
    void failedTransaction_returnsZero() {
        assertEquals("0", header(opResult("ins", ActionType.INSERT, false, false, 5, 0)));
    }

    @Test
    void successfulButRolledBack_returnsZero() {
        // UPDATE 10건 성공 후 같은 트랜잭션의 SELECT 실패 → 전체 롤백
        assertEquals("0", header(
                rolledBack(opResult("upd", ActionType.UPDATE, true, false, 10, 0)),
                opResult("sel", ActionType.SELECT, false, false, 0, 0)));
    }

    @Test
    void rowCommitPartialSuccess_returnsSuccessCount() {
        // commit_scope ROW, stop_on_row_error=false: 10건 중 7건 커밋
        JdbcExecutionOperationResult upd = opResult("upd", ActionType.UPDATE, false, false, 10, 0);
        upd.setSuccessCount(7);
        upd.setFailCount(3);
        assertEquals("7", header(upd));
    }

    // ---------- 대표 없음 ----------

    @Test
    void allSkipped_returnsZero() {
        assertEquals("0", header(
                opResult("sel", ActionType.SELECT, true, true, 0, 0),
                opResult("ins", ActionType.INSERT, true, true, 0, 0)));
    }

    @Test
    void notFoundInExecutionResult_returnsZero() {
        JdbcConfig jcfg = jcfgFrom(opResult("ins", ActionType.INSERT, true, false, 5, 0));
        JdbcExecutionResult exec = execResult(opResult("other", ActionType.INSERT, true, false, 5, 0));
        assertEquals("0", ApiResponseFactory.resolveRecordCountHeader(jcfg, exec));
    }

    @Test
    void nullConfig_returnsZero() {
        assertEquals("0", ApiResponseFactory.resolveRecordCountHeader(null,
                execResult(opResult("ins", ActionType.INSERT, true, false, 5, 0))));
    }

    @Test
    void emptyOperationsInConfig_returnsZero() {
        JdbcConfig jcfg = new JdbcConfig();
        jcfg.setOperations(Collections.emptyList());
        assertEquals("0", ApiResponseFactory.resolveRecordCountHeader(jcfg,
                execResult(opResult("ins", ActionType.INSERT, true, false, 5, 0))));
    }

    @Test
    void emptyExecutionResult_returnsZero() {
        JdbcConfig jcfg = jcfgFrom(opResult("ins", ActionType.INSERT, true, false, 5, 0));
        assertEquals("0", ApiResponseFactory.resolveRecordCountHeader(jcfg, execResult()));
    }

    @Test
    void nullExecutionResult_returnsZero() {
        JdbcConfig jcfg = jcfgFrom(opResult("ins", ActionType.INSERT, true, false, 5, 0));
        assertEquals("0", ApiResponseFactory.resolveRecordCountHeader(jcfg, null));
    }
}
