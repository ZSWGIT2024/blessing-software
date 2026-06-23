-- 用户社交链接功能：在 user_setting 表中新增字段
ALTER TABLE user_setting
    ADD COLUMN social_links TEXT DEFAULT NULL COMMENT '社交链接(JSON): {douyin, xiaohongshu, bilibili, libai, other}',
    ADD COLUMN social_links_visibility VARCHAR(10) DEFAULT 'public' COMMENT '社交链接可见性: public / friends / private';
