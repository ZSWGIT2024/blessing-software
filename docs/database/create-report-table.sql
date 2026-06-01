-- 举报记录表
CREATE TABLE report (
    id INT PRIMARY KEY AUTO_INCREMENT,
    reporter_id INT NOT NULL COMMENT '举报人ID',
    target_type VARCHAR(50) NOT NULL COMMENT '举报目标类型：comment / media',
    target_id INT NOT NULL COMMENT '被举报的评论ID或作品ID',
    reason VARCHAR(500) COMMENT '举报原因',
    status VARCHAR(20) DEFAULT 'pending' COMMENT '处理状态：pending-待处理，resolved-已处理，dismissed-已驳回',
    handler_id INT COMMENT '处理人ID（管理员）',
    handle_result VARCHAR(500) COMMENT '处理结果说明',
    handle_time DATETIME COMMENT '处理时间',

    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_reporter (reporter_id),
    INDEX idx_target (target_type, target_id),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time),

    FOREIGN KEY (reporter_id) REFERENCES user(id) ON DELETE CASCADE
) COMMENT='举报记录表';
