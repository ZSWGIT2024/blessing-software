-- 1. 给 comment 表新增 media_source 字段，区分用户媒体表
ALTER TABLE comment
    ADD COLUMN media_source VARCHAR(50) DEFAULT 'user_media' COMMENT '媒体来源：user_media / submit_media',
    ADD INDEX idx_media_source (media_source),
    ADD INDEX idx_media_id_source (media_id, media_source);

-- 更新现有数据：根据 media_id 是否在 submit_media 中存在来判断
UPDATE comment c
    LEFT JOIN submit_media sm ON c.media_id = sm.id AND sm.id IS NOT NULL
SET c.media_source = 'submit_media'
WHERE sm.id IS NOT NULL AND c.media_source = 'user_media';
-- 注：此UPDATE可能不够精确，建议先确认数据后再执行
