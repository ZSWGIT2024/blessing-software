-- 给 coin_transaction 表新增媒体追踪字段
ALTER TABLE coin_transaction
    ADD COLUMN media_id INT COMMENT '媒体ID',
    ADD COLUMN media_source VARCHAR(50) COMMENT '媒体来源表：user_media / submit_media',
    ADD COLUMN media_type VARCHAR(20) COMMENT '媒体类型：image / video';
