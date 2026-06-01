# 个人开发习惯与代码风格

## 前端 (Vue 3)

### 代码风格
- 使用 Composition API (`<script setup>`) 书写逻辑代码
- 提示信息统一使用 Element Plus 的 `ELMessage`（轻提示）和 `ElMessageBox`（确认对话框）
- 禁用 `console.log`，调试完成后清除所有调试语句

### 注释规范
- API 接口文件（`api/` 目录）：每个接口方法标注作用、参数说明、返回值说明
- 逻辑功能代码（stores, composables, utils）：关键逻辑步骤标注中文注释说明作用
- template 模板：复杂模板结构（多条件渲染、循环嵌套）标注注释说明区块用途
- 组件 props/emits：必须标注用途说明

### 其他规范
- Pinia store 按业务领域拆分，避免单个 store 过大
- 异步操作显示 loading 状态，错误使用 ELMessage.error 提示
- 敏感操作（删除、封禁等）使用 ElMessageBox.confirm 二次确认

## 后端 (Spring Boot / Java)

### 注释规范
- Controller：每个接口标注作用说明、参数说明
- Service：核心业务方法标注逻辑说明
- Mapper XML：复杂 SQL 标注查询目的
- DTO/Entity：字段标注业务含义

### 数据库与缓存
- **联表查询必须规避 N+1 问题**：使用 JOIN、批量查询、`IN` 子查询等方式
- **缓存穿透**：查询 null 值也缓存（短过期），或使用布隆过滤器
- **缓存击穿**：热点数据使用互斥锁或逻辑过期方案
- **缓存雪崩**：缓存过期时间加随机值，避免同时过期
- Redis 操作注意原子性，使用 Lua 脚本保证复杂操作的原子性

### AI 生成代码注意事项
- **安全**：防止 SQL 注入（参数化查询）、XSS（HTML 转义）、CSRF、越权访问
- **性能**：避免循环内查询数据库，批量操作注意事务边界
- **并发**：注意线程安全，`ThreadLocal` 使用后必须清理
- **异常**：所有外部调用（DB、Redis、OSS）必须有异常处理
- **资源**：文件流、数据库连接等用完后必须关闭

### 其他
- 业务逻辑写在 Service 层，Controller 保持薄层
- 使用 `@Transactional` 管理事务，注意事务传播行为
- 敏感词过滤使用 DFA 算法
