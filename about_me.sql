-- about_me 表：打赏记录
CREATE TABLE about_me (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id BIGINT DEFAULT NULL COMMENT '打赏用户ID（关联user表，可为空）',
    username VARCHAR(100) DEFAULT '' COMMENT '打赏用户名（冗余字段）',
    amount DECIMAL(10,2) NOT NULL COMMENT '打赏金额',
    payer_account VARCHAR(255) DEFAULT '' COMMENT '付款方账户名（微信/支付宝昵称）',
    payment_method VARCHAR(50) DEFAULT '' COMMENT '支付方式：wechat/alipay/other',
    message TEXT COMMENT '用户留言',
    status TINYINT DEFAULT 1 COMMENT '状态：0-待确认 1-已确认',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_create_time (create_time),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打赏记录表';
