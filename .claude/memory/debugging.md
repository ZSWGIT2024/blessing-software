---
name: Common bugs & mistakes
description: Records of bugs and mistakes to avoid during code generation
type: reference
---

# Common Bugs & Mistakes

## Backend
- N+1 query issues in MyBatis关联查询 — 务必使用 JOIN 或 batch 查询
- 缓存未设置过期时间导致内存溢出 — 所有 Redis 缓存必须设置 TTL
- `ThreadLocal` 未清理导致内存泄漏 — 请求结束后在拦截器中调用 `remove()`
- 事务边界过大导致锁竞争 — `@Transactional` 只包裹必要操作
- 文件上传未校验类型/大小 — 必须在 UploadProperties 中配置限制

## Frontend
- 组件卸载后异步回调更新状态 — 使用 `onUnmounted` 清理或标志位判断
- WebSocket 重连未做指数退避 — 重连间隔应递增，避免服务器压力
- 路由离开未释放资源 — `onBeforeRouteLeave` 中清理定时器和 WebSocket
- 响应式丢失 — 注意 `reactive` 解构后失去响应性，使用 `toRefs`
