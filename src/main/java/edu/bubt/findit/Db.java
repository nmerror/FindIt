package edu.bubt.findit;
import java.sql.*;
import java.util.*;

final class Db {
    private Db() {}
    static Connection connect() throws SQLException {
        String url=System.getenv().getOrDefault("FINDIT_DB_URL", "jdbc:mysql://127.0.0.1:3307/findit?sslMode=DISABLED&allowPublicKeyRetrieval=true&connectionTimeZone=UTC");
        String user=System.getenv().getOrDefault("FINDIT_DB_USER","findit_app");
        String password=System.getenv("FINDIT_DB_PASSWORD");
        if(password==null || password.isBlank()) throw new SQLException("Set FINDIT_DB_PASSWORD before starting FindIt.");
        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(url,user,password);
    }
    interface Work<T> { T run(Connection c) throws Exception; }
    interface Mapper<T> { T map(ResultSet r) throws SQLException; }
    static <T> T read(Work<T> work) throws Exception { try(Connection c=connect()){return work.run(c);} }
    static <T> T tx(Work<T> work) throws Exception {
        try(Connection c=connect()){
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try { T value=work.run(c); c.commit(); return value; }
            catch(Exception e){try{c.rollback();}catch(SQLException x){e.addSuppressed(x);}throw e;}
        }
    }
    static PreparedStatement statement(Connection c,String sql,Object... args)throws SQLException{
        PreparedStatement p=c.prepareStatement(sql); try { bind(p,args); return p; } catch(SQLException e){p.close();throw e;}
    }
    private static void bind(PreparedStatement p,Object... args)throws SQLException{for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);}
    static <T> List<T> query(Connection c,String sql,Mapper<T> mapper,Object... args)throws SQLException{
        try(PreparedStatement p=statement(c,sql,args);ResultSet r=p.executeQuery()){
            List<T> list=new ArrayList<>();while(r.next())list.add(mapper.map(r));return list;
        }
    }
    static int update(Connection c,String sql,Object... args)throws SQLException{try(PreparedStatement p=statement(c,sql,args)){return p.executeUpdate();}}
    static long insert(Connection c,String sql,Object... args)throws SQLException{
        try(PreparedStatement p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){bind(p,args);p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){if(r.next())return r.getLong(1);throw new SQLException("No generated key");}}
    }
    static <T> T one(List<T> rows,String message){if(rows.isEmpty())throw new IllegalArgumentException(message);return rows.getFirst();}
    static void require(boolean condition,String message){if(!condition)throw new IllegalArgumentException(message);}
}
