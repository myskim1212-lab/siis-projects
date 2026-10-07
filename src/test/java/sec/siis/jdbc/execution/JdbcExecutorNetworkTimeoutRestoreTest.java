package sec.siis.jdbc.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import sec.siis.jdbc.config.JdbcConfig;

/**
 * connection_read_timeout_ms로 바꾼 네트워크 타임아웃이 풀에 반납되기 전에 원래 값으로 되돌려지는지 검증한다.
 *
 * 배경: Tomcat 풀은 반납 때 Connection.setNetworkTimeout() 값을 되돌리지 않아, 커넥터가 건 값을 같은 데이터소스를 쓰는
 * 다음 요청과 풀의 검증(testOnBorrow/testWhileIdle)이 물려받는다(Oracle ojdbc8 시험으로 확인).
 * 가짜 Connection이 호출 순서를 기록한다. acquireConnection/releaseConnection/jcfg는 private이라 리플렉션으로 접근한다.
 */
class JdbcExecutorNetworkTimeoutRestoreTest {

    private static int seq = 0;

    private static String uniqueJndi() {
        return "test/restore/jndi/" + System.nanoTime() + "/" + (seq++);
    }

    private static class FakeDataSource implements DataSource {
        private final Connection connection;

        FakeDataSource(Connection connection) {
            this.connection = connection;
        }

        @Override public Connection getConnection() { return connection; }
        @Override public Connection getConnection(String username, String password) { return connection; }
        @Override public PrintWriter getLogWriter() { return null; }
        @Override public void setLogWriter(PrintWriter out) { }
        @Override public void setLoginTimeout(int seconds) { }
        @Override public int getLoginTimeout() { return 0; }
        @Override public java.util.logging.Logger getParentLogger() { throw new UnsupportedOperationException(); }
        @Override public <T> T unwrap(Class<T> iface) { return null; }
        @Override public boolean isWrapperFor(Class<?> iface) { return false; }
    }

    private static Object defaultFor(Class<?> returnType) {
        if (returnType == boolean.class) return Boolean.FALSE;
        if (returnType == int.class) return 0;
        if (returnType == long.class) return 0L;
        return null;
    }

    /**
     * @param original            getNetworkTimeout()이 돌려줄 값(= 데이터소스의 oracle.jdbc.ReadTimeout)
     * @param getTimeoutSupported false면 getNetworkTimeout()이 SQLFeatureNotSupportedException을 던진다
     * @param autoCommitFails     true면 setAutoCommit()이 SQLException을 던진다
     * @param closed              isClosed()가 돌려줄 값
     */
    private static Connection recordingConnection(final int original, final List<String> calls,
            final boolean getTimeoutSupported, final boolean autoCommitFails, final boolean closed) {
        InvocationHandler metaHandler = (proxy, method, args) -> {
            switch (method.getName()) {
                case "getDatabaseProductName": return "Oracle";
                case "getDatabaseProductVersion": return "19c";
                case "getURL": return "jdbc:oracle:thin:@fake";
                case "getUserName": return "faketest";
                case "toString": return "FakeDatabaseMetaData";
                case "hashCode": return System.identityHashCode(proxy);
                case "equals": return proxy == args[0];
                default: return defaultFor(method.getReturnType());
            }
        };
        final DatabaseMetaData meta = (DatabaseMetaData) Proxy.newProxyInstance(
                JdbcExecutorNetworkTimeoutRestoreTest.class.getClassLoader(),
                new Class<?>[] { DatabaseMetaData.class }, metaHandler);

        InvocationHandler connHandler = (proxy, method, args) -> {
            switch (method.getName()) {
                case "getMetaData": return meta;
                case "getNetworkTimeout":
                    if (!getTimeoutSupported) throw new SQLFeatureNotSupportedException("getNetworkTimeout");
                    return original;
                case "setNetworkTimeout":
                    calls.add("setNetworkTimeout:" + args[1]);
                    return null;
                case "setAutoCommit":
                    calls.add("setAutoCommit:" + args[0]);
                    if (autoCommitFails) throw new SQLException("simulated setAutoCommit failure", "08006");
                    return null;
                case "close":
                    calls.add("close");
                    return null;
                case "isClosed": return closed;
                case "toString": return "RecordingConnection";
                case "hashCode": return System.identityHashCode(proxy);
                case "equals": return proxy == args[0];
                default: return defaultFor(method.getReturnType());
            }
        };
        return (Connection) Proxy.newProxyInstance(
                JdbcExecutorNetworkTimeoutRestoreTest.class.getClassLoader(),
                new Class<?>[] { Connection.class }, connHandler);
    }

    private static JdbcExecutor newExecutor(Connection conn, Long readTimeoutMs) throws Exception {
        JdbcExecutor executor = new JdbcExecutor(new FakeDataSource(conn), uniqueJndi(), "TEST-MSG-ID");
        JdbcConfig jcfg = new JdbcConfig();
        jcfg.setConnection_retry_count(0);
        jcfg.setConnection_retry_interval_ms(0L);
        jcfg.setConnection_read_timeout_ms(readTimeoutMs);
        Field f = JdbcExecutor.class.getDeclaredField("jcfg");
        f.setAccessible(true);
        f.set(executor, jcfg);
        return executor;
    }

    private static Connection acquire(JdbcExecutor executor) throws Throwable {
        Method m = JdbcExecutor.class.getDeclaredMethod("acquireConnection");
        m.setAccessible(true);
        try {
            return (Connection) m.invoke(executor);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private static void release(JdbcExecutor executor, Connection conn) throws Throwable {
        Method m = JdbcExecutor.class.getDeclaredMethod("releaseConnection", Connection.class);
        m.setAccessible(true);
        try {
            m.invoke(executor, conn);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private static List<String> newCalls() {
        return Collections.synchronizedList(new ArrayList<String>());
    }

    @Test
    void restoresOriginalNetworkTimeout_afterAutoCommitAndBeforeClose() throws Throwable {
        List<String> calls = newCalls();
        Connection conn = recordingConnection(60000, calls, true, false, false);
        JdbcExecutor executor = newExecutor(conn, 5000L);
        calls.clear(); // 생성자가 타입 판별을 위해 한 호출은 제외

        Connection acquired = acquire(executor);
        release(executor, acquired);

        assertEquals(Arrays.asList("setNetworkTimeout:5000", "setAutoCommit:true", "setNetworkTimeout:60000", "close"), calls);
    }

    @Test
    void restoresToZero_whenDatasourceHadNoReadTimeout() throws Throwable {
        List<String> calls = newCalls();
        Connection conn = recordingConnection(0, calls, true, false, false); // 데이터소스에 ReadTimeout 이 없으면 원래 값은 0
        JdbcExecutor executor = newExecutor(conn, 5000L);
        calls.clear();

        release(executor, acquire(executor));

        assertEquals(Arrays.asList("setNetworkTimeout:5000", "setAutoCommit:true", "setNetworkTimeout:0", "close"), calls);
    }

    @Test
    void doesNotTouchNetworkTimeout_whenConnectionReadTimeoutNotConfigured() throws Throwable {
        List<String> calls = newCalls();
        Connection conn = recordingConnection(60000, calls, true, false, false);
        JdbcExecutor executor = newExecutor(conn, 0L);
        calls.clear();

        release(executor, acquire(executor));

        assertEquals(Arrays.asList("setAutoCommit:true", "close"), calls);
    }

    @Test
    void stillRestores_whenSetAutoCommitFails_andKeepsPreviousBehaviourOfSkippingClose() throws Throwable {
        List<String> calls = newCalls();
        Connection conn = recordingConnection(60000, calls, true, true, false);
        JdbcExecutor executor = newExecutor(conn, 5000L);
        calls.clear();

        release(executor, acquire(executor)); // 예외는 로그로만 남고 밖으로 나오지 않는다

        // setAutoCommit 실패 시 close() 를 건너뛰는 기존 동작은 그대로, 타임아웃 복구는 반드시 시도한다
        assertEquals(Arrays.asList("setNetworkTimeout:5000", "setAutoCommit:true", "setNetworkTimeout:60000"), calls);
    }

    @Test
    void doesNotRestore_whenOriginalValueCannotBeRead() throws Throwable {
        List<String> calls = newCalls();
        Connection conn = recordingConnection(60000, calls, false, false, false); // getNetworkTimeout 미지원
        JdbcExecutor executor = newExecutor(conn, 5000L);
        calls.clear();

        release(executor, acquire(executor));

        // 원래 값을 모르면 되돌리지 않는다(임의 값으로 덮어쓰지 않음). 타임아웃 적용 자체는 그대로 진행한다
        assertEquals(Arrays.asList("setNetworkTimeout:5000", "setAutoCommit:true", "close"), calls);
    }

    @Test
    void ignoresAlreadyClosedConnection() throws Throwable {
        List<String> calls = newCalls();
        Connection conn = recordingConnection(60000, calls, true, false, true); // 이미 닫힌(풀이 회수한) 연결
        JdbcExecutor executor = newExecutor(conn, 5000L);
        calls.clear();

        release(executor, acquire(executor));

        // 닫힌 연결에는 아무 호출도 하지 않는다(타임아웃 설정 호출은 acquire 단계에서 한 번)
        assertEquals(Arrays.asList("setNetworkTimeout:5000"), calls);
    }
}
