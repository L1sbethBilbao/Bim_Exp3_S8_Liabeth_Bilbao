// test/java/com/duoc/cinesmagenta/infrastructure/jdbc/MockJdbc.java
package com.duoc.cinesmagenta.infrastructure.jdbc;

import static org.mockito.Mockito.*;

import java.sql.*;
import java.util.function.Supplier;

class MockJdbc {

    static class Bundle {
        Supplier<Connection> supplier;
        Connection cn;
        CallableStatement cs;
        PreparedStatement ps;
        ResultSet rs;
        ResultSet rsKeys;
    }

    static Bundle forCallableQuery(String callSql) throws Exception {
        Bundle b = new Bundle();
        b.cn = mock(Connection.class);
        b.cs = mock(CallableStatement.class);
        b.rs = mock(ResultSet.class);
        when(b.cn.prepareCall(callSql)).thenReturn(b.cs);
        when(b.cs.executeQuery()).thenReturn(b.rs);
        b.supplier = () -> b.cn;
        return b;
    }

    static Bundle forCallableExec(String callSql) throws Exception {
        Bundle b = new Bundle();
        b.cn = mock(Connection.class);
        b.cs = mock(CallableStatement.class);
        when(b.cn.prepareCall(callSql)).thenReturn(b.cs);
        b.supplier = () -> b.cn;
        return b;
    }

    static Bundle forPreparedQuery(String selectSql) throws Exception {
        Bundle b = new Bundle();
        b.cn = mock(Connection.class);
        b.ps = mock(PreparedStatement.class);
        b.rs = mock(ResultSet.class);
        when(b.cn.prepareStatement(selectSql)).thenReturn(b.ps);
        when(b.ps.executeQuery()).thenReturn(b.rs);
        b.supplier = () -> b.cn;
        return b;
    }

    static Bundle forInsertReturningKeys(String insertSql) throws Exception {
        Bundle b = new Bundle();
        b.cn = mock(Connection.class);
        b.ps = mock(PreparedStatement.class);
        b.rsKeys = mock(ResultSet.class);
        when(b.cn.prepareStatement(eq(insertSql), eq(Statement.RETURN_GENERATED_KEYS))).thenReturn(b.ps);
        when(b.ps.getGeneratedKeys()).thenReturn(b.rsKeys);
        b.supplier = () -> b.cn;
        return b;
    }
}
