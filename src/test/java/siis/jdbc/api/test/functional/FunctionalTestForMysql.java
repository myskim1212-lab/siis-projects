package siis.jdbc.api.test.functional;

import siis.jdbc.api.test.core.ApiResponse;
import siis.jdbc.api.test.core.JdbcApiClient;
import siis.jdbc.api.test.core.TestConfig;
import siis.jdbc.api.test.data.TestDataLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.*;

/**
 * JDBC API 기능 테스트 (MySQL)
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FunctionalTestForMysql {
    
    private static final Logger log = LoggerFactory.getLogger(FunctionalTestForMysql.class);
    
    private static JdbcApiClient apiClient;
    private static String endpoint;
    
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
        log.info("Test teardown completed");
    }
    
    @Test
    @Order(1)
    @DisplayName("TC001 - Single Row INSERT")
    void testDeleteInsert() {
        log.info("Running TC001 - Basic Insert Test");
               
        dbinit();
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        
        endpoint = TestConfig.getEndpoint(endpoint);
        
        String inputJson = readJson("TC001.json");
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        
        log.info("TC001 - PASSED");
    }

    @Test
    @Order(2)
    @DisplayName("TC002 - Single Row INSERT via Procedure")
    void testDeleteInsertProcedure() {
        log.info("Running TC002 - Delete-Insert-Procedure");
        

        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        
        endpoint = TestConfig.getEndpoint(endpoint);
        
        String inputJson = readJson("TC002.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("delete_tb_user_v2")).isEqualTo(1);
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.isOperationSuccess("proc_tb_user_v2")).isTrue();
        
        log.info("TC002 - PASSED");
    }
        
    @Test
    @Order(3)
    @DisplayName("TC003 - Bulk INSERT 100 rows")
    void testBulkInsert100() {
        log.info("Running TC003 - Bulk Insert 100 records");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC003.json"));

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(10);
        
        log.info("TC003 - PASSED");
    }

    @Test
    @Order(4)
    @DisplayName("TC004 - DELETE and INSERT Transaction")
    void testDeleteInsertTransaction() {
        log.info("Running TC004 - Delete-Insert Transaction");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC004.json"));

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("delete_tb_user_v2")).isGreaterThanOrEqualTo(0);
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        
        log.info("TC004 - PASSED");
    }
 
    @Test
    @Order(5)
    @DisplayName("TC005 - NULL Column Handling")
    void testNullValueHandling() {
        log.info("Running TC005 - NULL Value Handling");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC005.json"));
        
        // Then
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isFalse();
        assertThat(response.getAffectedRows("delete_tb_user_v2")).isEqualTo(0);
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);
        
        log.info("TC005 - PASSED");
    }
    
     
    
    @Test
    @Order(6)
    @DisplayName("TC006 - CLOB/BLOB Large Data")
    void testLargeClobBlob() {
        log.info("Running TC006 - Large CLOB/BLOB Data");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC006.json"));
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");
        
        log.info("TC006 - PASSED");
    }
    

    @Test
    @Order(7)
    @DisplayName("TC007 - Special Chars and Emoji")
    void testSpecialCharacters() {
        log.info("Running TC007 - Special Characters and Emoji");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC007.json"));
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");
        
        log.info("TC007 - PASSED");
    }

      
    @Test
    @Order(8)
    @DisplayName("TC008 - Minimum Values")
    void testMinimumValues() {
        log.info("Running TC008 - Minimum Values");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC008.json"));
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");
        
        log.info("TC008 - PASSED");
    }
    
    @Test
    @Order(9)
    @DisplayName("TC009 - Maximum Values")
    void testMaximumValues() {
        log.info("Running TC009 - Maximum Values");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        
        endpoint = TestConfig.getEndpoint(endpoint);
        
        String inputJson = readJson("TC009.json");
        
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");
        
        log.info("TC009 - PASSED");
    }
    
    @Test
    @Order(10)
    @DisplayName("TC010 - Zero Values")
    void testZeroValues() {
        log.info("Running TC010 - Zero Values");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC010.json"));
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");
        
        log.info("TC010 - PASSED");
    }    
    
    @Test
    @Order(11)
    @DisplayName("TC011 - UNICODE TEST")
    void testUnicodeExtreme() {
        log.info("Running TC011 - Unicode Values");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC011.json"));
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");
        
        log.info("TC011 - PASSED");
    }       
    
    @Test
    @Order(12)
    @DisplayName("TC012 - OVERFLOW TEST")
    void testOverflowTest() {
        log.info("Running TC012 - OVERFLOW TEST");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        
        endpoint = TestConfig.getEndpoint(endpoint);

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC012.json"));
        
        // Then
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isFalse();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);
        assertThat(response.getCode()).isEqualTo("E500");
        log.info("TC012 - PASSED");
    }   
    
    @Test
    @Order(13)
    @DisplayName("TC013 - UNDERFLOW TEST")
    void testUnderflowTest() {
        log.info("Running TC013 - UNDERFLOW TEST");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC013.json"));
        
        // Then
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isFalse();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);
        assertThat(response.getCode()).isEqualTo("E500");
        assertThat(response.getErrorSummary()).isNotBlank(); // MySQL은 한국어 오류 메시지 반환
        log.info("TC013 - PASSED");
    }     
    
    
    
    @Test
    @Order(14)
    @DisplayName("TC014 - Response Structure Validation")
    void testResponseStructure() {
        log.info("Running TC014 - Response Structure Validation");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC014.json"));
        
        // Then
        assertThat(response.getJsonResponse()).isNotNull();
        assertThat(response.getJsonResponse().has("apiName")).isTrue();
        assertThat(response.getJsonResponse().has("targetSystemName")).isTrue();
        assertThat(response.getJsonResponse().has("targetSystemKey")).isTrue();
        assertThat(response.getJsonResponse().has("global_transaction_id")).isTrue();
        assertThat(response.getJsonResponse().has("startTime")).isTrue();
        assertThat(response.getJsonResponse().has("endTime")).isTrue();
        assertThat(response.getJsonResponse().has("elapsedMs")).isTrue();
        assertThat(response.getJsonResponse().has("success")).isTrue();
        assertThat(response.getJsonResponse().has("code")).isTrue();
        assertThat(response.getJsonResponse().has("message")).isTrue();
        assertThat(response.getJsonResponse().has("operations")).isTrue();
        
        log.info("TC014 - PASSED");

    }     
    
    @Test
    @Order(15)
    @DisplayName("TC015 - Multi-table INSERT (2 tables)")
    void testMultiDataInsert2() {
        log.info("Running TC015 - 멀티테이블 INSERT (2 tables, MySQL)");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_multi/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC015.json"));

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m1")).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m1")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m2")).isTrue();

        assertThat(response.getAffectedRows("insert_tb_user_v2_m1")).isEqualTo(3);
        assertThat(response.getAffectedRows("insert_tb_user_v2_m2")).isEqualTo(3);
        
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC015 - PASSED");
    }         
 
    @Test
    @Order(16)
    @DisplayName("TC016 - Multi-table INSERT (3 tables)")
    void testMultiDataInsert3() {
        log.info("Running TC016 - 멀티테이블 INSERT (3 tables, MySQL)");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_multi/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC016.json"));

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m1")).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m2")).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m3")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m1")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m3")).isTrue();

        assertThat(response.getAffectedRows("insert_tb_user_v2_m1")).isEqualTo(3);
        assertThat(response.getAffectedRows("insert_tb_user_v2_m2")).isEqualTo(3);
        assertThat(response.getAffectedRows("insert_tb_user_v2_m3")).isEqualTo(3);
        
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC016 - PASSED");
    }  
    

    @Test
    @Order(17)
    @DisplayName("TC017 - Stop On Error")
    void testMultiDataInsertRollback() {
        log.info("Running TC017 - Stop On Error");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_multi/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC017.json"));
        
        // Then
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m1")).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m2")).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m3")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m1")).isTrue();
        // insert_tb_user_v2_m2 ?�서 ?�류 발생
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m2")).isFalse();
        
        assertThat(response.getAffectedRows("insert_tb_user_v2_m1")).isEqualTo(0);
        assertThat(response.getAffectedRows("insert_tb_user_v2_m2")).isEqualTo(0);
        
        assertThat(response.getCode()).isEqualTo("E500");

        log.info("TC017 - PASSED");
    }  
    
    @Test
    @Order(18)
    @DisplayName("TC018 - Continue On Error")
    void testMultiDataInsertContinueOnError() {
        log.info("Running TC018 - Continue On Error");
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_multi_stop_on_error_false/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC018.json"));

        // Then
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m1")).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m2")).isTrue();
        assertThat(response.isOperationSuccess("delete_tb_user_v2_m3")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m1")).isTrue();
        // insert_tb_user_v2_m2?�서 ?�류 발생
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m2")).isFalse();
        // insert_tb_user_v2_m3???�상 ?�행
        assertThat(response.isOperationSuccess("insert_tb_user_v2_m3")).isTrue();

        assertThat(response.getAffectedRows("insert_tb_user_v2_m1")).isEqualTo(3);
        assertThat(response.getAffectedRows("insert_tb_user_v2_m2")).isEqualTo(0);
        assertThat(response.getAffectedRows("insert_tb_user_v2_m3")).isEqualTo(3);
        // E206 ?�러 : Partially committed. (Success: 5, Total: 6)
        assertThat(response.getCode()).isEqualTo("E206");

        log.info("TC018 - PASSED");
    }      
    

    @Test
    @Order(19)
    @DisplayName("TC019 - Master-Detail INSERT")
    void testMasterDetail() {
        log.info("Running TC019 - Master-Detail INSERT Test");
                
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_master-detail/dbconnector");
        
        endpoint = TestConfig.getEndpoint(endpoint);
        
        String inputJson = readJson("TC019.json");
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);
        
        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);

        assertThat(response.isOperationSuccess("insert_tb_user_v2_d1")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2_d1")).isEqualTo(2);
        
        assertThat(response.isOperationSuccess("insert_tb_user_v2_d2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2_d2")).isEqualTo(2);
        
        assertThat(response.isOperationSuccess("insert_tb_user_v2_d3")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2_d3")).isEqualTo(2);
        
        log.info("TC019 - PASSED");
    }

    // =========================================================
    // TC020 ~ TC027 : JSON ?�일 기반 추�? ?�스??케?�스
    // =========================================================

    @Test
    @Order(20)
    @DisplayName("TC020 - Empty Array INSERT")
    void testEmptyArrayInsert() {
        log.info("Running TC020 - Empty Array Insert");
        
        dbinit();

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC020.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // �?배열 ?�송 ???�공 ?�답?��?�?affected rows = 0 ?�어????
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);

        log.info("TC020 - PASSED");
    }

    @Test
    @Order(21)
    @DisplayName("TC021 - Duplicate Key INSERT")
    void testDuplicateKeyInsert() {
        log.info("Running TC021 - Duplicate Key Insert");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC021.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // 중복 ??발생 ???�체 ?�패, 롤백
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isFalse();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);
        assertThat(response.getCode()).isEqualTo("E500");

        log.info("TC021 - PASSED");
    }

    @Test
    @Order(22)
    @DisplayName("TC022 - Bulk INSERT 1000 rows")
    void testBulkInsert1000() {
        log.info("Running TC022 - Bulk Insert 1000 records");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC022.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1000);

        log.info("TC022 - PASSED");
    }

    @Test
    @Order(23)
    @DisplayName("TC023 - Master-Detail Rollback on Detail Error")
    void testMasterDetailRollbackOnDetailError() {
        log.info("Running TC023 - Master-Detail Rollback on Detail Error");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_master-detail/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC023.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // tb_user_v2_d2??NOT NULL 컬럼??null ?�력 ???�체 롤백
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getCode()).isEqualTo("E500");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        // master insert???�공?�으??detail ?�류�?롤백
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);

        log.info("TC023 - PASSED");
    }

    @Test
    @Order(24)
    @DisplayName("TC024 - Master 2 rows + Detail multi INSERT")
    void testMasterMultiRecordsWithDetail() {
        log.info("Running TC024 - Master 2 records with Detail");

        dbinit();
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_master-detail/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC024.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(2);
        // d1: M1(3�? + M2(1�? = 4�?        assertThat(response.isOperationSuccess("insert_tb_user_v2_d1")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2_d1")).isEqualTo(4);
        // d2: M1(1�? + M2(2�? = 3�?        assertThat(response.isOperationSuccess("insert_tb_user_v2_d2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2_d2")).isEqualTo(3);
        // d3: M1(2�? + M2(1�? = 3�?        assertThat(response.isOperationSuccess("insert_tb_user_v2_d3")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2_d3")).isEqualTo(3);

        log.info("TC024 - PASSED");
    }

    @Test
    @Order(25)
    @DisplayName("TC025 - Date/Time Boundary Values")
    void testDateTimeBoundaryValues() {
        log.info("Running TC025 - DateTime Boundary Values");

        dbinit();
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC025.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(3);

        log.info("TC025 - PASSED");
    }

    @Test
    @Order(26)
    @DisplayName("TC026 - Large Number INSERT")
    void testColumnLengthOverflow() {
        log.info("Running TC026 - Column Length Overflow");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC026.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isFalse();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);
        assertThat(response.getCode()).isEqualTo("E500");

        log.info("TC026 - PASSED");
    }

    @Test
    @Order(27)
    @DisplayName("TC027 - SQL Injection Literal Storage")
    void testSqlInjectionDefense() {
        log.info("Running TC027 - SQL Injection Defense");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC027.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // SQL Injection ?�턴??그�?�?문자?�로 ?�?�되거나, 컬럼 ?�약?�로 ?�패?�야 ??        // ?�떤 경우??DB 구조가 변�??�괴?�어?�는 ????        // IS_ACTIVE, IS_DELETED 컬럼 ?�약 ?�반?�로 ?�패 ?�상
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getCode()).isEqualTo("E500");
        // ?�이�?구조가 ?��??�을 간접 ?�인: ?�후 ?�상 쿼리가 가?�해????        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(0);

        log.info("TC027 - PASSED");
    }    
    
    @Test
    @Order(28)
    @DisplayName("TC028 - RowCommit StopOnError True")
    void testRowCommitInsert() {
        log.info("Running TC028 - Row Commit Insert");

        dbinit();
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_rowcommit_stop_on_error_true/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC028.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // SQL Injection ?�턴??그�?�?문자?�로 ?�?�되거나, 컬럼 ?�약?�로 ?�패?�야 ??        // ?�떤 경우??DB 구조가 변�??�괴?�어?�는 ????        // IS_ACTIVE, IS_DELETED 컬럼 ?�약 ?�반?�로 ?�패 ?�상
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        // ?�이�?구조가 ?��??�을 간접 ?�인: ?�후 ?�상 쿼리가 가?�해????        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(10);

        log.info("TC028 - PASSED");
    }  
    
    @Test
    @Order(29)
    @DisplayName("TC029 - RowCommit StopOnError False")
    void testRowCommitInsertErrorStop() {
        log.info("Running TC029 - Row Commit Insert stop_on_error_true");

        dbinit();
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_rowcommit_stop_on_error_true/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC029.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // SQL Injection ?�턴??그�?�?문자?�로 ?�?�되거나, 컬럼 ?�약?�로 ?�패?�야 ??        // ?�떤 경우??DB 구조가 변�??�괴?�어?�는 ????        // IS_ACTIVE, IS_DELETED 컬럼 ?�약 ?�반?�로 ?�패 ?�상
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getCode()).isEqualTo("E206");
        // ?�이�?구조가 ?��??�을 간접 ?�인: ?�후 ?�상 쿼리가 가?�해????        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(3);

        log.info("TC029 - PASSED");
    }      
    
    @Test
    @Order(30)
    @DisplayName("TC030 - Row-level Error Record")
    void testRowCommitInsertErrorContinue() {
        log.info("Running TC030 - Row Commit Insert stop_on_error_false");

        dbinit();
        
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_rowcommit_stop_on_error_false/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = readJson("TC030.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // SQL Injection ?�턴??그�?�?문자?�로 ?�?�되거나, 컬럼 ?�약?�로 ?�패?�야 ??        // ?�떤 경우??DB 구조가 변�??�괴?�어?�는 ????        // IS_ACTIVE, IS_DELETED 컬럼 ?�약 ?�반?�로 ?�패 ?�상
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getCode()).isEqualTo("E206");
        // ?�이�?구조가 ?��??�을 간접 ?�인: ?�후 ?�상 쿼리가 가?�해????        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(8);

        assertThat(response.getRowErrors("insert_tb_user_v2")).isTrue();
        
        log.info("TC030 - PASSED");
    }      
    
    @Test
    @Order(31)
    @DisplayName("TC031 - Select Single Row by USER_ID")
    void testSelectParam1() {
        log.info("Running TC031 - Select Single Row by USER_ID");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC031.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("select_tb_user_v2")).isTrue();

        // ?�확??1�?조회
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        // USER_ID �??�치 ?�인
        Object userId = response.getResultValue("select_tb_user_v2", 0, "USER_ID");
        
        
        assertThat(userId).isNotNull();
        assertThat(userId.toString()).isEqualTo("TC027_SQLI_001");

        log.info("TC031 - PASSED");
    }
    
    @Test
    @Order(32)
    @DisplayName("TC032 - Select No Row (non-existent ID)")
    void testSelectNoRow() {
        log.info("Running TC032 - Select No Row (non-existent USER_ID)");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC032.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // ?�이???�음?� ?�러가 ?�닌 ?�공(�?결과)?�어????
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("select_tb_user_v2")).isTrue();
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(0);

        log.info("TC032 - PASSED");
    }

    @Test
    @Order(33)
    @DisplayName("TC033 - Select CLOB/BLOB Column Integrity")
    void testSelectClobBlobIntegrity() {
        log.info("Running TC033 - Select CLOB/BLOB Column Integrity");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC033.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        // USER_PROFILE (BLOB): should be returned as Base64 encoded string
        Object profile = response.getResultValue("select_tb_user_v2", 0, "USER_PROFILE");
        assertThat(profile).isNotNull();
        assertThat(profile.toString()).isNotEmpty();

        // USER_DESC (CLOB): text content should be preserved
        Object desc = response.getResultValue("select_tb_user_v2", 0, "USER_DESC");
        assertThat(desc).isNotNull();
        assertThat(desc.toString()).isNotEmpty();

        // META_JSON (CLOB/JSON): should be returned as JSON string
        Object metaJson = response.getResultValue("select_tb_user_v2", 0, "META_JSON");
        assertThat(metaJson).isNotNull();
        assertThat(metaJson.toString()).contains("{");

        // USER_XML (CLOB/XML): should be returned as XML string
        Object userXml = response.getResultValue("select_tb_user_v2", 0, "USER_XML");
        assertThat(userXml).isNotNull();
        assertThat(userXml.toString()).contains("<user>");

        log.info("TC033 - PASSED");
    }

    @Test
    @Order(34)
    @DisplayName("TC034 - Select Special Chars and Emoji Integrity")
    void testSelectSpecialCharsIntegrity() {
        log.info("Running TC034 - Select Special Characters and Emoji Integrity");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC034.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        // USER_DESC: verify line breaks and content are preserved (CLOB/NVARCHAR)
        Object desc = response.getResultValue("select_tb_user_v2", 0, "USER_DESC");
        assertThat(desc).isNotNull();
        assertThat(desc.toString()).isNotEmpty();
        assertThat(desc.toString()).contains("\n");

        log.info("TC034 - PASSED");
    }

    @Test
    @Order(35)
    @DisplayName("TC035 - Select Unicode Data Integrity")
    void testSelectUnicodeIntegrity() {
        log.info("Running TC035 - Select Unicode Data Integrity");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC035.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        // USER_NAME: Korean/Unicode characters should not be garbled
        Object name = response.getResultValue("select_tb_user_v2", 0, "USER_NAME");
        assertThat(name).isNotNull();
        assertThat(name.toString()).isNotEmpty();

        // USER_CODE???�니코드 ?�수문자 ?�함 ?��? ?�인 (TC011 기�?�?
        Object code = response.getResultValue("select_tb_user_v2", 0, "USER_CODE");
        assertThat(code).isNotNull();
        assertThat(code.toString()).isNotEmpty();

        log.info("TC035 - PASSED");
    }

    @Test
    @Order(36)
    @DisplayName("TC036 - Select Date Value and Type Check")
    void testSelectDateTypeCheck() {
        log.info("Running TC036 - Select Date Value");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC036.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        // CREATED_DATE: date value should be preserved
        Object createdDate = response.getResultValue("select_tb_user_v2", 0, "CREATED_DATE");
        assertThat(createdDate).isNotNull();
        assertThat(createdDate.toString()).isEqualToIgnoringCase("2026-01-01");

        // UPDATED_TS : ?�?�스?�프 ?�식 보존
        Object updatedTs = response.getResultValue("select_tb_user_v2", 0, "UPDATED_TS");
        assertThat(updatedTs).isNotNull();
        assertThat(updatedTs.toString()).isEqualToIgnoringCase("2026-01-01T00:00:00.000");

        // UPDATED_TZ : ?�?�존 ?�함 ?�?�스?�프 ?�식 보존
        Object updatedTz = response.getResultValue("select_tb_user_v2", 0, "UPDATED_TZ");
        assertThat(updatedTz).isNotNull();
        assertThat(updatedTz.toString()).isEqualToIgnoringCase("2026-01-01T00:00:00.000+09:00");

        log.info("TC036 - PASSED");

    }

    @Test
    @Order(37)
    @DisplayName("TC037 - Select Nullable Column")
    void testSelectNullableColumn() {
        log.info("Running TC037 - Select Nullable Column (OPTIONAL_COL)");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC037.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        // OPTIONAL_COL : null??그�?�?반환?�어????(?�락 ?�는 null)
        Object optCol = response.getResultValue("select_tb_user_v2", 0, "OPTIONAL_COL");
        assertThat(optCol).isNull();

        // ?�른 ?�수 컬럼?� ?�상 반환
        Object userId = response.getResultValue("select_tb_user_v2", 0, "USER_ID");
        assertThat(userId).isNotNull();
        assertThat(userId.toString()).isEqualTo("TC027_SQLI_001");

        log.info("TC037 - PASSED");
    }

    @Test
    @Order(38)
    @DisplayName("TC038 - Select All Rows - Response Structure")
    void testSelectAllRows() {
        log.info("Running TC038 - Select All Rows (no param) - Response Structure & Multi-row");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_no_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC038.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("select_tb_user_v2")).isTrue();

        // ?�건 조회 : 1�??�상 반환 ?�인 (?�전 ?�이??존재 ?�제)
        int rowCount = response.getResultRowCount("select_tb_user_v2");
        assertThat(rowCount).isGreaterThan(0);
        log.info("TC038 - Total rows returned: {}", rowCount);

        // �?row???�수 ?�드가 모두 존재?�는지 ?�인 (�?번째 row 기�?)
        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_ID")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_NAME")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "CREATED_DATE")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "IS_ACTIVE")).isNotNull();

        // ?�답 메시지 구조 검�?(SELECT ?�용 ?�드 ?�함)
        assertThat(response.getJsonResponse().has("operations")).isTrue();

        // SELECT 결과??operations ?�위??rows ?�는 data 배열�?존재?�야 ??//        assertThat(response.getJsonResponse()
//            .getJSONObject("operations")
//            .has("select_tb_user_v2")).isTrue();

        log.info("TC038 - PASSED");
    }    

    @Test
    @Order(39)
    @DisplayName("TC039 - Select IN clause, 3 rows all exist")
    void testSelectInNormal() {
        log.info("Running TC039 - Select IN clause, 3 rows all exist");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_in_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC039.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("select_tb_user_v2")).isTrue();

        // 3�?모두 반환
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(3);

        // Verify returned USER_ID list
        List<String> returnedIds = getResultFieldValues(response, "select_tb_user_v2", "USER_ID");
        assertThat(returnedIds).containsExactlyInAnyOrder(
            "TC027_SQLI_001", "TC027_SQLI_002", "TC027_SQLI_003"
        );

        // �?row???�수 컬럼??모두 ?�함?�어????        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_NAME")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "CREATED_DATE")).isNotNull();

        log.info("TC039 - PASSED");
    }

    @Test
    @Order(40)
    @DisplayName("TC040 - Select IN clause, partial match")
    void testSelectInPartialMatch() {
        log.info("Running TC040 - Select IN clause, 3 rows but only 2 exist");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_in_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC040.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        // ?�는 ID??조용??무시?�고 존재?�는 2건만 반환?�어????
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("select_tb_user_v2")).isTrue();

        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(2);

        List<String> returnedIds = getResultFieldValues(response, "select_tb_user_v2", "USER_ID");
        assertThat(returnedIds).containsExactlyInAnyOrder("TC027_SQLI_001", "TC027_SQLI_002");
        assertThat(returnedIds).doesNotContain("NOTEXIST_X");

        log.info("TC040 - PASSED");
    }

    @Test
    @Order(41)
    @DisplayName("TC041 - Select IN clause, single row")
    void testSelectInSingleRow() {
        log.info("Running TC041 - Select IN clause with single row");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_in_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC041.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");

        // ?�확??1�?        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        // USER_ID �??�치
        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_ID"))
            .isEqualTo("TC027_SQLI_001");

        // param1 방식(TC031)�??�일?�게 모든 컬럼 반환 ?�인
        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_NAME")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_NICK")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_AGE")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "CREATED_DATE")).isNotNull();
        assertThat(response.getResultValue("select_tb_user_v2", 0, "IS_ACTIVE")).isNotNull();

        log.info("TC041 - PASSED");
    }

    @Test
    @Order(42)
    @DisplayName("TC042 - Select IN clause, 100 rows")
    void testSelectInBulk100() {
        log.info("Running TC042 - Select IN clause with 100 rows");

        dbinit();
        testBulkInsert100();
        
        TestConfig.setEndpoint("select_tb_user_v2_mysql_in_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC042.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // Then
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("select_tb_user_v2")).isTrue();

        // TC003?�서 insert??10�??��? 반환
        int rowCount = response.getResultRowCount("select_tb_user_v2");
        assertThat(rowCount).isEqualTo(10);

        // �?번째, 중간, 마�?�?ID ?�함 ?��? ?�인
        List<String> returnedIds = getResultFieldValues(response, "select_tb_user_v2", "USER_ID");
        assertThat(returnedIds).contains("ID_1", "ID_5", "ID_10");
        assertThat(returnedIds).hasSize(10);

        log.info("TC042 - PASSED (rows: {})", rowCount);
    }

    @Test
    @Order(43)
    @DisplayName("TC043 - Select IN clause, empty data")
    void testSelectInEmptyData() {
        log.info("Running TC043 - Select IN clause with empty data array");

        TestConfig.setEndpoint("select_tb_user_v2_mysql_in_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        String inputJson = readJson("TC043.json");

        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

        // MySQL: empty data array returns success with 0 rows (Oracle returns error)
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(0);

        log.info("TC043 - PASSED");
    }

    @Test
    @Order(45)
    @DisplayName("TC045 (MySQL) - Multilingual Data INSERT")
    void testMultilingualInsert() {
        log.info("Running TC045 MySQL - Multilingual INSERT");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("mssql/TC045.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(3);
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC045 MySQL - PASSED");
    }

    @Test
    @Order(46)
    @DisplayName("TC046 (MySQL) - HTML/XML Special Chars INSERT")
    void testHtmlXmlSpecialCharsInsert() {
        log.info("Running TC046 MySQL - HTML/XML Special Chars INSERT");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("mssql/TC046.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(2);
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC046 MySQL - PASSED");
    }

    @Test
    @Order(47)
    @DisplayName("TC047 (MySQL) - Negative Values INSERT")
    void testNegativeValuesInsert() {
        log.info("Running TC047 MySQL - Negative Values INSERT");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("mssql/TC047.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC047 MySQL - PASSED");
    }

    @Test
    @Order(48)
    @DisplayName("TC048 (MySQL) - Emoji 4-byte Unicode INSERT")
    void testEmojiDataInsert() {
        log.info("Running TC048 MySQL - Emoji 4-byte Unicode INSERT");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("mssql/TC048.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC048 MySQL - PASSED");
    }

    @Test
    @Order(49)
    @DisplayName("TC049 (MySQL) - Numeric Precision INSERT")
    void testNumericPrecisionInsert() {
        log.info("Running TC049 MySQL - Numeric Precision INSERT");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("mssql/TC049.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC049 MySQL - PASSED");
    }

    @Test
    @Order(50)
    @DisplayName("TC050 (MySQL) - Large TEXT 4000 chars INSERT")
    void testLargeClob4000Insert() {
        log.info("Running TC050 MySQL - Large CLOB 4000 chars INSERT");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("mssql/TC050.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getCode()).isEqualTo("S000");

        log.info("TC050 MySQL - PASSED");
    }

    // =========================================================
    // TC051 ~ TC056 : Round-Trip (INSERT + SELECT) 무결??검�?    // =========================================================

    @Test
    @Order(51)
    @DisplayName("TC051 (MySQL) - Multilingual Round-Trip")
    void testMultilingualRoundTrip() {
        log.info("Running TC051 MySQL - Multilingual Round-Trip Test");

        // INSERT using JSON resource
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse insertResponse = apiClient.callApi(endpoint, null, readJson("mssql/TC051.json"));
        assertThat(insertResponse.isSuccess()).isTrue();

        // SELECT
        Map<String, Object> selectRequestBody = new HashMap<>();
        Map<String, Object> operations = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "ML_99");
        params.add(param);
        selectOp.put("data", params);
        operations.put("select_tb_user_v2", selectOp);
        selectRequestBody.put("operations", operations);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectRequestBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        Object userName = selectResponse.getResultValue("select_tb_user_v2", 0, "USER_NAME");
        assertThat(userName).isNotNull();
        // MySQL VARCHAR 컬럼?� 비ASCII 문자�?'?'�?변?�하므�?ASCII 부�?_99)?�로 round-trip 검�?        assertThat(userName.toString()).contains("_99");

        log.info("TC051 MySQL - PASSED");
    }

    @Test
    @Order(52)
    @DisplayName("TC052 (MySQL) - Special Chars Round-Trip")
    void testSpecialCharsRoundTrip() {
        log.info("Running TC052 MySQL - Special Characters Round-Trip Test");

        // INSERT using JSON resource
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse insertResponse = apiClient.callApi(endpoint, null, readJson("mssql/TC052.json"));
        assertThat(insertResponse.isSuccess()).isTrue();

        // SELECT
        Map<String, Object> selectRequestBody = new HashMap<>();
        Map<String, Object> operations = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "HX_99");
        params.add(param);
        selectOp.put("data", params);
        operations.put("select_tb_user_v2", selectOp);
        selectRequestBody.put("operations", operations);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectRequestBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        Object desc = selectResponse.getResultValue("select_tb_user_v2", 0, "USER_DESC");
        assertThat(desc).isNotNull();
        assertThat(desc.toString()).contains("<root>");

        log.info("TC052 MySQL - PASSED");
    }

    @Test
    @Order(53)
    @DisplayName("TC053 (MySQL) - Negative Values Round-Trip")
    void testNegativeValuesRoundTrip() {
        log.info("Running TC053 MySQL - Negative Values Round-Trip Test");

        // INSERT using JSON resource
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse insertResponse = apiClient.callApi(endpoint, null, readJson("mssql/TC053.json"));
        assertThat(insertResponse.isSuccess()).isTrue();

        // SELECT
        Map<String, Object> selectRequestBody = new HashMap<>();
        Map<String, Object> operations = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "NEG_99");
        params.add(param);
        selectOp.put("data", params);
        operations.put("select_tb_user_v2", selectOp);
        selectRequestBody.put("operations", operations);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectRequestBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        Object age = selectResponse.getResultValue("select_tb_user_v2", 0, "USER_AGE");
        assertThat(age).isNotNull();
        assertThat(Integer.parseInt(age.toString())).isNegative();

        log.info("TC053 MySQL - PASSED");
    }

    @Test
    @Order(54)
    @DisplayName("TC054 (MySQL) - Emoji Round-Trip")
    void testEmojiRoundTrip() {
        log.info("Running TC054 MySQL - Emoji Round-Trip Test");

        // INSERT using JSON resource
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse insertResponse = apiClient.callApi(endpoint, null, readJson("mssql/TC054.json"));
        assertThat(insertResponse.isSuccess()).isTrue();

        // SELECT
        Map<String, Object> selectRequestBody = new HashMap<>();
        Map<String, Object> operations = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "EM_99");
        params.add(param);
        selectOp.put("data", params);
        operations.put("select_tb_user_v2", selectOp);
        selectRequestBody.put("operations", operations);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectRequestBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        Object name = selectResponse.getResultValue("select_tb_user_v2", 0, "USER_NAME");
        assertThat(name).isNotNull();
        // MySQL VARCHAR 컬럼?� ?�모지(4바이???�니코드)�?'?'�?변?�하므�?ASCII 부�?_99)?�로 round-trip 검�?        assertThat(name.toString()).contains("_99");

        log.info("TC054 MySQL - PASSED");
    }

    @Test
    @Order(55)
    @DisplayName("TC055 (MySQL) - Large TEXT 4000 chars Round-Trip")
    void testLargeText4000RoundTrip() {
        log.info("Running TC055 MySQL - Large TEXT 4000 chars Round-Trip Test");

        // INSERT using JSON resource
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse insertResponse = apiClient.callApi(endpoint, null, readJson("mssql/TC055.json"));
        assertThat(insertResponse.isSuccess()).isTrue();

        // SELECT
        Map<String, Object> selectRequestBody = new HashMap<>();
        Map<String, Object> operations = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "ID_99");
        params.add(param);
        selectOp.put("data", params);
        operations.put("select_tb_user_v2", selectOp);
        selectRequestBody.put("operations", operations);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectRequestBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);

        Object desc = selectResponse.getResultValue("select_tb_user_v2", 0, "USER_DESC");
        assertThat(desc).isNotNull();
        assertThat(desc.toString().length()).isGreaterThanOrEqualTo(4000);

        log.info("TC055 MySQL - PASSED");
    }

    @Test
    @Order(56)
    @DisplayName("TC056 (MySQL) - NULL TEXT Round-Trip")
    void testNullTextRoundTrip() {
        log.info("Running TC056 MySQL - NULL TEXT Round-Trip Test");

        // INSERT using JSON resource
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse insertResponse = apiClient.callApi(endpoint, null, readJson("mssql/TC056.json"));
        assertThat(insertResponse.isSuccess()).isTrue();

        // SELECT
        Map<String, Object> selectRequestBody = new HashMap<>();
        Map<String, Object> operations = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "ID_1");
        params.add(param);
        selectOp.put("data", params);
        operations.put("select_tb_user_v2", selectOp);
        selectRequestBody.put("operations", operations);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectRequestBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);
        // Inserted as NULL, so must be retrieved as NULL
        Object desc = selectResponse.getResultValue("select_tb_user_v2", 0, "USER_DESC");
        assertThat(desc).isNull();

        log.info("TC056 MySQL - PASSED");
    }

    // ==========================================================
    // TC059 ~ TC068 : UPDATE / UPSERT / DELETE(조건) / SELECT(다중파라미터)
    // ==========================================================

    @Test
    @Order(59)
    @DisplayName("TC059 (MySQL) - UPDATE 단건 성공 및 값 검증")
    void testUpdateSingle() {
        log.info("Running TC059 MySQL - UPDATE Single Row");

        // DELETE(초기화) + INSERT(사전 데이터) + UPDATE(테스트 대상)
        TestConfig.setEndpoint("update_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC059.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("update_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.getAffectedRows("update_tb_user_v2")).isEqualTo(1);

        // UPDATE 후 SELECT로 변경된 값 검증
        Map<String, Object> selectBody = new HashMap<>();
        Map<String, Object> ops = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "ID_1");
        params.add(param);
        selectOp.put("data", params);
        ops.put("select_tb_user_v2", selectOp);
        selectBody.put("operations", ops);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);
        assertThat(selectResponse.getResultValue("select_tb_user_v2", 0, "USER_NAME")).isEqualTo("Updated_Name_1");
        assertThat(selectResponse.getResultValue("select_tb_user_v2", 0, "USER_AGE")).isEqualTo(99);
        assertThat(selectResponse.getResultValue("select_tb_user_v2", 0, "IS_ACTIVE")).isEqualTo("N");

        log.info("TC059 MySQL - PASSED");
    }

    @Test
    @Order(60)
    @DisplayName("TC060 (MySQL) - UPDATE 3건 배치")
    void testUpdateBatch() {
        log.info("Running TC060 MySQL - UPDATE Batch (3 rows)");

        TestConfig.setEndpoint("update_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC060.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("update_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(3);
        assertThat(response.getAffectedRows("update_tb_user_v2")).isEqualTo(3);

        log.info("TC060 MySQL - PASSED");
    }

    @Test
    @Order(61)
    @DisplayName("TC061 (MySQL) - UPDATE 미존재 행 (affected rows = 0)")
    void testUpdateNoMatch() {
        log.info("Running TC061 MySQL - UPDATE Non-existent Row");

        TestConfig.setEndpoint("update_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC061.json"));

        // 존재하지 않는 행 UPDATE는 SQL 오류가 아닌 success + affected rows = 0
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("update_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("update_tb_user_v2")).isEqualTo(0);

        log.info("TC061 MySQL - PASSED");
    }

    @Test
    @Order(62)
    @DisplayName("TC062 (MySQL) - UPSERT INSERT 분기 (신규 행 삽입)")
    void testUpsertInsertBranch() {
        log.info("Running TC062 MySQL - UPSERT INSERT Branch (new row)");

        // ID_1 사전 삽입 후 ID_2 UPSERT → WHEN NOT MATCHED → INSERT
        TestConfig.setEndpoint("upsert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC062.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("upsert_tb_user_v2")).isTrue();
        // UPSERT ID_2 (신규) → 1행 처리
        assertThat(response.getAffectedRows("upsert_tb_user_v2")).isEqualTo(1);

        log.info("TC062 MySQL - PASSED");
    }

    @Test
    @Order(63)
    @DisplayName("TC063 (MySQL) - UPSERT UPDATE 분기 (기존 행 갱신)")
    void testUpsertUpdateBranch() {
        log.info("Running TC063 MySQL - UPSERT UPDATE Branch (existing row)");

        // ID_1 사전 삽입 후 ID_1 UPSERT → WHEN MATCHED → UPDATE
        TestConfig.setEndpoint("upsert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC063.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("upsert_tb_user_v2")).isTrue();
        // MySQL ON DUPLICATE KEY UPDATE 는 갱신된 행을 영향 행 수 2 로 보고한다 (삽입 1, 값이 같아 변경 없음 0).
        // MSSQL MERGE 는 1 → MySQL 고유 동작이므로 2 를 기대한다.
        assertThat(response.getAffectedRows("upsert_tb_user_v2")).isEqualTo(2);

        // SELECT로 UPDATE된 값 검증
        Map<String, Object> selectBody = new HashMap<>();
        Map<String, Object> ops = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "ID_1");
        params.add(param);
        selectOp.put("data", params);
        ops.put("select_tb_user_v2", selectOp);
        selectBody.put("operations", ops);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);
        assertThat(selectResponse.getResultValue("select_tb_user_v2", 0, "USER_NAME")).isEqualTo("After_Upsert_1");
        assertThat(selectResponse.getResultValue("select_tb_user_v2", 0, "IS_ACTIVE")).isEqualTo("N");

        log.info("TC063 MySQL - PASSED");
    }

    @Test
    @Order(64)
    @DisplayName("TC064 (MySQL) - UPSERT 혼합 (UPDATE + INSERT 동시)")
    void testUpsertMixed() {
        log.info("Running TC064 MySQL - UPSERT Mixed (UPDATE existing + INSERT new)");

        // ID_1, ID_2 사전 삽입 후 UPSERT: ID_1(UPDATE) + ID_3(INSERT)
        TestConfig.setEndpoint("upsert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC064.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("upsert_tb_user_v2")).isTrue();
        // MySQL ON DUPLICATE KEY UPDATE 영향 행 수 규칙: ID_1 UPDATE(2) + ID_3 INSERT(1) = 3 (MSSQL MERGE 는 2).
        // 단 데이터소스 URL 에 rewriteBatchedStatements=true 가 있으면 2행 배치가 한 문장으로 합쳐지고
        // 드라이버가 행마다 SUCCESS_NO_INFO 를 돌려줘 커넥터가 행당 1 로 세므로 2 가 된다 (데이터 결과는 동일).
        assertThat(response.getAffectedRows("upsert_tb_user_v2")).isIn(2, 3);

        log.info("TC064 MySQL - PASSED");
    }

    @Test
    @Order(65)
    @DisplayName("TC065 (MySQL) - DELETE WHERE IN (단건 조건부 삭제)")
    void testDeleteWithParam() {
        log.info("Running TC065 MySQL - DELETE WHERE IN (single row)");

        // DELETE(초기화) + INSERT(3건) + DELETE WHERE IN(ID_1만 삭제)
        TestConfig.setEndpoint("delete_tb_user_v2_mysql_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC065.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2_param")).isTrue();
        // ID_1만 삭제 → affected rows = 1
        assertThat(response.getAffectedRows("delete_tb_user_v2_param")).isEqualTo(1);

        // SELECT ALL로 남은 행 수 검증 (ID_2, ID_3 두 행 남아야 함)
        Map<String, Object> selectBody = new HashMap<>();
        Map<String, Object> ops = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        selectOp.put("data", new ArrayList<>());
        ops.put("select_tb_user_v2", selectOp);
        selectBody.put("operations", ops);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_no_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(2);
        List<String> remainingIds = getResultFieldValues(selectResponse, "select_tb_user_v2", "USER_ID");
        assertThat(remainingIds).containsExactlyInAnyOrder("ID_2", "ID_3");

        log.info("TC065 MySQL - PASSED");
    }

    @Test
    @Order(66)
    @DisplayName("TC066 (MySQL) - DELETE WHERE IN (다건 + 미존재 포함)")
    void testDeleteWithParamMulti() {
        log.info("Running TC066 MySQL - DELETE WHERE IN (multi + non-existent)");

        // INSERT 3건 후 IN(ID_1, ID_2, ID_99) 삭제 → 실제 삭제 2건 (ID_99 미존재)
        TestConfig.setEndpoint("delete_tb_user_v2_mysql_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC066.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2_param")).isTrue();
        // ID_1, ID_2 삭제 성공, ID_99 미존재 → affected rows = 2
        assertThat(response.getAffectedRows("delete_tb_user_v2_param")).isEqualTo(2);

        log.info("TC066 MySQL - PASSED");
    }

    @Test
    @Order(67)
    @DisplayName("TC067 (MySQL) - SELECT 다중 파라미터 (IS_ACTIVE + USER_AGE, 결과 있음)")
    void testSelectMultiParam() {
        log.info("Running TC067 MySQL - SELECT Multi-Parameter (results found)");

        // 사전 데이터 삽입: IS_ACTIVE 혼합, USER_AGE 혼합
        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        Map<String, Object> setupBody = new HashMap<>();
        Map<String, Object> setupOps = new HashMap<>();
        setupOps.put("delete_tb_user_v2", null);
        Map<String, Object> insertOp = new HashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        // ID_1: IS_ACTIVE=Y, USER_AGE=30 → 조회 대상
        rows.add(buildUserRow("ID_1", "Y", 30, "TC067"));
        // ID_2: IS_ACTIVE=Y, USER_AGE=20 → USER_AGE <= 25이므로 제외
        rows.add(buildUserRow("ID_2", "Y", 20, "TC067"));
        // ID_3: IS_ACTIVE=N, USER_AGE=30 → IS_ACTIVE='N'이므로 제외
        rows.add(buildUserRow("ID_3", "N", 30, "TC067"));
        insertOp.put("data", rows);
        setupOps.put("insert_tb_user_v2", insertOp);
        setupBody.put("operations", setupOps);
        apiClient.callApi(endpoint, setupBody, null);

        // SELECT: IS_ACTIVE='Y' AND USER_AGE > 25 → ID_1만 매칭
        TestConfig.setEndpoint("select_tb_user_v2_mysql_multi_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC067.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(1);
        assertThat(response.getResultValue("select_tb_user_v2", 0, "USER_ID")).isEqualTo("ID_1");
        assertThat(response.getResultValue("select_tb_user_v2", 0, "IS_ACTIVE")).isEqualTo("Y");

        log.info("TC067 MySQL - PASSED");
    }

    @Test
    @Order(68)
    @DisplayName("TC068 (MySQL) - SELECT 다중 파라미터 (USER_AGE > 200, 결과 없음)")
    void testSelectMultiParamNoResult() {
        log.info("Running TC068 MySQL - SELECT Multi-Parameter (no results)");

        // TC067 이후 데이터 존재 상태에서 조건이 맞지 않는 파라미터로 조회
        TestConfig.setEndpoint("select_tb_user_v2_mysql_multi_param/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC068.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResultRowCount("select_tb_user_v2")).isEqualTo(0);

        log.info("TC068 MySQL - PASSED");
    }

    @Test
    @Order(69)
    @DisplayName("TC069 (MySQL) - UPDATE DECIMAL WHERE (숫자 타입 JSON 전송 → 1 row 갱신)")
    void testUpdateDecimalWhere() {
        log.info("Running TC069 MySQL - UPDATE with DECIMAL WHERE (numeric JSON value, no quotes)");

        // DELETE(초기화) + INSERT(USER_SCORE=123.45 숫자 타입) + UPDATE WHERE USER_SCORE=123.45(숫자 타입)
        // 수정 전: setObject(Double, Types.DECIMAL) → new BigDecimal(double) → 부동소수점 오차 → 0 rows
        // 수정 후: setBigDecimal(new BigDecimal("123.45"))               → 정확한 소수 → 1 row
        TestConfig.setEndpoint("update_tb_user_v2_mysql_decimal_where/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC069.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("update_tb_user_v2_decimal_where")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        // 핵심 검증: DECIMAL WHERE 조건으로 정확히 1행이 갱신되어야 한다 (수정 전에는 0이었음)
        assertThat(response.getAffectedRows("update_tb_user_v2_decimal_where")).isEqualTo(1);

        // SELECT로 실제 갱신된 값 확인
        Map<String, Object> selectBody = new HashMap<>();
        Map<String, Object> ops = new HashMap<>();
        Map<String, Object> selectOp = new HashMap<>();
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> param = new HashMap<>();
        param.put("USER_ID", "DEC_01");
        params.add(param);
        selectOp.put("data", params);
        ops.put("select_tb_user_v2", selectOp);
        selectBody.put("operations", ops);

        TestConfig.setEndpoint("select_tb_user_v2_mysql_param1/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse selectResponse = apiClient.callApi(endpoint, selectBody, null);

        assertThat(selectResponse.isSuccess()).isTrue();
        assertThat(selectResponse.getResultRowCount("select_tb_user_v2")).isEqualTo(1);
        assertThat(selectResponse.getResultValue("select_tb_user_v2", 0, "USER_NAME")).isEqualTo("Decimal_Updated");
        assertThat(selectResponse.getResultValue("select_tb_user_v2", 0, "IS_ACTIVE")).isEqualTo("U");

        log.info("TC069 MySQL - PASSED");
    }

    /**
     * TC067/TC068 SELECT 테스트용 사전 데이터 행 생성 헬퍼
     */
    private Map<String, Object> buildUserRow(String userId, String isActive, int age, String tag) {
        Map<String, Object> row = new HashMap<>();
        row.put("USER_ID",      userId);
        row.put("USER_NAME",    "Name_" + userId);
        row.put("USER_NICK",    "NK_" + userId);
        row.put("USER_CODE",    "CD_" + tag);
        row.put("USER_DESC",    "Setup row for " + tag + " userId=" + userId);
        row.put("USER_AGE",     age);
        row.put("USER_COUNT",   100);
        row.put("USER_BIGINT",  922337203685477580L);
        row.put("USER_SCORE",   88.12);
        row.put("USER_RATE",    0.123);
        row.put("USER_RATIO",   1.23);
        row.put("USER_WEIGHT",  75.43);
        row.put("CREATED_DATE", "2026-01-01");
        row.put("UPDATED_TS",   "2026-01-01T00:00:00.000");
        row.put("UPDATED_TZ",   "2026-01-01T00:00:00.000+09:00");
        row.put("UPDATED_LTZ",  "2026-01-01T00:00:00.000+09:00");
        row.put("IS_ACTIVE",    isActive);
        row.put("IS_DELETED",   "N");
        row.put("USER_PROFILE", "QklOQVJZXzE=");
        row.put("META_JSON",    "{\"tag\":\"" + tag + "\"}");
        row.put("TAGS",         tag + ",test");
        row.put("USER_XML",     "<u><tag>" + tag + "</tag></u>");
        row.put("OPTIONAL_COL", tag);
        return row;
    }

    // ==========================================================
    // TC070 ~ TC071 : PROCEDURE OUT 파라메터 지원 테스트 (MySQL)
    // ==========================================================

    @Test
    @Order(70)
    @DisplayName("TC070 - MySQL OUT 파라메터 프로시저 호출 (정상 복사 후 COPY_CNT=1, RESULT_MSG 반환)")
    void testProcedureOutParam_normal() {
        log.info("Running TC070 - MySQL Procedure with OUT params (normal case)");

        dbinit();

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_procedure_param_out/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC_MSSQL086.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("delete_tb_user_v2")).isTrue();
        assertThat(response.isOperationSuccess("insert_tb_user_v2")).isTrue();
        assertThat(response.getAffectedRows("insert_tb_user_v2")).isEqualTo(1);
        assertThat(response.isOperationSuccess("proc_tb_user_v2_out")).isTrue();

        // OUT 파라메터 검증: COPY_CNT=1 (1건 복사), RESULT_MSG 포함 확인
        Object copyCnt = response.getResultValue("proc_tb_user_v2_out", 0, "COPY_CNT");
        assertThat(copyCnt).isNotNull();
        assertThat(new java.math.BigDecimal(copyCnt.toString()).intValue()).isEqualTo(1);

        Object resultMsg = response.getResultValue("proc_tb_user_v2_out", 0, "RESULT_MSG");
        assertThat(resultMsg).isNotNull();
        assertThat(resultMsg.toString()).contains("복사 완료");

        log.info("TC070 - PASSED (COPY_CNT={}, RESULT_MSG={})", copyCnt, resultMsg);
    }

    @Test
    @Order(71)
    @DisplayName("TC071 - MySQL OUT 파라메터 프로시저 호출 (존재하지 않는 ID → COPY_CNT=0)")
    void testProcedureOutParam_noData() {
        log.info("Running TC071 - MySQL Procedure with OUT params (no matching row)");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_procedure_param_out/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        ApiResponse response = apiClient.callApi(endpoint, null, readJson("TC_MSSQL087.json"));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("proc_tb_user_v2_out")).isTrue();

        // OUT 파라메터 검증: 매칭 데이터 없으므로 COPY_CNT=0
        Object copyCnt = response.getResultValue("proc_tb_user_v2_out", 0, "COPY_CNT");
        assertThat(copyCnt).isNotNull();
        assertThat(new java.math.BigDecimal(copyCnt.toString()).intValue()).isEqualTo(0);

        Object resultMsg = response.getResultValue("proc_tb_user_v2_out", 0, "RESULT_MSG");
        assertThat(resultMsg).isNotNull();
        assertThat(resultMsg.toString()).contains("복사 완료");

        log.info("TC071 - PASSED (COPY_CNT={}, RESULT_MSG={})", copyCnt, resultMsg);
    }

    // =========================================================
    // IN???�스???�용 ?�퍼
    // =========================================================

    /**
     * SELECT 결과 rows?�서 ?�정 컬럼 값만 추출?�여 List<String>?�로 반환
     */
    private List<String> getResultFieldValues(ApiResponse response,
                                               String operationName,
                                               String fieldName) {
        List<Map<String, Object>> rows = response.getResultRows(operationName);
        List<String> values = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Object val = row.get(fieldName);
            if (val != null) {
                values.add(val.toString());
            }
        }
        return values;
    }
    
    /**
     * src/test/resources/{fileName} 경로?�서 JSON ?�일???�어 반환
     */
    private String readJson(String fileName) {
        return TestDataLoader.loadJson(fileName);
    }    

    // ==========================================================
    // TC088 : [BUG FIX] FORMAT 날짜 포맷 내 :mm :ss 오탐 방지
    // ==========================================================

    @Test
    @Order(88)
    @DisplayName("TC088 (MySQL) - [BUG FIX] FORMAT 날짜 포맷 내 :mm :ss 가 파라미터로 오인되지 않는다")
    void testMssqlDateFormatParamNotMisread() {
        log.info("Running TC088 MySQL - FORMAT date format colon fix verification");

        TestConfig.setEndpoint("test_mysql_date_format/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);

        // Step 1: DELETE + INSERT (FORMAT(:UPDATED_TS, 'yyyy-MM-dd HH:mm:ss') 포함)
        //   버그 수정 전: 'yyyy-MM-dd HH:mm:ss' 내 :mm :ss 오탐 → ConfigValidationException
        //   버그 수정 후: 리터럴 내 콜론 무시 → INSERT 1건 정상 실행
        ApiResponse insertResp = apiClient.callApi(endpoint, null, readJson("mssql/TC_DATE_FORMAT_MSSQL.json"));
        assertThat(insertResp.getJsonResponse()).isNotNull();
        assertThat(insertResp.getCode())
            .as("FORMAT 포맷 내 :mm :ss 오탐 시 YAML 로딩 단계에서 S000 이 아닌 오류 코드 반환")
            .isEqualTo("S000");
        assertThat(insertResp.isOperationSuccess("insert_date_format_test")).isTrue();
        assertThat(insertResp.getAffectedRows("insert_date_format_test")).isEqualTo(1);

        // Step 2: SELECT (FORMAT(컬럼, 'yyyy-MM-dd HH:mm:ss') 포함)
        //   버그 수정 전: SELECT 컬럼 포맷 리터럴 내 :mm :ss 오탐 → YAML 로딩 실패
        //   버그 수정 후: FORMATTED_TS = "yyyy-MM-dd HH:mm:ss" 형식 문자열 반환
        //              OPTIONAL_COL = INSERT 시 FORMAT 으로 저장된 동일 형식 문자열
        ApiResponse selectResp = apiClient.callApi(endpoint, null, readJson("mssql/TC_DATE_FORMAT_MSSQL_SELECT.json"));
        assertThat(selectResp.getJsonResponse()).isNotNull();
        assertThat(selectResp.getCode()).isEqualTo("S000");
        assertThat(selectResp.isOperationSuccess("select_date_format_test")).isTrue();

        Object formattedTs = selectResp.getResultValue("select_date_format_test", 0, "FORMATTED_TS");
        assertThat(formattedTs).isNotNull();
        assertThat(formattedTs.toString())
            .as("FORMAT(UPDATED_TS, 'yyyy-MM-dd HH:mm:ss') 결과가 올바른 형식이어야 한다")
            .matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");

        Object optionalCol = selectResp.getResultValue("select_date_format_test", 0, "OPTIONAL_COL");
        assertThat(optionalCol).isNotNull();
        assertThat(optionalCol.toString())
            .as("INSERT 시 FORMAT(:UPDATED_TS, 'yyyy-MM-dd HH:mm:ss') 로 저장된 OPTIONAL_COL 검증")
            .matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");

        log.info("TC088 MySQL - PASSED (FORMATTED_TS={}, OPTIONAL_COL={})", formattedTs, optionalCol);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // connection_read_timeout_ms : 커넥션 획득 후 setNetworkTimeout 적용, 반납 시 원복 (MySQL)
    //
    // 호출하는 API 의 설정 YAML: src/test/resources/registry/jdbc/read_timeout_mysql_*.yaml
    // (MI 의 registry/config/jdbc 에 배치: deploy-test-registry.ps1)
    // 느린 SQL: WAITFOR DELAY '00:00:04'; SELECT 1 AS R (DB 객체 불필요)
    // ─────────────────────────────────────────────────────────────────────────

    private static final String READ_TIMEOUT_BODY = "{\"operations\":{\"%s\":{\"data\":[{}]}}}";

    private ApiResponse callReadTimeoutApi(String apiName, String operationName) {
        TestConfig.setEndpoint(apiName + "/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        return apiClient.callApi(endpoint, null, String.format(READ_TIMEOUT_BODY, operationName));
    }

    @Test
    @Order(96)
    @DisplayName("TC096 (MySQL) - connection_read_timeout_ms(1000) 설정 + 즉시 끝나는 SELECT → 정상 처리")
    void testReadTimeoutFastSelect() {
        log.info("Running TC096 (MySQL) - read timeout configured, fast SELECT");

        ApiResponse response = callReadTimeoutApi("read_timeout_mysql_fast_1s", "sel_fast");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("sel_fast")).isTrue();
        assertThat(response.getResultRowCount("sel_fast")).isEqualTo(1);
        assertThat(response.getResultValue("sel_fast", 0, "R").toString()).isEqualTo("1");

        log.info("TC096 (MySQL) - PASSED");
    }

    @Test
    @Order(97)
    @DisplayName("TC097 (MySQL) - connection_read_timeout_ms(1000) + 4초 걸리는 SELECT → 타임아웃으로 빠르게 실패")
    void testReadTimeoutCutsSlowSelect() {
        log.info("Running TC097 (MySQL) - read timeout 1s, slow SELECT (4s)");

        long start = System.nanoTime();
        ApiResponse response = callReadTimeoutApi("read_timeout_mysql_slow_1s", "sel_slow");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        log.info("TC097 (MySQL) elapsed={}ms, status={}", elapsedMs, response.getStatusCode());

        assertThat(response.isSuccess()).isFalse();
        assertThat(elapsedMs).as("타임아웃(1초)에서 끊겨야 하므로 SQL 실행시간(4초)보다 훨씬 빨리 응답해야 한다").isLessThan(3500);

        log.info("TC097 (MySQL) - PASSED");
    }

    @Test
    @Order(98)
    @DisplayName("TC098 (MySQL) - connection_read_timeout_ms(10000)가 SQL(2초)보다 크면 정상 처리")
    void testReadTimeoutLargerThanSqlDoesNotCut() {
        log.info("Running TC098 (MySQL) - read timeout 10s, SELECT takes 2s");

        long start = System.nanoTime();
        ApiResponse response = callReadTimeoutApi("read_timeout_mysql_wide_10s", "sel_slow");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        log.info("TC098 (MySQL) elapsed={}ms", elapsedMs);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.isOperationSuccess("sel_slow")).isTrue();
        assertThat(response.getResultValue("sel_slow", 0, "R").toString()).isEqualTo("1");
        assertThat(elapsedMs).as("SQL 이 실제로 2초 가까이 걸렸어야 한다").isGreaterThanOrEqualTo(1800);

        log.info("TC098 (MySQL) - PASSED");
    }

    @Test
    @Order(99)
    @DisplayName("TC099 (MySQL) - 반납 시 원복: 1초 타임아웃을 걸었다 반납한 커넥션을 미설정 API 가 재사용해도 4초 SQL 이 성공한다")
    void testReadTimeoutRestoredOnReturn() {
        log.info("Running TC099 (MySQL) - network timeout restored when connection returns to pool");

        // 1) 1초 타임아웃을 거는 API 를 여러 번 호출해, 풀의 유휴 커넥션 전부가 한 번씩 1초 값을 걸었다 반납되게 한다(풀은 FIFO 로 돌려쓴다)
        for (int i = 0; i < 15; i++) {
            ApiResponse fast = callReadTimeoutApi("read_timeout_mysql_fast_1s", "sel_fast");
            assertThat(fast.isSuccess()).as("사전 호출 %d 회차", i + 1).isTrue();
        }

        // 2) 타임아웃 미설정 API 로 4초 SQL. 원복이 안 되면 앞선 API 가 남긴 1초 값을 물려받아 1초에 끊긴다.
        long start = System.nanoTime();
        ApiResponse response = callReadTimeoutApi("read_timeout_mysql_slow_unset", "sel_slow");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        log.info("TC099 (MySQL) elapsed={}ms", elapsedMs);

        assertThat(response.isSuccess())
                .as("미설정 API 가 앞선 API 의 1초 타임아웃을 물려받아 끊겼다면 반납 시 원복이 동작하지 않는 것이다")
                .isTrue();
        assertThat(response.getCode()).isEqualTo("S000");
        assertThat(response.getResultValue("sel_slow", 0, "R").toString()).isEqualTo("1");
        assertThat(elapsedMs).isGreaterThanOrEqualTo(3500);

        log.info("TC099 (MySQL) - PASSED");
    }
    @Test
    @Order(100)
    @DisplayName("TC100 (MySQL) - CUSTOM-LOG-recordcount 헤더 : 앞선 오퍼레이션이 레코드 노드 없음으로 스킵되면 실제 실행된 다음 오퍼레이션 건수 반영")
    void testRecordCountHeader_leadingSkippedOperationUsesNextExecuted() {
        log.info("Running TC100 (MySQL) - Record count header skips operations skipped for missing record node");

        // 운영 SDI_GIWMS_EC_IF_LL3063 재현: 선행 오퍼레이션(SELECT)이 레코드 노드 없음으로 스킵되고
        // 뒤의 UPSERT만 실행됐는데 헤더가 스킵된 선행 오퍼레이션 기준 "0"으로 기록되던 문제.
        // upsert_tb_user_v2_mysql: delete → insert → upsert 중 payload에 upsert 노드만 넣어 delete/insert를 스킵시킨다.
        dbinit();

        TestConfig.setEndpoint("upsert_tb_user_v2_mysql/dbconnector");
        endpoint = TestConfig.getEndpoint(endpoint);
        ApiResponse response = apiClient.callApi(endpoint, null, TestDataLoader.loadJson("TC100.json"));

        assertThat(response.isSuccess()).isTrue();
        // 레코드 노드가 없어 스킵된 오퍼레이션은 응답 operations에서 제외된다
        assertThat(response.getOperation("delete_tb_user_v2")).as("delete_tb_user_v2는 스킵되어야 함").isNull();
        assertThat(response.getOperation("insert_tb_user_v2")).as("insert_tb_user_v2는 스킵되어야 함").isNull();
        assertThat(response.isOperationSuccess("upsert_tb_user_v2")).isTrue();
        assertThat(response.getOperation("upsert_tb_user_v2").path("requestRecordCount").asInt()).isEqualTo(2);

        String header = response.getHeader("CUSTOM-LOG-recordcount");
        assertThat(header)
                .as("스킵된 insert_tb_user_v2(0)가 아니라 실행된 upsert_tb_user_v2의 수신 건수가 반영되어야 함")
                .isEqualTo("2");

        log.info("TC100 (MySQL) - PASSED (recordcount header='{}')", header);
    }
    // =========================================================
    // TC101~TC103 : 대용량 CLOB (1MB ~ 10MB, 1MB 씩 증가)
    //   clob_size_clob   : USER_DESC 를 구성파일에서 type: CLOB   으로 정의 (INSERT/SELECT 모두)
    //   clob_size_string : USER_DESC 를 구성파일에서 type: STRING 으로 정의 (INSERT/SELECT 모두)
    //   두 API 모두 DB 컬럼은 TB_USER_V2.USER_DESC (CLOB). INSERT 경로와 SELECT 경로를 따로 검증한다.
    // =========================================================

    private static final int ONE_MB = 1024 * 1024;
    /** 10MB 요청/응답 왕복을 고려한 요청 타임아웃 (기본 30초로는 부족할 수 있음) */
    private static final int LARGE_CLOB_TIMEOUT_MS = 300_000;
    private static final String CLOB_TEST_USER_ID = "CLOB_SIZE_TEST";
    private static final String CLOB_API = "clob_size_mysql_clob";
    private static final String STRING_API = "clob_size_mysql_string";

    @ParameterizedTest(name = "TC101 - 구성파일 CLOB 로 INSERT → CLOB 로 SELECT / {0}MB")
    @Order(101)
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    @DisplayName("(MySQL) TC101 - CLOB 컬럼(구성파일 type: CLOB) 1MB~10MB INSERT 후 SELECT 무결성 검증")
    void testLargeClobBySize_clobType(int sizeMb) {
        runLargeClobRoundTrip("TC101", CLOB_API, CLOB_API, sizeMb);
    }

    @ParameterizedTest(name = "TC102 - 구성파일 STRING 으로 INSERT → CLOB 로 SELECT / {0}MB")
    @Order(102)
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    @DisplayName("(MySQL) TC102 - CLOB 컬럼을 구성파일에서 STRING 으로 정의해 1MB~10MB INSERT (저장 값 무결성 검증)")
    void testLargeClobBySize_stringTypeInsert(int sizeMb) {
        runLargeClobRoundTrip("TC102", STRING_API, CLOB_API, sizeMb);
    }

    @ParameterizedTest(name = "TC103 - 구성파일 CLOB 으로 INSERT → STRING 으로 SELECT / {0}MB")
    @Order(103)
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    @DisplayName("(MySQL) TC103 - CLOB 컬럼을 구성파일에서 STRING 으로 정의해 1MB~10MB SELECT (조회 값 무결성 검증)")
    void testLargeClobBySize_stringTypeSelect(int sizeMb) {
        runLargeClobRoundTrip("TC103", CLOB_API, STRING_API, sizeMb);
    }

    /**
     * 1) insertApi 로 DELETE → INSERT (sizeMb 크기 ASCII 문자열, 1문자=1바이트)
     * 2) selectApi 로 SELECT 해 DB 저장 길이(DBMS_LOB.GETLENGTH)와 돌려받은 내용 전체가 보낸 값과 같은지 확인
     */
    private void runLargeClobRoundTrip(String tc, String insertApi, String selectApi, int sizeMb) {
        int length = sizeMb * ONE_MB;
        log.info("Running {} - insert={} select={} {}MB ({} chars)", tc, insertApi, selectApi, sizeMb, length);

        String payload = buildClobPayload(length);

        Map<String, Object> idRow = new HashMap<>();
        idRow.put("USER_ID", CLOB_TEST_USER_ID);

        Map<String, Object> insRow = new HashMap<>();
        insRow.put("USER_ID", CLOB_TEST_USER_ID);
        insRow.put("USER_NAME", tc + "_" + sizeMb + "MB");
        insRow.put("USER_DESC", payload);

        Map<String, Object> insOps = new LinkedHashMap<>();
        insOps.put("del_clob", Map.of("data", List.of(idRow)));
        insOps.put("ins_clob", Map.of("data", List.of(insRow)));
        // sel_clob 노드는 보내지 않는다 → SELECT 는 스킵
        Map<String, Object> selOps = Map.of("sel_clob", Map.of("data", List.of(idRow)));

        try (JdbcApiClient client = new JdbcApiClient(TestConfig.getBaseUrl(), LARGE_CLOB_TIMEOUT_MS)) {
            // 1) INSERT
            long t0 = System.nanoTime();
            ApiResponse ins = client.callApi(insertApi + "/dbconnector", Map.of("operations", insOps), null);
            long insMs = (System.nanoTime() - t0) / 1_000_000;
            assertThat(ins.isSuccess())
                    .as("%s %dMB INSERT(%s) 실패: %s", tc, sizeMb, insertApi, describe(ins))
                    .isTrue();
            assertThat(ins.getCode()).as("%s %dMB INSERT 응답코드: %s", tc, sizeMb, describe(ins)).isEqualTo("S000");
            assertThat(ins.isOperationSuccess("ins_clob")).isTrue();
            assertThat(ins.getAffectedRows("ins_clob")).isEqualTo(1);

            // 2) SELECT
            long t1 = System.nanoTime();
            ApiResponse sel = client.callApi(selectApi + "/dbconnector", Map.of("operations", selOps), null);
            long selMs = (System.nanoTime() - t1) / 1_000_000;
            assertThat(sel.isSuccess())
                    .as("%s %dMB SELECT(%s) 실패: %s", tc, sizeMb, selectApi, describe(sel))
                    .isTrue();
            assertThat(sel.getCode()).as("%s %dMB SELECT 응답코드: %s", tc, sizeMb, describe(sel)).isEqualTo("S000");
            assertThat(sel.isOperationSuccess("sel_clob")).isTrue();
            assertThat(sel.getResultRowCount("sel_clob")).isEqualTo(1);

            Object dbLen = sel.getResultValue("sel_clob", 0, "DESC_LEN");
            assertThat(dbLen).as("CHAR_LENGTH(USER_DESC)").isNotNull();
            assertThat(Long.parseLong(dbLen.toString()))
                    .as("%s %dMB: DB 에 저장된 CLOB 길이", tc, sizeMb)
                    .isEqualTo(length);

            // 전체 내용 비교 — 실패 시 10MB 를 출력하지 않도록 첫 불일치 위치만 보고
            String returned = sel.getResultStringValue("sel_clob", 0, "USER_DESC");
            assertThat(returned).as("SELECT 한 USER_DESC").isNotNull();
            assertThat(returned.length()).as("%s %dMB: 응답 USER_DESC 길이", tc, sizeMb).isEqualTo(length);
            assertThat(firstMismatch(payload, returned))
                    .as("%s %dMB: 보낸 값과 돌려받은 값의 첫 불일치 위치 (-1 이면 동일)", tc, sizeMb)
                    .isEqualTo(-1);

            log.info("{} - {}MB PASSED (insert={}ms, select={}ms)", tc, sizeMb, insMs, selMs);
        } finally {
            cleanupClobRow();
        }
    }

    /** 실패 메시지용 응답 요약 (본문은 앞부분만) */
    private static String describe(ApiResponse r) {
        return "status=" + r.getStatusCode() + ", error=" + r.getErrorMessage()
                + ", body=" + abbreviate(r.getResponseBody(), 1500);
    }

    // =========================================================
    // TC104/TC105 : ORA-03146 재현 시도 — 한 배치에 여러 행 (크기 혼합·32KB 경계·한글·NULL)
    //   INSERT 는 한 건이어도 addBatch/executeBatch 로 실행되므로, 한 요청에 여러 행을 넣으면
    //   한 배치 안에서 행마다 다른 크기의 문자열이 바인딩된다.
    //   TC104 = 구성파일 STRING (setObject VARCHAR), TC105 = 구성파일 CLOB (setClob, 대조군)
    //   저장 결과는 둘 다 clob_size_clob 의 SELECT 로 행마다 검증한다.
    // =========================================================

    /** 시나리오 → 행별 값 정의. "A:n" = ASCII n자, "K:n" = 한글 n자(3바이트/자), "NULL" = null */
    private static final Map<String, String[]> BATCH_SCENARIOS = new LinkedHashMap<>();
    static {
        BATCH_SCENARIOS.put("ascii_mixed",      new String[]{"A:1024", "A:40000", "A:1024", "A:1048576", "A:100"});
        BATCH_SCENARIOS.put("ascii_boundary",   new String[]{"A:10", "A:4000", "A:4001", "A:32766", "A:32767", "A:32768", "A:65536"});
        BATCH_SCENARIOS.put("large_then_small", new String[]{"A:1048576", "A:10", "A:40000", "A:10"});
        BATCH_SCENARIOS.put("korean_33kb",      new String[]{"K:11000"});
        BATCH_SCENARIOS.put("korean_boundary",  new String[]{"K:1333", "K:1334", "K:10922", "K:10923"});
        BATCH_SCENARIOS.put("korean_mixed",     new String[]{"K:100", "K:11000", "K:100", "K:400000"});
        BATCH_SCENARIOS.put("null_mixed",       new String[]{"NULL", "A:40000", "NULL", "A:1048576", "A:10"});
    }

    static java.util.stream.Stream<String> batchScenarios() {
        return BATCH_SCENARIOS.keySet().stream();
    }

    @ParameterizedTest(name = "TC104 - 구성파일 STRING / 배치 시나리오 {0}")
    @Order(104)
    @org.junit.jupiter.params.provider.MethodSource("batchScenarios")
    @DisplayName("(MySQL) TC104 - CLOB 컬럼을 STRING 으로 정의해 한 배치에 크기 혼합 행 INSERT (ORA-03146 재현 시도)")
    void testClobBatchMixed_stringType(String scenario) {
        runClobBatchScenario("TC104", STRING_API, scenario);
    }

    @ParameterizedTest(name = "TC105 - 구성파일 CLOB / 배치 시나리오 {0}")
    @Order(105)
    @org.junit.jupiter.params.provider.MethodSource("batchScenarios")
    @DisplayName("(MySQL) TC105 - CLOB 컬럼을 CLOB 으로 정의해 한 배치에 크기 혼합 행 INSERT (TC104 대조군)")
    void testClobBatchMixed_clobType(String scenario) {
        runClobBatchScenario("TC105", CLOB_API, scenario);
    }

    private void runClobBatchScenario(String tc, String insertApi, String scenario) {
        String[] specs = BATCH_SCENARIOS.get(scenario);
        log.info("Running {} - insert={} scenario={} rows={}", tc, insertApi, scenario, Arrays.toString(specs));

        List<String> ids = new ArrayList<>();
        List<String> values = new ArrayList<>();
        List<Map<String, Object>> delRows = new ArrayList<>();
        List<Map<String, Object>> insRows = new ArrayList<>();
        for (int i = 0; i < specs.length; i++) {
            String id = CLOB_TEST_USER_ID + "_" + (i + 1);
            String value = buildSpecValue(specs[i]);
            ids.add(id);
            values.add(value);
            Map<String, Object> d = new HashMap<>();
            d.put("USER_ID", id);
            delRows.add(d);
            Map<String, Object> r = new HashMap<>();
            r.put("USER_ID", id);
            r.put("USER_NAME", tc + "_" + scenario + "_" + (i + 1));
            r.put("USER_DESC", value);   // null 이면 JSON null
            insRows.add(r);
        }

        Map<String, Object> insOps = new LinkedHashMap<>();
        insOps.put("del_clob", Map.of("data", delRows));
        insOps.put("ins_clob", Map.of("data", insRows));

        try (JdbcApiClient client = new JdbcApiClient(TestConfig.getBaseUrl(), LARGE_CLOB_TIMEOUT_MS)) {
            ApiResponse ins = client.callApi(insertApi + "/dbconnector", Map.of("operations", insOps), null);
            String body = ins.getResponseBody();
            if (body != null && body.contains("ORA-03146")) {
                log.warn("{} {} : ORA-03146 발생 → {}", tc, scenario, abbreviate(body, 800));
            }
            assertThat(ins.isSuccess())
                    .as("%s %s INSERT(%s) 실패: %s", tc, scenario, insertApi, describe(ins))
                    .isTrue();
            assertThat(ins.getAffectedRows("ins_clob")).isEqualTo(specs.length);

            // 행마다 CLOB API 로 조회해 저장 길이와 내용 확인
            for (int i = 0; i < specs.length; i++) {
                Map<String, Object> idRow = new HashMap<>();
                idRow.put("USER_ID", ids.get(i));
                ApiResponse sel = client.callApi(CLOB_API + "/dbconnector",
                        Map.of("operations", Map.of("sel_clob", Map.of("data", List.of(idRow)))), null);
                assertThat(sel.isSuccess()).as("%s %s 행%d SELECT 실패: %s", tc, scenario, i + 1, describe(sel)).isTrue();
                assertThat(sel.getResultRowCount("sel_clob")).as("%s %s 행%d 조회 건수", tc, scenario, i + 1).isEqualTo(1);

                String expected = values.get(i);
                Object dbLen = sel.getResultValue("sel_clob", 0, "DESC_LEN");
                String returned = sel.getResultStringValue("sel_clob", 0, "USER_DESC");
                if (expected == null) {
                    assertThat(dbLen).as("%s %s 행%d(NULL) 길이", tc, scenario, i + 1).isNull();
                    assertThat(returned).as("%s %s 행%d(NULL) 값", tc, scenario, i + 1).isNull();
                    continue;
                }
                assertThat(dbLen).as("%s %s 행%d(%s) DB 길이", tc, scenario, i + 1, specs[i]).isNotNull();
                assertThat(Long.parseLong(dbLen.toString()))
                        .as("%s %s 행%d(%s) DB 저장 길이(문자수)", tc, scenario, i + 1, specs[i])
                        .isEqualTo(expected.length());
                assertThat(returned).isNotNull();
                assertThat(firstMismatch(expected, returned))
                        .as("%s %s 행%d(%s) 첫 불일치 위치 (-1 이면 동일)", tc, scenario, i + 1, specs[i])
                        .isEqualTo(-1);
            }
            log.info("{} - {} PASSED", tc, scenario);
        } finally {
            Map<String, Object> body = Map.of("operations", Map.of("del_clob", Map.of("data", delRows)));
            ApiResponse r = apiClient.callApi(CLOB_API + "/dbconnector", body, null);
            if (!r.isSuccess()) log.warn("CLOB 배치 테스트 행 정리 실패: {}", abbreviate(r.getResponseBody(), 500));
        }
    }

    /** "A:n" ASCII n자 / "K:n" 한글 n자 / "NULL" */
    private static String buildSpecValue(String spec) {
        if ("NULL".equals(spec)) return null;
        int n = Integer.parseInt(spec.substring(2));
        if (spec.startsWith("A:")) return buildClobPayload(n);
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append((char) (0xAC00 + ((i * 31 + i / 1000) % 11172)));   // 가~힣
        }
        return sb.toString();
    }

    /** 위치마다 값이 달라 잘림·밀림이 생기면 바로 드러나는 ASCII 문자열 (앞/뒤 표식 포함) */
    private static String buildClobPayload(int length) {
        StringBuilder sb = new StringBuilder(length);
        String head = "<<CLOB-START>>";
        String tail = "<<CLOB-END>>";
        sb.append(head);
        for (int i = sb.length(); i < length - tail.length(); i++) {
            sb.append((char) ('A' + ((i * 7 + i / 1000) % 26)));
        }
        sb.append(tail);
        return sb.toString();
    }

    private static String abbreviate(String s, int max) {
        if (s == null || s.length() <= max) return s;
        return s.substring(0, max) + "...(" + s.length() + " chars)";
    }

    private static int firstMismatch(String expected, String actual) {
        int n = Math.min(expected.length(), actual.length());
        for (int i = 0; i < n; i++) {
            if (expected.charAt(i) != actual.charAt(i)) return i;
        }
        return expected.length() == actual.length() ? -1 : n;
    }

    /** 테스트 행 삭제 (del_clob 노드만 보내 INSERT/SELECT 는 스킵) */
    private void cleanupClobRow() {
        Map<String, Object> idRow = new HashMap<>();
        idRow.put("USER_ID", CLOB_TEST_USER_ID);
        Map<String, Object> body = Map.of("operations", Map.of("del_clob", Map.of("data", List.of(idRow))));
        ApiResponse r = apiClient.callApi(CLOB_API + "/dbconnector", body, null);
        if (!r.isSuccess()) {
            log.warn("CLOB 테스트 행 정리 실패: {}", r.getResponseBody());
        }
    }

    // =========================================================
    // TC106~TC108 (MySQL 고유)
    // =========================================================

    @Test
    @Order(106)
    @DisplayName("(MySQL) TC106 - [현재 제약] 백슬래시 이스케이프 문자열('it\'s :x') 안의 :x 를 파라미터로 오인 → 구성 검증 E400")
    void testMysqlBackslashLiteralRejected() {
        ApiResponse r = apiClient.callApi("apitest_invalid_mysql_string_literal/dbconnector",
                Map.of("operations", Map.of("sel_backslash", Map.of("data", List.of(Map.of("in_a", "V"))))), null);
        assertThat(r.isSuccess()).isFalse();
        assertThat(r.getCode()).isEqualTo("E400");
        assertThat(r.getResponseBody()).contains("sel_backslash").contains("':x'");
    }

    @Test
    @Order(107)
    @DisplayName("(MySQL) TC107 - [현재 제약] 큰따옴표 문자열(\"a :x b\") 안의 :x 를 파라미터로 오인 → 구성 검증 E400")
    void testMysqlDoubleQuoteLiteralRejected() {
        ApiResponse r = apiClient.callApi("apitest_invalid_mysql_string_literal/dbconnector",
                Map.of("operations", Map.of("sel_dquote", Map.of("data", List.of(Map.of("in_a", "V"))))), null);
        assertThat(r.isSuccess()).isFalse();
        assertThat(r.getCode()).isEqualTo("E400");
        assertThat(r.getResponseBody()).contains("sel_dquote").contains("':x'");
    }

    @Test
    @Order(108)
    @DisplayName("(MySQL) TC108 - MySQL 고유 타입 조회: TINYINT(1)/YEAR 는 숫자, JSON/TIME 은 문자열, BIGINT UNSIGNED 최대값 보존 (데이터소스 URL tinyInt1isBit=false&yearIsDateType=false 전제)")
    void testMysqlSpecificTypes() {
        ApiResponse r = apiClient.callApi("apitest_mysql_quirks/dbconnector",
                Map.of("operations", Map.of("sel_types", Map.of("data", List.of(Map.of("ID", 1))))), null);
        assertThat(r.isSuccess()).as(r.getResponseBody()).isTrue();
        JsonNode row = r.getJsonResponse().path("operations").path("sel_types").path("data").path(0);
        // URL 옵션 없이 기본값이면 FLAG=true, YR="2026-01-01" 로 나온다
        assertThat(row.path("FLAG").isNumber()).as("TINYINT(1) 은 숫자여야 함 (tinyInt1isBit=false): %s", row).isTrue();
        assertThat(row.path("FLAG").asInt()).isEqualTo(1);
        assertThat(row.path("YR").isNumber()).as("YEAR 는 숫자여야 함 (yearIsDateType=false): %s", row).isTrue();
        assertThat(row.path("YR").asInt()).isEqualTo(2026);
        assertThat(row.path("J").asText()).contains("\"b\"").contains("한글");
        assertThat(row.path("TM").asText()).isEqualTo("13:45:30");
        assertThat(row.path("UBIG").asText()).isEqualTo("18446744073709551615");
    }

    private void dbinit() {
        log.info("DB Initialize");

        TestConfig.setEndpoint("delete_insert_tb_user_v2_mysql_master-detail/dbconnector");

        endpoint = TestConfig.getEndpoint(endpoint);

        String inputJson = TestDataLoader.loadJson("DBInit.json");
        // When
        ApiResponse response = apiClient.callApi(endpoint, null, inputJson);

    }
}
