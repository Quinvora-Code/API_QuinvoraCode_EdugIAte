package com.quinvoracode.iecmcr.assistant.data;

import com.quinvoracode.iecmcr.assistant.config.AssistantProperties;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ejecuta las consultas del asistente en una transaccion de solo lectura, con tiempo y filas acotados.
 */
@Slf4j
@Service
public class DataQueryService {

    private final JdbcTemplate jdbcTemplate;
    private final AssistantProperties properties;
    private final ReadOnlyQueryGuard guard;
    private final TransactionTemplate readOnlyTransaction;

    public DataQueryService(JdbcTemplate jdbcTemplate,
                            AssistantProperties properties,
                            ReadOnlyQueryGuard guard,
                            PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
        this.guard = guard;
        this.readOnlyTransaction = new TransactionTemplate(transactionManager);
        this.readOnlyTransaction.setReadOnly(true);
        this.readOnlyTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public QueryResult run(String rawSql, RoleCode role) {
        String sql = guard.sanitize(rawSql, role, properties.maxSqlRows());

        return readOnlyTransaction.execute(status -> {
            jdbcTemplate.execute("SET LOCAL statement_timeout = " + properties.sqlTimeoutMs());
            return jdbcTemplate.query(sql, rs -> {
                ResultSetMetaData meta = rs.getMetaData();
                List<String> columns = new ArrayList<>(meta.getColumnCount());
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    columns.add(meta.getColumnLabel(i));
                }
                guard.checkColumns(columns);

                List<Map<String, Object>> rows = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        Object value = rs.getObject(i);
                        row.put(columns.get(i - 1), value == null ? null : String.valueOf(value));
                    }
                    rows.add(row);
                }
                return new QueryResult(columns, rows, rows.size() >= properties.maxSqlRows(), sql);
            });
        });
    }

    public record QueryResult(List<String> columns, List<Map<String, Object>> rows, boolean truncated, String sql) {
    }
}
