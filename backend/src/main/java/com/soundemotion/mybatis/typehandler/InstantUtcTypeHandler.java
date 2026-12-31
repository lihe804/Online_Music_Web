package com.soundemotion.mybatis.typehandler;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Calendar;
import java.util.TimeZone;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

/**
 * Instant 类型处理器：统一按 UTC 时区读写数据库 datetime(6) 字段。
 *
 * <p>说明：原 JPA 方案通过 hibernate.jdbc.time_zone=UTC 保证时间存储口径一致；
 * 切换到 MyBatis 后由本处理器显式传入 UTC Calendar，避免服务器默认时区（如 Asia/Shanghai）
 * 影响存储值与游标分页比较。兼容 MySQL 8 与 H2 数据库。</p>
 */
@MappedTypes(Instant.class)
public class InstantUtcTypeHandler extends BaseTypeHandler<Instant> {

    /**
     * 写入非空 Instant：转换为 UTC 时间戳并携带 UTC Calendar 写入 JDBC。
     *
     * @param ps        JDBC PreparedStatement
     * @param i         参数下标（从 1 开始）
     * @param parameter 待写入的时间（UTC Instant）
     * @param jdbcType  MyBatis JDBC 类型
     * @throws SQLException JDBC 写入异常
     */
    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, Instant parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setTimestamp(i, Timestamp.from(parameter), utcCalendar());
    }

    /**
     * 按列名读取可空时间字段，并将数据库 UTC 时间转换为 Instant。
     *
     * @param rs         JDBC 结果集
     * @param columnName 列名
     * @return 时间 Instant；数据库为 NULL 时返回 null
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public Instant getNullableResult(ResultSet rs, String columnName) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(columnName, utcCalendar());
        return timestamp == null ? null : timestamp.toInstant();
    }

    /**
     * 按列下标读取可空时间字段（用于构造器/参数按位置映射场景）。
     *
     * @param rs          JDBC 结果集
     * @param columnIndex 列下标
     * @return 时间 Instant；数据库为 NULL 时返回 null
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public Instant getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(columnIndex, utcCalendar());
        return timestamp == null ? null : timestamp.toInstant();
    }

    /**
     * 从存储过程 CallableStatement 读取时间参数（项目当前未用存储过程，按接口约定实现）。
     *
     * @param cs          JDBC CallableStatement
     * @param columnIndex 参数下标
     * @return 时间 Instant；数据库为 NULL 时返回 null
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public Instant getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        Timestamp timestamp = cs.getTimestamp(columnIndex, utcCalendar());
        return timestamp == null ? null : timestamp.toInstant();
    }

    /**
     * 创建独立的 UTC 时区 Calendar 实例（Calendar 非线程安全，每次新建避免多线程共享问题）。
     *
     * @return 时区为 UTC 的新 Calendar 实例
     */
    private static Calendar utcCalendar() {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    }
}
