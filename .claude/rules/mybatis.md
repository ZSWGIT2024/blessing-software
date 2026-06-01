# MyBatis Mapper SQL 编写规范

## 核心规则

**Mapper 中如果包含动态 SQL（`<script>`、`<if>`、`<foreach>`、`<where>`、`<set>` 等 MyBatis 标签），必须新建对应的 `.xml` 文件，将 SQL 写在 XML 中，不得在 Mapper 接口的 `@Select` / `@Insert` / `@Update` / `@Delete` 注解中拼接。**

## 为什么

1. `@Select("<script>...")` 这种注解内嵌 XML 标签的写法，在某些 MyBatis 版本或 IDE 中会导致 SQL 解析错误
2. 注解中拼接长字符串可读性极差，难以维护和调试
3. XML 文件支持 MyBatis 原生的 `<if>`、`<foreach>` 等标签，不需要 `<script>` 包裹
4. XML 中的 SQL 可以被 IDE 的 SQL 语法高亮插件识别
5. 项目统一的 XML mapper 模式，便于团队协作

## 正确写法

### Mapper 接口（只声明方法签名）

```java
@Mapper
public interface CommentMapper {

    // 简单查询可以保留@Select注解
    @Select("SELECT * FROM comment WHERE id = #{id}")
    Comment findById(@Param("id") Integer id);

    // 动态SQL：只保留方法签名，不加任何SQL注解
    List<Comment> findPageForAdmin(@Param("offset") Integer offset,
                                   @Param("limit") Integer limit,
                                   @Param("status") String status,
                                   @Param("keyword") String keyword);
}
```

### XML 映射文件（resources/com/itheima/mapper/CommentMapper.xml）

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
    "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.itheima.mapper.CommentMapper">

    <select id="findPageForAdmin" resultType="com.itheima.pojo.Comment">
        SELECT * FROM comment
        <where>
            <if test="status != null and status != ''">
                AND status = #{status}
            </if>
            <if test="keyword != null and keyword != ''">
                AND content LIKE CONCAT('%', #{keyword}, '%')
            </if>
        </where>
        ORDER BY create_time DESC
        LIMIT #{limit} OFFSET #{offset}
    </select>

</mapper>
```

## 判断标准

以下情况**必须**使用 XML 文件：

| 场景 | 示例 |
|------|------|
| 动态 WHERE 条件 | `<if>`、`<where>` |
| 批量操作 | `<foreach>` |
| 动态 SET | `<set>` |
| 使用 `<script>` 包裹 | 任何含 `<script>` 的注解 |
| 复杂 JOIN/子查询 | 多表关联、嵌套查询 |
| 超过 3 行的 SQL | 长 SQL 影响可读性 |

以下情况**可以**使用 `@Select` / `@Insert` / `@Update` / `@Delete`：

- 单表简单 CRUD
- SQL 只有 1-2 行
- 不需要任何动态条件

## 其他注意事项

- XML 中不要再用 `<script>` 标签包裹（那是给注解用的）
- XML 文件放在 `src/main/resources/com/itheima/mapper/` 下
- 文件名与 Mapper 接口名一致：`XxxMapper.xml`
- namespace 使用 Mapper 接口的全限定类名
- 如需自定义 ResultMap，在 XML 中定义，不要混用 `@Results` 注解
