-- ============================================
-- 修复 comment 表外键约束问题
-- 问题：comment_ibfk_1 强制 media_id 必须存在于 user_media 表
-- 但评论也可以针对 submit_media 表的作品，导致外键约束失败
-- 解决方法：删除该外键约束（media_source 字段已用于区分来源）
-- ============================================

-- 查找当前外键名（如果不是 comment_ibfk_1，请先执行以下查询确认）
-- SELECT CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE
-- WHERE TABLE_SCHEMA = 'blessing_software' AND TABLE_NAME = 'comment' AND REFERENCED_TABLE_NAME IS NOT NULL;

ALTER TABLE `comment` DROP FOREIGN KEY `comment_ibfk_1`;
