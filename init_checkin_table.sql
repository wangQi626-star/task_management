-- 创建每日打卡记录表
CREATE TABLE IF NOT EXISTS team_event_daily_checkins (
    id INT AUTO_INCREMENT PRIMARY KEY,
    event_id INT NOT NULL,
    user_id INT NOT NULL,
    checkin_date DATE NOT NULL,
    status INT DEFAULT 0 COMMENT '0: 未完成, 1: 已完成',
    points_awarded INT DEFAULT 0 COMMENT '获得的积分',
    checkin_time DATETIME,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_checkin (event_id, user_id, checkin_date),
    FOREIGN KEY (event_id) REFERENCES team_events (event_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES user (user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;