package sec.siis.jdbc.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * SqlParamExtractor: 설정 검증(SQL 의 :param 이 fields 에 정의돼 있는지) 에 쓰는 파라미터 추출.
 */
class SqlParamExtractorTest {

    @Test
    void extractsNamedParameters() {
        assertEquals(Set.of("ID", "NAME"),
                SqlParamExtractor.extractNamedParams("UPDATE T SET NAME = :NAME WHERE ID = :ID"));
    }

    @Test
    void collapsesRepeatedParameters() {
        assertEquals(Set.of("A"), SqlParamExtractor.extractNamedParams("SELECT :A, :A FROM DUAL"));
    }

    @Test
    void returnsEmpty_whenNoParameters() {
        assertTrue(SqlParamExtractor.extractNamedParams("SELECT 1 FROM DUAL").isEmpty());
    }

    @Test
    void ignoresColonsInsideStringLiterals() {
        // Oracle 날짜 포맷의 :MI :SS 등은 파라미터가 아니다 (기능 테스트 TC088 의 원인)
        assertEquals(Set.of("TS"),
                SqlParamExtractor.extractNamedParams("SELECT TO_CHAR(:TS, 'YYYY-MM-DD HH24:MI:SS') FROM DUAL"));
    }

    @Test
    void ignoresColonsInsideLiteralsWithEscapedQuotes() {
        assertEquals(Set.of("B"),
                SqlParamExtractor.extractNamedParams("SELECT 'it''s :A' AS X, :B AS Y FROM DUAL"));
    }

    @Test
    void ignoresPostgresCastOperator() {
        assertEquals(Set.of("V"),
                SqlParamExtractor.extractNamedParams("SELECT CAST(:V AS varchar)::text, '7'::int"));
    }
}
