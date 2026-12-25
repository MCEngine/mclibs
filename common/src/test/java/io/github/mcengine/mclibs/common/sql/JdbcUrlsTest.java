package io.github.mcengine.mclibs.common.sql;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JdbcUrlsTest {

    @Test
    void encryptsWhenTheServerCanAndVerifiesWhenAsked() {
        assertEquals("jdbc:mysql://db:3306/mc?sslMode=PREFERRED&connectTimeout=10000&socketTimeout=30000",
                JdbcUrls.mysql("db", 3306, "mc", false));
        assertEquals("jdbc:mysql://db:3306/mc?sslMode=VERIFY_IDENTITY&connectTimeout=10000&socketTimeout=30000",
                JdbcUrls.mysql("db", 3306, "mc", true));
        assertEquals("jdbc:postgresql://db:5432/mc?sslmode=prefer&connectTimeout=10&socketTimeout=30",
                JdbcUrls.postgresql("db", 5432, "mc", false));
        assertEquals("jdbc:postgresql://db:5432/mc?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory&connectTimeout=10&socketTimeout=30",
                JdbcUrls.postgresql("db", 5432, "mc", true));
    }
}
