# MySQL 테스트 환경 (FunctionalTestForMysql)

## 구성
| 항목 | 값 |
|---|---|
| 서버 | MySQL Community 8.4.10 noinstall ZIP → `D:\wso2\mysql` (서비스 미등록, `my.ini` 포트 3306, 127.0.0.1 바인드, utf8mb4, +09:00) |
| 스키마/계정 | `siis` / `siis` / `siis1234` — `mysql_schema.sql` (MSSQL TB_USER_V2* 구성 이식 + TB_MYSQL_TYPES) |
| 드라이버 | `mysql-connector-j-8.4.0.jar` → MI `lib` |
| 데이터소스 | `siis-mysql-datasources.xml` → MI `conf/datasources/` (JNDI `jdbc/SST0004`) |
| 레지스트리 | `registry/jdbc/*mysql*.yaml`, `apitest_mysql_quirks.yaml`, `apitest_invalid_mysql_string_literal.yaml` |

## 기동 / 정지
```bash
D:/wso2/mysql/bin/mysqld --defaults-file=D:/wso2/mysql/my.ini          # 기동 (포그라운드)
D:/wso2/mysql/bin/mysqladmin -uroot -h127.0.0.1 shutdown                # 정지
D:/wso2/mysql/bin/mysql -uroot -h127.0.0.1 --default-character-set=utf8mb4 < mysql_schema.sql   # 스키마 재생성
```
MI 는 드라이버/데이터소스를 추가·변경한 뒤 재시작해야 한다. 실행: `mvn test -Dtest=FunctionalTestForMysql`

## 데이터소스 URL 권장 옵션
`tinyInt1isBit=false&yearIsDateType=false&rewriteBatchedStatements=true&useCursorFetch=true`
- `tinyInt1isBit=false` : 없으면 TINYINT(1) 이 YAML 타입과 무관하게 `true/false` 로 나간다 (TC108)
- `yearIsDateType=false` : 없으면 YEAR 가 `"2026-01-01"` 로 나간다 (TC108)
- `rewriteBatchedStatements=true` : 배치 INSERT 성능. 단 여러 행 UPSERT 의 affectedRows 가 실제(갱신 2·삽입 1)가 아니라 행당 1 로 보고된다 (TC064)
- `useCursorFetch=true` : 없으면 fetch_size 를 무시하고 결과 전체를 메모리에 올린다

## MSSQL 대비 차이 (테스트에 반영된 것)
- TIMESTAMP WITH TIME ZONE 없음 → TZ 컬럼은 `DATETIME(6)` (MySQL `TIMESTAMP` 는 1970~2038 만 저장, TC009/TC025 경계값 실패)
- UPSERT 는 `INSERT ... AS S ON DUPLICATE KEY UPDATE`, 갱신된 행의 영향 행 수는 2 (TC063/TC064)
- 프로시저 안에서 `START TRANSACTION/COMMIT` 을 쓰면 커넥터의 바깥 트랜잭션이 암묵 커밋되므로 쓰지 않는다
- Windows MySQL 은 `lower_case_table_names=1` (테이블명 소문자 저장, 대소문자 무시). Linux 기본값은 0 이라 SQL 의 테이블명 대소문자가 DB 와 일치해야 한다
- [커넥터 제약] SQL 파라미터 파서가 백슬래시 이스케이프('it\'s')·큰따옴표 문자열 안의 `:x` 를 파라미터로 오인 → 구성 검증 E400 (TC106/TC107)
