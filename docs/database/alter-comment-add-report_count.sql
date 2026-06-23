-- 向 comment 表添加 report_count 列（评论被举报次数统计）
ALTER TABLE comment
    ADD COLUMN report_count INT DEFAULT 0 COMMENT '被举报次数';
