-- 为 submit_media 表添加 AI 生成资源信息字段
ALTER TABLE submit_media
    ADD COLUMN generation_resources TEXT DEFAULT NULL
    COMMENT 'AI生成资源信息(JSON格式: positivePrompt/negativePrompt/steps/seed/model等)';
