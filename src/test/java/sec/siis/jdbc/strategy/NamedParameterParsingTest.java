package sec.siis.jdbc.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import sec.siis.jdbc.config.FieldConfig;

/**
 * BaseDbStrategy.parseNamedParameters: :param → ? 치환과 바인딩 순서.
 *
 * 실제 바인딩 결과(값)는 테스트 프로젝트 ApiValidationTest(TC-API-40~50) 가 API 로 검증한다.
 * 여기서는 응답에 드러나지 않는 치환된 SQL 문자열과 바인딩 파라미터 순서를 검증한다.
 */
class NamedParameterParsingTest {

    private final BaseDbStrategy strategy = new OracleStrategy("test-msg");

    private static FieldConfig field(String dataField, String param) {
        FieldConfig fc = new FieldConfig();
        fc.setData_field(dataField);
        fc.setParam(param);
        fc.setType("STRING");
        return fc;
    }

    private BaseDbStrategy.ParsedSql parse(String sql, Map<String, Object> row, FieldConfig... fields) {
        return strategy.parseNamedParameters(sql, row, List.of(fields));
    }

    @Test
    void replacesParametersInOrder() {
        BaseDbStrategy.ParsedSql p = parse("UPDATE T SET NAME = :NAME WHERE ID = :ID",
                Map.of("NAME", "n", "ID", "1"), field("NAME", "NAME"), field("ID", "ID"));

        assertEquals("UPDATE T SET NAME = ? WHERE ID = ?", p.sql);
        assertEquals(List.of("NAME", "ID"), p.paramNames);
    }

    @Test
    void repeatedParameterGetsOnePlaceholderPerOccurrence() {
        BaseDbStrategy.ParsedSql p = parse("SELECT :A, :A FROM DUAL", Map.of("a", "x"), field("a", "A"));

        assertEquals("SELECT ?, ? FROM DUAL", p.sql);
        assertEquals(List.of("A", "A"), p.paramNames);
    }

    @Test
    void collectionExpandsToPlaceholderList_insideConfiguredParentheses() {
        BaseDbStrategy.ParsedSql p = parse("SELECT * FROM T WHERE ID IN (:IDS)",
                Map.of("ids", List.of("1", "2", "3")), field("ids", "IDS"));

        assertEquals("SELECT * FROM T WHERE ID IN (?, ?, ?)", p.sql);
        assertEquals(List.of("IDS", "IDS", "IDS"), p.paramNames);
    }

    @Test
    void singleElementCollectionExpandsToOnePlaceholder() {
        BaseDbStrategy.ParsedSql p = parse("SELECT * FROM T WHERE ID IN (:IDS)",
                Map.of("ids", Set.of("1")), field("ids", "IDS"));

        assertEquals("SELECT * FROM T WHERE ID IN (?)", p.sql);
        assertEquals(List.of("IDS"), p.paramNames);
    }

    @Test
    void emptyCollectionBecomesNullLiteral_soInListMatchesNothing() {
        BaseDbStrategy.ParsedSql p = parse("SELECT * FROM T WHERE ID IN (:IDS)",
                Map.of("ids", List.of()), field("ids", "IDS"));

        assertEquals("SELECT * FROM T WHERE ID IN (NULL)", p.sql);
        assertEquals(List.of(), p.paramNames);
    }

    @Test
    void parameterWithoutValueOrMappingStillGetsPlaceholder() {
        // 값이 없으면 ? 는 남고, 바인딩 단계에서 NULL 이 들어간다
        BaseDbStrategy.ParsedSql p = parse("SELECT :A, :B FROM DUAL", new HashMap<>(), field("a", "A"));

        assertEquals("SELECT ?, ? FROM DUAL", p.sql);
        assertEquals(List.of("A", "B"), p.paramNames);
    }

    @Test
    void valueIsLookedUpThroughDataFieldMapping_caseSensitively() {
        // 컬렉션 확장 여부로 실제로 어떤 키의 값을 읽었는지 확인한다
        FieldConfig ids = field("ids", "IDS");
        BaseDbStrategy.ParsedSql mapped = parse("IN (:IDS)", Map.of("ids", List.of("1", "2")), ids);
        BaseDbStrategy.ParsedSql wrongCase = parse("IN (:IDS)", Map.of("IDS", List.of("1", "2")), ids);

        assertEquals("IN (?, ?)", mapped.sql);
        assertEquals("IN (?)", wrongCase.sql);
    }

    @Test
    void stringLiteralsAreCopiedUnchanged() {
        BaseDbStrategy.ParsedSql p = parse(
                "SELECT TO_CHAR(:TS, 'YYYY-MM-DD HH24:MI:SS'), 'it''s :A' FROM DUAL",
                Map.of(), field("ts", "TS"));

        assertEquals("SELECT TO_CHAR(?, 'YYYY-MM-DD HH24:MI:SS'), 'it''s :A' FROM DUAL", p.sql);
        assertEquals(List.of("TS"), p.paramNames);
    }

    @Test
    void postgresCastOperatorIsNotAParameter() {
        BaseDbStrategy.ParsedSql p = parse("SELECT CAST(:V AS varchar)::text, '7'::int",
                Map.of(), field("v", "V"));

        assertEquals("SELECT CAST(? AS varchar)::text, '7'::int", p.sql);
        assertEquals(List.of("V"), p.paramNames);
    }

    @Test
    void sqlWithoutParametersIsUnchanged() {
        BaseDbStrategy.ParsedSql p = parse("SELECT 1 FROM DUAL", Map.of());

        assertEquals("SELECT 1 FROM DUAL", p.sql);
        assertEquals(List.of(), p.paramNames);
    }
}
