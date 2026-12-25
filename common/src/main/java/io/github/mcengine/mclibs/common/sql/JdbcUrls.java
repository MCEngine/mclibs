package io.github.mcengine.mclibs.common.sql;

/**
 * Builds the addresses of database servers. A connection is encrypted whenever
 * the server can, and one that stopped answering fails instead of hanging.
 */
public final class JdbcUrls {

    private static final int CONNECT_SECONDS = 10;
    private static final int ANSWER_SECONDS = 30;

    private JdbcUrls() {
    }

    /**
     * @param host      the host of the database server
     * @param port      the port
     * @param database  the database name
     * @param verifyTls whether to refuse a server without a valid certificate for {@code host}
     * @return the address for MySQL Connector/J
     */
    public static String mysql(String host, int port, String database, boolean verifyTls) {
        return "jdbc:mysql://" + host + ':' + port + '/' + database
                + "?sslMode=" + (verifyTls ? "VERIFY_IDENTITY" : "PREFERRED")
                + "&connectTimeout=" + CONNECT_SECONDS * 1000 + "&socketTimeout=" + ANSWER_SECONDS * 1000;
    }

    /**
     * @param host      the host of the database server
     * @param port      the port
     * @param database  the database name
     * @param verifyTls whether to refuse a server without a certificate for {@code host} from an authority that Java
     *                  knows; the driver alone reads only {@code ~/.postgresql/root.crt} and fails without that file
     * @return the address for the PostgreSQL driver
     */
    public static String postgresql(String host, int port, String database, boolean verifyTls) {
        return "jdbc:postgresql://" + host + ':' + port + '/' + database
                + "?sslmode=" + (verifyTls ? "verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory" : "prefer")
                + "&connectTimeout=" + CONNECT_SECONDS + "&socketTimeout=" + ANSWER_SECONDS;
    }
}
