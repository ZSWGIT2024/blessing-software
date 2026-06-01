-- ============================================
-- Blessing Software 数据库扩展表
-- ============================================

-- 用户每日经验/积分统计表（追踪每日各行为奖励次数，用于每日上限校验）
CREATE TABLE IF NOT EXISTS user_daily_action_stats (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL COMMENT '用户ID',
    action_date DATE NOT NULL COMMENT '统计日期',
    action_type VARCHAR(50) NOT NULL COMMENT '行为类型：upload/like_received/comment/daily_login/share/watch_video/complete_profile/invite/vip_purchase',
    exp_count INT DEFAULT 0 COMMENT '当日经验获得次数',
    coin_count INT DEFAULT 0 COMMENT '当日积分获得次数',
    total_exp INT DEFAULT 0 COMMENT '当日总经验',
    total_coin INT DEFAULT 0 COMMENT '当日总积分',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE INDEX idx_user_date_action (user_id, action_date, action_type),
    INDEX idx_action_date (action_date),
    INDEX idx_action_type (action_type)
) COMMENT='用户每日行为统计表';

-- 用户资料完善奖励领取记录表（确保每次仅领取一次）
CREATE TABLE IF NOT EXISTS user_profile_reward (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL COMMENT '用户ID',
    exp_awarded INT DEFAULT 0 COMMENT '发放的经验值',
    coin_awarded INT DEFAULT 0 COMMENT '发放的积分',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE INDEX idx_user_id (user_id),
    FOREIGN KEY (user_id) REFERENCES user(id) ON DELETE CASCADE
) COMMENT='用户资料完善奖励领取记录';

-- 注：视频/图片下载记录已统一使用 coin_transaction 表追踪
-- (business_type='download', media_type='image'/'video', media_source='user_media'/'submit_media')
-- 原 video_download_record 表已废弃，请使用 coin_transaction 表查询下载记录
