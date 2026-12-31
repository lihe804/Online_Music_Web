package com.soundemotion.mybatis.typehandler;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundemotion.model.entity.Credit;
import java.io.IOException;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

/**
 * 制作人员列表与 JSON 字符串互转处理器：用于 tracks 表的 credits_json 列。
 *
 * <p>将 List&lt;Credit&gt;（角色 + 姓名）序列化为 JSON 数组保存；
 * 读取时解析回 List&lt;Credit&gt;，数据库为 NULL 或空白时返回空列表。</p>
 */
public class CreditListJsonTypeHandler extends BaseTypeHandler<List<Credit>> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<Credit>> TYPE = new TypeReference<>() {
    };

    /**
     * 将制作人员列表序列化为 JSON 并写入 SQL 参数。
     *
     * @param ps        JDBC PreparedStatement
     * @param i         参数下标（从 1 开始）
     * @param parameter 制作人员列表，null 时按空列表处理
     * @param jdbcType  MyBatis JDBC 类型
     * @throws SQLException JDBC 写入异常
     */
    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, List<Credit> parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setString(i, toJson(parameter == null ? List.of() : parameter));
    }

    /**
     * 按列名读取 JSON 文本并解析为制作人员列表。
     *
     * @param rs         JDBC 结果集
     * @param columnName 列名
     * @return 制作人员列表；列值为 NULL 或空白时返回空列表
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public List<Credit> getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return fromJson(rs.getString(columnName));
    }

    /**
     * 按列下标读取 JSON 文本并解析为制作人员列表。
     *
     * @param rs          JDBC 结果集
     * @param columnIndex 列下标
     * @return 制作人员列表；列值为 NULL 或空白时返回空列表
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public List<Credit> getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return fromJson(rs.getString(columnIndex));
    }

    /**
     * 从存储过程 CallableStatement 读取 JSON 文本参数。
     *
     * @param cs          JDBC CallableStatement
     * @param columnIndex 参数下标
     * @return 制作人员列表；参数值为 NULL 或空白时返回空列表
     * @throws SQLException JDBC 读取异常
     */
    @Override
    public List<Credit> getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return fromJson(cs.getString(columnIndex));
    }

    /**
     * 序列化制作人员列表为 JSON 字符串。
     *
     * @param value 制作人员列表
     * @return JSON 数组字符串
     */
    private static String toJson(List<Credit> value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (IOException ex) {
            throw new IllegalArgumentException("序列化制作人员列表失败", ex);
        }
    }

    /**
     * 反序列化 JSON 字符串为制作人员列表，空值兜底为空列表。
     *
     * @param json 数据库中的 JSON 文本
     * @return 制作人员列表
     */
    private static List<Credit> fromJson(String json) {
        try {
            return json == null || json.isBlank() ? List.of() : MAPPER.readValue(json, TYPE);
        } catch (IOException ex) {
            throw new IllegalArgumentException("反序列化制作人员列表失败: " + json, ex);
        }
    }
}
