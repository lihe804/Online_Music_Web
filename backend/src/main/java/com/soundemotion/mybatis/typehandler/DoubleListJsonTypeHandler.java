package com.soundemotion.mybatis.typehandler;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

/**
 * 浮点数列表与 JSON 字符串互转处理器：用于 tracks 表的 waveform_peaks_json 波形峰值列。
 *
 * <p>与原 JPA DoubleListJsonConverter 行为保持一致：
 * 列表为 null 时写入 SQL NULL；读取 NULL 或空白时返回 null（详情接口允许 waveformPeaks 为 null）。</p>
 */
public class DoubleListJsonTypeHandler extends BaseTypeHandler<List<Double>> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<Double>> TYPE = new TypeReference<>() {
    };

    /**
     * 将浮点列表序列化为 JSON 并写入 SQL 参数。
     *
     * @param ps        JDBC PreparedStatement
     * @param i         参数下标（从 1 开始）
     * @param parameter 浮点列表（非 null）
     * @param jdbcType  MyBatis JDBC 类型
     * @throws SQLException JDBC 写入异常
     */
    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, List<Double> parameter, JdbcType jdbcType)
            throws SQLException {
        try {
            ps.setString(i, MAPPER.writeValueAsString(parameter));
        } catch (IOException ex) {
            throw new IllegalArgumentException("序列化波形峰值列表失败", ex);
        }
    }

    /**
     * 按列名读取波形峰值 JSON 文本并解析为浮点列表。
     *
     * @param rs         JDBC 结果集
     * @param columnName 列名
     * @return 浮点列表；列值为 NULL 或空白时返回 null
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public List<Double> getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return fromJson(rs.getString(columnName));
    }

    /**
     * 按列下标读取波形峰值 JSON 文本并解析为浮点列表。
     *
     * @param rs          JDBC 结果集
     * @param columnIndex 列下标
     * @return 浮点列表；列值为 NULL 或空白时返回 null
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public List<Double> getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return fromJson(rs.getString(columnIndex));
    }

    /**
     * 从存储过程 CallableStatement 读取波形峰值 JSON 参数。
     *
     * @param cs          JDBC CallableStatement
     * @param columnIndex 参数下标
     * @return 浮点列表；参数值为 NULL 或空白时返回 null
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public List<Double> getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return fromJson(cs.getString(columnIndex));
    }

    /**
     * 反序列化 JSON 字符串为浮点列表。
     *
     * @param json 数据库中的 JSON 文本
     * @return 浮点列表；json 为 NULL 或空白时返回 null
     */
    private static List<Double> fromJson(String json) {
        try {
            return json == null || json.isBlank() ? null : MAPPER.readValue(json, TYPE);
        } catch (IOException ex) {
            throw new IllegalArgumentException("反序列化波形峰值列表失败: " + json, ex);
        }
    }
}
