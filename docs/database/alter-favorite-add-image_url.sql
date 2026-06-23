-- 给 favorite 表添加 image_url 字段
ALTER TABLE favorite ADD COLUMN image_url VARCHAR(500) COMMENT '收藏资源的图片/视频URL（聊天资源收藏使用）' AFTER remark;
