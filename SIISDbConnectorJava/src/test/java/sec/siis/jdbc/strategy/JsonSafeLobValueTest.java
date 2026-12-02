package sec.siis.jdbc.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.sql.rowset.serial.SerialBlob;
import javax.sql.rowset.serial.SerialClob;

import org.junit.jupiter.api.Test;

/**
 * BaseDbStrategy.toJsonSafeValue: 구성파일 타입이 컬럼 타입과 달라 getObject 가 드라이버 LOB 객체를
 * 돌려줄 때(예: CLOB 컬럼을 STRING 으로 정의) 응답 JSON 에 넣을 수 있는 값으로 바뀌는지 확인한다.
 */
class JsonSafeLobValueTest {

    @Test
    void clobBecomesFullString() throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100_000; i++) {             // CHAR_BUFFER_SIZE(4096) 를 여러 번 넘는 길이
            sb.append((char) ('A' + i % 26));
        }
        sb.append("한글끝");
        String text = sb.toString();

        Object v = BaseDbStrategy.toJsonSafeValue(new SerialClob(text.toCharArray()));

        assertEquals(text, v);
    }

    @Test
    void blobBecomesBase64() throws Exception {
        byte[] bytes = "binary-\u0000-data".getBytes(StandardCharsets.UTF_8);

        Object v = BaseDbStrategy.toJsonSafeValue(new SerialBlob(bytes));

        assertEquals(Base64.getEncoder().encodeToString(bytes), v);
    }

    @Test
    void emptyClobBecomesEmptyString() throws Exception {
        assertEquals("", BaseDbStrategy.toJsonSafeValue(new SerialClob(new char[0])));
    }

    @Test
    void nonLobValuesAreReturnedUnchanged() throws Exception {
        assertNull(BaseDbStrategy.toJsonSafeValue(null));
        String s = "abc";
        assertSame(s, BaseDbStrategy.toJsonSafeValue(s));
        BigDecimal n = new BigDecimal("123.45");
        assertSame(n, BaseDbStrategy.toJsonSafeValue(n));   // NUMBER → STRING 정의 시 기존처럼 숫자 유지
    }
}
