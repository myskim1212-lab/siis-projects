package sec.siis.jdbc.mediator.response;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import sec.siis.jdbc.config.ActionType;
import sec.siis.jdbc.config.ConfigValidationException;
import sec.siis.jdbc.config.JdbcConfig;
import sec.siis.jdbc.config.OperationConfig;
import sec.siis.jdbc.exception.ExceptionMessageUtils;
import sec.siis.jdbc.execution.JdbcExecutionOperationResult;
import sec.siis.jdbc.execution.JdbcExecutionResult;
import sec.siis.jdbc.util.DateTimeFormatUtil;

public class ApiResponseFactory {

    private static final String CODE_SUCCESS = "S000";
    private static final String CODE_PARTIAL_FAIL = "E206"; // 부분 실패
    private static final String CODE_SYSTEM_ERROR = "E500"; // 시스템/전체 에러
    private static final String CODE_CONFIG_VALIDATION_ERROR = "E400"; // 설정/검증 에러

    /** 처리 건수를 응답 HTTP 헤더로 노출할 때 사용하는 헤더 이름 */
    public static final String RECORD_COUNT_HEADER_NAME = "CUSTOM-LOG-recordcount";

    /**
     * CUSTOM-LOG-recordcount 헤더 값: 이번 호출에서 실제로 처리된 전송 건수(수신 또는 응답 건수).
     * DB 변경 행 수(affectedRows)는 쓰지 않으며, 값은 항상 숫자 문자열이다.
     *
     * 1) 대표 오퍼레이션 선정 — config 의 최상위 오퍼레이션 순서대로, 실행된 것(실행 결과가 있고 스킵되지 않음)만 대상
     *    (master/detail 이면 master 만 본다)
     *    1순위 SELECT                     : 첫 번째 SELECT
     *    2순위 INSERT / UPDATE / UPSERT   : 그중 첫 번째
     *    3순위 DELETE / PROCEDURE         : 그중 첫 번째
     *    실행된 오퍼레이션이 없으면 "0"
     * 2) 대표 오퍼레이션의 건수
     *    성공 + 커밋     : SELECT 는 응답 건수, 그 외는 수신 건수(데이터 없으면 0)
     *    성공 + 롤백     : 0 (같은 트랜잭션의 다른 오퍼레이션 실패로 반영되지 않음)
     *    실패            : 성공 건수 (ROW 커밋 부분 성공이면 커밋된 건수, 트랜잭션 실패면 0)
     */
    public static String resolveRecordCountHeader(JdbcConfig jcfg, JdbcExecutionResult execResult) {
        if (jcfg == null || jcfg.getOperations() == null || execResult == null) {
            return "0";
        }

        List<JdbcExecutionOperationResult> executed = new ArrayList<>();
        for (OperationConfig op : jcfg.getOperations()) {
            JdbcExecutionOperationResult r = findResult(execResult, op.getOperation_name());
            if (r != null && !r.isSkipped()) {
                executed.add(r);
            }
        }

        JdbcExecutionOperationResult rep = firstOfType(executed, EnumSet.of(ActionType.SELECT));
        if (rep == null) {
            rep = firstOfType(executed, EnumSet.of(ActionType.INSERT, ActionType.UPDATE, ActionType.UPSERT));
        }
        if (rep == null) {
            rep = firstOfType(executed, EnumSet.of(ActionType.DELETE, ActionType.PROCEDURE));
        }
        if (rep == null) {
            return "0";
        }
        return String.valueOf(processedCount(rep));
    }

    private static int processedCount(JdbcExecutionOperationResult r) {
        if (!r.isSuccess()) {
            // ROW 커밋 부분 성공: 커밋된 행 수. 트랜잭션 단위 실패는 성공 건수가 0 이다.
            return Math.max(r.getSuccessCount(), 0);
        }
        if (!r.isCommitted()) {
            return 0;
        }
        return r.getActionType() == ActionType.SELECT ? r.getResponseRecordCount() : r.getRequestRecordCount();
    }

    private static JdbcExecutionOperationResult findResult(JdbcExecutionResult execResult, String operationName) {
        if (operationName == null) {
            return null;
        }
        for (JdbcExecutionOperationResult r : execResult.getOperations()) {
            if (operationName.equals(r.getOperationName())) {
                return r;
            }
        }
        return null;
    }

    private static JdbcExecutionOperationResult firstOfType(List<JdbcExecutionOperationResult> executed,
            Set<ActionType> types) {
        for (JdbcExecutionOperationResult r : executed) {
            if (types.contains(r.getActionType())) {
                return r;
            }
        }
        return null;
    }

    /**
     * [CASE 1] 시스템 예외 발생 시 (DB 연결 전이나 실행 중 치명적 예외)
     */
    public static Map<String, Object> error(JdbcConfig jcfg, Exception e, String msgID, long startTime, long endTime, JdbcExecutionResult jdbcExecResult) {
        Map<String, Object> result = createHeader(jcfg, msgID, startTime, endTime);
        result.put("success", false);

        String collectedMessages = (e != null) ? ExceptionMessageUtils.collectMessages(e) : "Unknown error occurred";
        String code = (e instanceof ConfigValidationException) ? CODE_CONFIG_VALIDATION_ERROR : CODE_SYSTEM_ERROR;

        boolean isAnyCommitted = false;

        if (jdbcExecResult != null && !jdbcExecResult.getOperations().isEmpty()) {

            // skipped 제외
            List<JdbcExecutionOperationResult> executedOps = jdbcExecResult.getOperations().stream()
                    .filter(op -> !op.isSkipped())
                    .collect(Collectors.toList());

            isAnyCommitted = executedOps.stream().anyMatch(JdbcExecutionOperationResult::isCommitted);

            if (isAnyCommitted && !(e instanceof ConfigValidationException)) {
                code = CODE_PARTIAL_FAIL;
            }

            String opErrors = buildErrorDetails(executedOps);
            result.put("errorSummary", String.format("ERROR: %s \n[Operation Errors]:\n%s", collectedMessages, opErrors));
            result.put("operations", transformOperations(jdbcExecResult, isAnyCommitted));
        } else {
            result.put("errorSummary", collectedMessages);
            result.put("operations", Collections.emptyMap());
        }

        result.put("code", code);
        result.put("message", isAnyCommitted ? "Error occurred but some changes were committed." : collectedMessages);

        return result;
    }
    /**
     * [CASE 2] 실행 완료 후 결과를 분석하여 응답 생성 (전체성공/부분실패/전체실패)
     */
    public static Map<String, Object> createResponse(JdbcConfig jcfg, String msgID, long startTime, long endTime, JdbcExecutionResult execResult) {
        Map<String, Object> result = createHeader(jcfg, msgID, startTime, endTime);
        List<JdbcExecutionOperationResult> ops = execResult.getOperations();

        // skipped 제외한 실제 실행된 operation만 카운트
        List<JdbcExecutionOperationResult> executedOps = ops.stream()
                .filter(op -> !op.isSkipped())
                .collect(Collectors.toList());

        long totalOps   = executedOps.size();
        long successOps = executedOps.stream().filter(JdbcExecutionOperationResult::isSuccess).count();

        boolean isAnyCommitted = executedOps.stream().anyMatch(JdbcExecutionOperationResult::isCommitted);

        if (successOps == totalOps) {
            result.put("success", true);
            result.put("code", CODE_SUCCESS);
            result.put("message", "Request processed successfully.");
        } else {
            result.put("success", false);

            if (isAnyCommitted) {
                result.put("code", CODE_PARTIAL_FAIL);
                result.put("message", String.format("Partially committed. (Success: %d, Total: %d)", successOps, totalOps));
            } else {
                result.put("code", CODE_SYSTEM_ERROR);
                result.put("message", successOps > 0
                    ? "Transaction rolled back due to error."
                    : "All operations failed to execute.");
            }

            result.put("errorSummary", buildErrorDetails(executedOps));
        }

        result.put("operations", transformOperations(execResult, isAnyCommitted));
        return result;
    }
    
    
    /**
     * 에러 메시지를 가독성 있게 조합
     */
    private static String buildErrorDetails(List<JdbcExecutionOperationResult> ops) {
        return ops.stream()
                .filter(op -> !op.isSkipped())   // 방어적으로 한번 더
                .filter(op -> !op.isSuccess())
                .map(op -> {
                    String opName    = op.getOperationName();
                    String errDetail = (op.getErrorDetail() != null) ? op.getErrorDetail().trim() : "";

                    StringBuilder sb = new StringBuilder();
                    sb.append("[").append(opName).append("] ");
                    if (!errDetail.isEmpty()) {
                        sb.append(errDetail.replace("[", "(").replace("]", ")"));
                    }
                    return sb.toString();
                })
                .collect(Collectors.joining("\n"));
    }    
    /**
     * Select 오퍼레이션의 결과만 추출
     */
    private static Map<String, Object> extractSelectData(JdbcConfig jcfg, JdbcExecutionResult result) {
        return result.getOperations().stream()
                .filter(r -> ActionType.SELECT==r.getActionType() && r.getResultData() != null)
                .collect(Collectors.toMap(
                    r -> jcfg.findOperation(r.getOperationName())
                             .map(OperationConfig::getOperation_name)
                             .orElse(r.getOperationName()),
                    JdbcExecutionOperationResult::getResultData,
                    (oldVal, newVal) -> newVal,
                    LinkedHashMap::new
                ));
    }

    private static Map<String, Object> createHeader(JdbcConfig jcfg,String msgID, long startTime, long endTime) {
        Map<String, Object> header = new LinkedHashMap<>();
        
        // jcfg가 null이면 기본값 적용
        header.put("apiName", jcfg != null ? jcfg.getApi_name() : "UNKNOWN_API");
        header.put("targetSystemName", jcfg != null ? jcfg.getTarget_system_name() : "");
        header.put("targetSystemKey", jcfg != null ? jcfg.getTarget_system_key() : "");
        header.put("global_transaction_id", msgID != null ? msgID : "");
        header.put("startTime", DateTimeFormatUtil.formatTimestamp(startTime));
        header.put("endTime", DateTimeFormatUtil.formatTimestampOrNull(endTime));
        header.put("elapsedMs", (startTime > 0 && endTime >= startTime) ? (endTime - startTime) : 0);
        return header;
    }

    /**
     * 트랜잭션 상태에 따른 오퍼레이션 변환
     */
    private static Map<String, Object> transformOperations(JdbcExecutionResult execution, boolean isAnyCommitted) {
        if (execution == null || execution.getOperations() == null) {
            return Collections.emptyMap();
        }

        return execution.getOperations().stream()
                .filter(op -> !op.isSkipped())   // skipped 응답에서 제외
                .collect(Collectors.toMap(
                    op -> {
                        if (!isAnyCommitted && op.isSuccess()) {
                            op.setErrorMessage("Rolled back due to transaction failure");
                        }
                        return op.getOperationName();
                    },
                    op -> op,
                    (existing, replacement) -> existing,
                    LinkedHashMap::new
                ));
    }    
        
}