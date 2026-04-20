/*
 Navicat Premium Data Transfer

 Source Server         : Mysql
 Source Server Type    : MySQL
 Source Server Version : 80044
 Source Host           : localhost:3306
 Source Schema         : task_management_system

 Target Server Type    : MySQL
 Target Server Version : 80044
 File Encoding         : 65001

 Date: 12/04/2026 18:09:32
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for courses
-- ----------------------------
DROP TABLE IF EXISTS `courses`;
CREATE TABLE `courses`  (
  `course_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NULL DEFAULT NULL,
  `course_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `location` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `week` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `start_time` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `end_time` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`course_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 12 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of courses
-- ----------------------------
INSERT INTO `courses` VALUES (1, 4, '高等代数', '一号教学楼', '周三', NULL, NULL, '2025-12-31 15:27:26');
INSERT INTO `courses` VALUES (2, 4, '体育', '操场', '周一', NULL, NULL, '2025-12-31 15:27:54');
INSERT INTO `courses` VALUES (3, 2, '线性代数', '第一阶梯教室', '周四', NULL, NULL, '2025-12-31 21:29:34');
INSERT INTO `courses` VALUES (4, 3, 'C语言', '第一阶梯', '周一', NULL, NULL, '2025-12-31 22:06:55');
INSERT INTO `courses` VALUES (7, 5, '大学英语', '第一阶梯教室', '周一', '1', '4', '2026-01-03 14:32:55');
INSERT INTO `courses` VALUES (8, 5, '大学体育', '操场', '周四', '3', '4', '2026-01-03 14:33:17');
INSERT INTO `courses` VALUES (9, 4, '体育', '第一阶梯', '周一', '5', '6', '2026-01-04 17:14:42');
INSERT INTO `courses` VALUES (11, 2, '体育', '第一阶梯', '周一', '3', '4', '2026-01-04 17:18:07');
INSERT INTO `courses` VALUES (12, 4, '高数', '第一阶梯', '周三', '4', '6', '2026-01-04 17:21:59');

-- ----------------------------
-- Table structure for event_checkins
-- ----------------------------
DROP TABLE IF EXISTS `event_checkins`;
CREATE TABLE `event_checkins`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `checkin_date` date NULL DEFAULT NULL,
  `create_time` datetime(6) NULL DEFAULT NULL,
  `event_id` bigint NULL DEFAULT NULL,
  `user_id` bigint NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `UKrt5k94s8aogile15i3ihlf8ft`(`event_id` ASC, `user_id` ASC, `checkin_date` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of event_checkins
-- ----------------------------

-- ----------------------------
-- Table structure for notes
-- ----------------------------
DROP TABLE IF EXISTS `notes`;
CREATE TABLE `notes`  (
  `note_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `content` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `is_public` int NULL DEFAULT NULL,
  `status` int NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `clicks` int NULL DEFAULT 0,
  `privacy_level` int NULL DEFAULT 0 COMMENT '0:公开, 1:私密',
  PRIMARY KEY (`note_id`) USING BTREE,
  INDEX `user_id`(`user_id` ASC) USING BTREE,
  CONSTRAINT `notes_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of notes
-- ----------------------------
INSERT INTO `notes` VALUES (1, 4, '机器学习笔记', '机器学习致力于研究如何通过计算的手段，利用经验来改善系统自身的性能，从而在计算机上从数据中产生“模型”，用于对新的情况给出判断', NULL, NULL, '2025-12-31 15:08:54', '2025-12-31 22:56:12', 1, 0);
INSERT INTO `notes` VALUES (3, 4, '我的笔记', '123123', NULL, NULL, '2026-01-02 01:51:46', '2026-01-02 01:51:46', 0, 0);
INSERT INTO `notes` VALUES (4, 5, '关于我是个天才', '123123', NULL, NULL, '2026-01-03 14:33:38', '2026-01-03 14:33:38', 0, 0);
INSERT INTO `notes` VALUES (6, 2, '我是团长', '123123', NULL, NULL, '2026-01-04 17:17:21', '2026-01-04 17:17:21', 0, 0);
INSERT INTO `notes` VALUES (7, 4, '我是笔记', '123123', NULL, NULL, '2026-01-04 17:22:12', '2026-01-04 17:22:11', 0, 0);

-- ----------------------------
-- Table structure for notifications
-- ----------------------------
DROP TABLE IF EXISTS `notifications`;
CREATE TABLE `notifications`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL,
  `type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'SYSTEM',
  `target_id` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of notifications
-- ----------------------------

-- ----------------------------
-- Table structure for reports
-- ----------------------------
DROP TABLE IF EXISTS `reports`;
CREATE TABLE `reports`  (
  `report_id` bigint NOT NULL AUTO_INCREMENT,
  `reporter_id` bigint NOT NULL COMMENT '举报人ID',
  `target_type` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'NOTE',
  `target_id` bigint NOT NULL COMMENT '被举报目标的ID',
  `reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `status` int NULL DEFAULT 0 COMMENT '0:待处理, 1:已处理, 2:已驳回',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `note_id` bigint NOT NULL COMMENT '被举报笔记ID',
  PRIMARY KEY (`report_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of reports
-- ----------------------------
INSERT INTO `reports` VALUES (1, 4, 'NOTE', 2, '有问题', 0, '2026-01-02 02:03:13', 2);
INSERT INTO `reports` VALUES (2, 4, 'NOTE', 2, '有大问题', 1, '2026-01-02 02:11:27', 2);
INSERT INTO `reports` VALUES (3, 2, 'NOTE', 1, '内容太少', 0, '2026-01-02 02:31:35', 1);
INSERT INTO `reports` VALUES (4, 4, 'NOTE', 2, '里面有问题', 0, '2026-01-03 13:49:06', 2);
INSERT INTO `reports` VALUES (5, 5, 'NOTE', 2, '有错误', 0, '2026-01-03 14:20:26', 2);

-- ----------------------------
-- Table structure for sys_notices
-- ----------------------------
DROP TABLE IF EXISTS `sys_notices`;
CREATE TABLE `sys_notices`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '公告标题',
  `content` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `admin_id` bigint NOT NULL COMMENT '发布者管理员ID',
  `team_id` int NULL DEFAULT NULL COMMENT '所属团队，NULL 表示全局公告',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_notice_team`(`team_id` ASC) USING BTREE,
  CONSTRAINT `fk_notice_team` FOREIGN KEY (`team_id`) REFERENCES `teams` (`team_id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 8002 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_notices
-- ----------------------------
INSERT INTO `sys_notices` VALUES (1, '这个是一个很重要的公告', '公告公告', 1, NULL, '2026-01-01 23:01:35');
INSERT INTO `sys_notices` VALUES (2, '这是一个公告', '这是一个很重要的公告', 1, NULL, '2026-01-03 15:37:58');
INSERT INTO `sys_notices` VALUES (3, '这是一个很重要的公告', '123123', 1, NULL, '2026-01-04 17:23:56');
INSERT INTO `sys_notices` VALUES (8001, '任务提醒', '请尽快完成团队任务：团队挑战-算法题，截止今日22:00', 2003, NULL, '2026-01-07 16:01:40');

-- ----------------------------
-- Table structure for tags
-- ----------------------------
DROP TABLE IF EXISTS `tags`;
CREATE TABLE `tags`  (
  `tag_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `tag_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`tag_id`) USING BTREE,
  UNIQUE INDEX `user_id`(`user_id` ASC, `tag_name` ASC) USING BTREE,
  CONSTRAINT `tags_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of tags
-- ----------------------------

-- ----------------------------
-- Table structure for task_tags
-- ----------------------------
DROP TABLE IF EXISTS `task_tags`;
CREATE TABLE `task_tags`  (
  `task_id` int NOT NULL,
  `tag_id` int NOT NULL,
  PRIMARY KEY (`task_id`, `tag_id`) USING BTREE,
  INDEX `tag_id`(`tag_id` ASC) USING BTREE,
  CONSTRAINT `task_tags_ibfk_1` FOREIGN KEY (`task_id`) REFERENCES `tasks` (`task_id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `task_tags_ibfk_2` FOREIGN KEY (`tag_id`) REFERENCES `tags` (`tag_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of task_tags
-- ----------------------------

-- ----------------------------
-- Table structure for tasks
-- ----------------------------
DROP TABLE IF EXISTS `tasks`;
CREATE TABLE `tasks`  (
  `task_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `team_id` bigint NULL DEFAULT NULL,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `priority` int NOT NULL DEFAULT 3,
  `start_time` datetime NULL DEFAULT NULL,
  `end_time` datetime NULL DEFAULT NULL,
  `status` int NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `tag` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '其它',
  `remind_minutes_before` int NULL DEFAULT NULL,
  `repeat_rule` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `repeat_type` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `last_completed_date` date NULL DEFAULT NULL,
  `last_completed_time` time NULL DEFAULT NULL,
  PRIMARY KEY (`task_id`) USING BTREE,
  INDEX `user_id`(`user_id` ASC) USING BTREE,
  CONSTRAINT `tasks_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 5009 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of tasks
-- ----------------------------
INSERT INTO `tasks` VALUES (1, 3, NULL, '完成开题报告', '查阅Vue相关文献并撰写报告', 1, '2025-12-31 02:08:37', '2026-01-07 02:08:37', 1, '2025-12-31 02:08:37', '2025-12-31 22:25:00', '其它', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (2, 3, NULL, '配置前端环境', '安装Node.js和Vite', 2, '2025-12-31 02:08:37', '2026-01-02 02:08:37', 0, '2025-12-31 02:08:37', '2025-12-31 22:25:00', '其它', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (3, 3, 1, '团队周报提交', '汇报本周代码进度', 3, '2025-12-31 02:08:37', '2026-01-01 02:08:37', 0, '2025-12-31 02:08:37', '2025-12-31 22:25:00', '其它', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (4, 1, NULL, '测试任务', NULL, 3, NULL, NULL, 0, '2025-12-31 03:23:27', '2025-12-31 22:25:00', '其它', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (5, 4, NULL, '123', '123', 3, '2025-12-03 00:00:00', '2025-12-11 00:00:00', 2, '2025-12-31 03:30:27', '2025-12-31 22:25:00', '其它', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (6, 4, NULL, '学习数学', '高等代数', 2, '2025-12-12 00:00:00', '2025-12-27 00:00:00', 2, '2025-12-31 15:10:44', '2026-01-04 17:08:41', '其它', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (8, 4, NULL, '出去旅游', '和朋友', 2, '2025-12-24 00:00:00', '2025-12-30 00:00:00', 2, '2025-12-31 15:11:59', '2026-01-04 17:21:29', '其它', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (9, 4, NULL, '机器学习', NULL, 2, '2026-04-12 00:00:00', '2026-04-30 00:00:00', 2, '2025-12-31 15:58:22', '2026-04-12 16:43:16', '学习', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (10, 4, NULL, '机器学习', NULL, 2, '2025-12-09 00:00:00', '2025-12-17 00:00:00', 1, '2025-12-31 16:01:35', '2026-01-07 15:08:09', '学习', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (11, 2, NULL, '学习概率论', NULL, 2, '2025-12-10 00:00:00', '2025-12-17 00:00:00', 2, '2025-12-31 21:30:01', '2026-01-04 17:18:14', '学习', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (12, 4, NULL, '上厕所', NULL, 1, '2025-12-31 00:00:00', '2026-01-01 00:00:00', 1, '2025-12-31 21:46:40', '2026-01-07 15:08:08', '学习', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (13, 4, NULL, '学习', NULL, 3, '2025-12-31 00:00:00', '2026-01-07 00:00:00', 2, '2025-12-31 21:52:54', '2026-01-04 17:04:01', '学习', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (14, 4, NULL, 'C语言', NULL, 2, '2025-12-12 00:00:00', '2026-01-06 00:00:00', 1, '2025-12-31 22:04:20', '2026-01-07 15:16:59', '学习', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (16, 2, NULL, '一个月考上研究生', '全部学完', 2, NULL, '2026-01-09 00:00:00', 0, '2026-01-01 22:28:24', '2026-01-01 22:28:24', '团队挑战', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (17, 2, NULL, '一个月学习一本书', '123123', 2, NULL, '2026-01-16 00:00:00', 0, '2026-01-02 00:11:41', '2026-01-02 00:11:41', '团队挑战', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (18, 5, NULL, '学习英语', NULL, 1, '2026-01-03 00:00:00', '2026-01-09 00:00:00', 0, '2026-01-03 14:30:10', '2026-01-03 14:30:10', '学习', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (19, 5, NULL, '我要赚钱', NULL, 3, '2026-01-08 00:00:00', '2026-01-17 00:00:00', 0, '2026-01-03 14:32:36', '2026-01-03 14:32:36', '工作', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (22, 2, NULL, '学习一本大书', '123123', 2, NULL, '2026-01-22 00:00:00', 0, '2026-01-04 17:22:55', '2026-01-04 17:22:55', '团队挑战', NULL, NULL, NULL, NULL, NULL);
INSERT INTO `tasks` VALUES (23, 4, NULL, '王者荣耀', NULL, 1, '2026-01-07 00:00:00', '2026-02-27 00:00:00', 2, '2026-01-07 15:51:05', '2026-04-12 16:18:19', '玩游戏', 60, 'weekend', 'weekend', NULL, NULL);
INSERT INTO `tasks` VALUES (5001, 2001, NULL, '每日英语打卡', '30分钟阅读', 2, '2026-01-07 17:02:36', '2026-01-07 18:02:36', 0, '2026-01-07 16:02:36', '2026-04-12 16:18:19', '学习', 30, 'daily', 'daily', NULL, NULL);
INSERT INTO `tasks` VALUES (5002, 2001, NULL, '周末跑步', '5km', 1, '2026-01-09 16:02:36', '2026-01-09 17:02:36', 0, '2026-01-07 16:02:36', '2026-04-12 16:18:19', '健康', 60, 'weekend', 'weekend', NULL, NULL);
INSERT INTO `tasks` VALUES (5003, 2001, NULL, '已过期但未完成任务', '应显示未完成', 3, '2026-01-05 16:02:36', '2026-01-06 16:02:36', 0, '2026-01-07 16:02:36', '2026-04-12 16:18:19', '学习', 15, 'once', 'once', NULL, NULL);
INSERT INTO `tasks` VALUES (5004, 2001, NULL, '已完成任务示例', '测试完成状态', 1, '2026-01-06 16:02:36', '2026-01-06 18:02:36', 2, '2026-01-07 16:02:36', '2026-04-12 16:18:19', '学习', 30, 'once', 'once', NULL, NULL);
INSERT INTO `tasks` VALUES (5005, 2003, 3001, '团队挑战-算法题', '每日1题', 3, '2026-01-07 19:02:36', '2026-01-07 20:02:36', 1, '2026-01-07 16:02:36', '2026-04-12 16:18:19', '团队挑战', 20, 'daily', 'daily', NULL, NULL);
INSERT INTO `tasks` VALUES (5006, 2002, 3001, '团队任务-代码评审', '组内互审', 2, '2026-01-08 16:02:36', '2026-01-08 18:02:36', 0, '2026-01-07 16:02:36', '2026-04-12 16:18:19', '工作', 45, 'weekday', 'weekday', NULL, NULL);
INSERT INTO `tasks` VALUES (5007, 4, NULL, '学数学', NULL, 1, '2026-01-09 09:09:00', '2026-01-10 18:18:01', 1, '2026-01-09 09:38:36', '2026-04-12 16:18:19', '学习', 60, 'once', 'once', NULL, NULL);
INSERT INTO `tasks` VALUES (5008, 2, 1, '一月读一本书', '加油', 2, NULL, '2026-01-15 00:00:00', 0, '2026-01-09 21:28:07', '2026-04-12 16:18:19', '团队挑战', 60, 'once', 'once', NULL, NULL);
INSERT INTO `tasks` VALUES (5010, 4, NULL, '学前端', NULL, 1, '2026-04-12 00:00:00', '2026-04-30 00:00:00', 0, '2026-04-12 16:31:07', '2026-04-12 16:31:07', '学习', 60, 'weekday', 'weekday', NULL, NULL);
INSERT INTO `tasks` VALUES (5012, 4, NULL, '出去游玩', NULL, 1, '2026-04-12 00:00:00', NULL, 2, '2026-04-12 16:42:55', '2026-04-12 16:43:22', '旅游', 60, 'weekend', 'weekend', '2026-04-12', '16:43:22');

-- ----------------------------
-- Table structure for team_activities
-- ----------------------------
DROP TABLE IF EXISTS `team_activities`;
CREATE TABLE `team_activities`  (
  `activity_id` bigint NOT NULL AUTO_INCREMENT,
  `team_id` bigint NOT NULL,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL,
  `score` int NULL DEFAULT 0,
  `status` int NULL DEFAULT 0,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`activity_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of team_activities
-- ----------------------------

-- ----------------------------
-- Table structure for team_challenges
-- ----------------------------
DROP TABLE IF EXISTS `team_challenges`;
CREATE TABLE `team_challenges`  (
  `challenge_id` bigint NOT NULL AUTO_INCREMENT,
  `team_id` bigint NOT NULL,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `target` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `end_time` datetime NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`challenge_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of team_challenges
-- ----------------------------

-- ----------------------------
-- Table structure for team_event_applicants
-- ----------------------------
DROP TABLE IF EXISTS `team_event_applicants`;
CREATE TABLE `team_event_applicants`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `event_id` bigint NOT NULL,
  `user_id` int NOT NULL,
  `status` int NULL DEFAULT NULL,
  `points` int NULL DEFAULT 0 COMMENT '该活动实际获得积分/成绩',
  `apply_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `finish_time` datetime NULL DEFAULT NULL,
  `last_complete_time` datetime(6) NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_app_event`(`event_id` ASC) USING BTREE,
  INDEX `idx_app_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_app_event` FOREIGN KEY (`event_id`) REFERENCES `team_events` (`event_id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_app_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 7005 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of team_event_applicants
-- ----------------------------
INSERT INTO `team_event_applicants` VALUES (1, 2, 4, 3, 3, '2026-01-03 23:54:00', '2026-01-07 20:07:01', NULL);
INSERT INTO `team_event_applicants` VALUES (7001, 6001, 2001, 3, 25, '2026-01-07 16:02:36', '2026-01-07 16:02:36', NULL);
INSERT INTO `team_event_applicants` VALUES (7002, 6001, 2002, 1, 12, '2026-01-07 16:02:36', NULL, NULL);
INSERT INTO `team_event_applicants` VALUES (7003, 6001, 2003, 3, 30, '2026-01-07 16:02:36', '2026-01-07 16:02:36', NULL);
INSERT INTO `team_event_applicants` VALUES (7004, 3, 4, 0, NULL, '2026-01-07 20:30:19', NULL, NULL);
INSERT INTO `team_event_applicants` VALUES (7005, 6002, 4, 0, NULL, '2026-04-12 16:53:44', NULL, NULL);
INSERT INTO `team_event_applicants` VALUES (7006, 6003, 4, 0, NULL, '2026-04-12 16:57:13', NULL, NULL);
INSERT INTO `team_event_applicants` VALUES (7007, 6003, 2, 0, NULL, '2026-04-12 17:05:54', NULL, NULL);

-- ----------------------------
-- Table structure for team_event_daily_checkins
-- ----------------------------
DROP TABLE IF EXISTS `team_event_daily_checkins`;
CREATE TABLE `team_event_daily_checkins`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `checkin_date` date NULL DEFAULT NULL,
  `checkin_time` datetime(6) NULL DEFAULT NULL,
  `create_time` datetime(6) NULL DEFAULT NULL,
  `event_id` int NULL DEFAULT NULL,
  `points_awarded` int NULL DEFAULT NULL,
  `status` int NULL DEFAULT NULL,
  `user_id` int NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `UK7xvctdrydcmkruj38ouwggxjp`(`event_id` ASC, `user_id` ASC, `checkin_date` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of team_event_daily_checkins
-- ----------------------------

-- ----------------------------
-- Table structure for team_events
-- ----------------------------
DROP TABLE IF EXISTS `team_events`;
CREATE TABLE `team_events`  (
  `event_id` bigint NOT NULL AUTO_INCREMENT,
  `team_id` int NOT NULL,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `status` int NULL DEFAULT NULL,
  `points` int NULL DEFAULT 0 COMMENT '完成后奖励积分',
  `creator_id` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`event_id`) USING BTREE,
  INDEX `idx_event_team`(`team_id` ASC) USING BTREE,
  INDEX `idx_event_status`(`status` ASC) USING BTREE,
  CONSTRAINT `fk_event_team` FOREIGN KEY (`team_id`) REFERENCES `teams` (`team_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 6002 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of team_events
-- ----------------------------
INSERT INTO `team_events` VALUES (2, 1, '学习VUE', '好好学习', '2026-01-03 00:00:00', '2026-01-13 00:00:00', 0, 3, 2, '2026-01-03 23:52:03', '2026-01-03 23:52:03');
INSERT INTO `team_events` VALUES (3, 1, '学习JAVA', '123123', '2026-01-06 00:00:00', '2026-01-13 00:00:00', 0, 5, 2, '2026-01-04 17:23:19', '2026-01-04 17:23:19');
INSERT INTO `team_events` VALUES (6001, 3001, '寒假学习营', '刷题积分赛', '2026-01-06 16:02:36', '2026-01-09 16:02:36', 1, 10, 2003, '2026-01-07 16:02:36', '2026-01-07 16:02:36');
INSERT INTO `team_events` VALUES (6002, 6, '学习前端', '学习前端所有技能', '2026-04-12 00:00:00', '2026-04-30 00:00:00', 3, 7, 2, '2026-04-12 16:49:20', '2026-04-12 16:54:38');
INSERT INTO `team_events` VALUES (6003, 1, '写毕业设计', '毕业设计论文还有项目', '2026-04-08 00:00:00', '2026-04-29 00:00:00', 1, 6, 2, '2026-04-12 16:56:40', '2026-04-12 16:56:45');

-- ----------------------------
-- Table structure for team_members
-- ----------------------------
DROP TABLE IF EXISTS `team_members`;
CREATE TABLE `team_members`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `team_id` bigint NULL DEFAULT NULL,
  `user_id` int NOT NULL,
  `join_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `status` int NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_team_id`(`team_id` ASC) USING BTREE,
  CONSTRAINT `team_members_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 4010 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of team_members
-- ----------------------------
INSERT INTO `team_members` VALUES (1, 1, 2, '2025-12-31 02:08:37', 1);
INSERT INTO `team_members` VALUES (2, 1, 3, '2025-12-31 02:08:37', 1);
INSERT INTO `team_members` VALUES (5, 4, 2, '2025-12-31 21:28:16', 1);
INSERT INTO `team_members` VALUES (6, 5, 2, '2026-01-01 23:53:40', 1);
INSERT INTO `team_members` VALUES (12, 6, 2, '2026-01-02 00:14:43', 1);
INSERT INTO `team_members` VALUES (13, 10, 2, '2026-01-02 02:57:27', 1);
INSERT INTO `team_members` VALUES (14, 1, 5, '2026-01-03 23:53:16', 1);
INSERT INTO `team_members` VALUES (15, 1, 5, '2026-01-03 14:59:09', 2);
INSERT INTO `team_members` VALUES (17, 10, 5, '2026-01-03 15:19:36', 1);
INSERT INTO `team_members` VALUES (18, 6, 4, '2026-01-04 17:03:02', 1);
INSERT INTO `team_members` VALUES (19, 10, 4, '2026-01-04 17:15:13', 1);
INSERT INTO `team_members` VALUES (21, 1, 4, '2026-01-04 17:22:16', 1);
INSERT INTO `team_members` VALUES (4001, 3001, 2003, '2026-01-07 16:02:36', 1);
INSERT INTO `team_members` VALUES (4002, 3001, 2001, '2026-01-07 16:02:36', 1);
INSERT INTO `team_members` VALUES (4003, 3001, 2002, '2026-01-07 16:02:36', 1);
INSERT INTO `team_members` VALUES (4004, 1, 6, '2026-01-07 16:04:22', 1);
INSERT INTO `team_members` VALUES (4005, 6, 6, '2026-01-07 16:04:23', 2);
INSERT INTO `team_members` VALUES (4006, 10, 6, '2026-01-07 16:04:23', 0);
INSERT INTO `team_members` VALUES (4007, 3001, 6, '2026-01-07 16:04:24', 0);
INSERT INTO `team_members` VALUES (4008, 3001, 4, '2026-01-07 16:05:11', 0);
INSERT INTO `team_members` VALUES (4009, 3001, 2, '2026-01-07 16:06:13', 0);

-- ----------------------------
-- Table structure for teams
-- ----------------------------
DROP TABLE IF EXISTS `teams`;
CREATE TABLE `teams`  (
  `team_id` int NOT NULL AUTO_INCREMENT,
  `team_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `creator_id` int NOT NULL,
  `approval_status` int NULL DEFAULT NULL,
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`team_id`) USING BTREE,
  UNIQUE INDEX `team_name`(`team_name` ASC) USING BTREE,
  INDEX `creator_id`(`creator_id` ASC) USING BTREE,
  CONSTRAINT `teams_ibfk_1` FOREIGN KEY (`creator_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 3002 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of teams
-- ----------------------------
INSERT INTO `teams` VALUES (1, '毕业设计开发小组', 2, 1, '基于Vue的事务管理系统研发团队', '2025-12-31 02:08:37', '2025-12-31 02:08:37');
INSERT INTO `teams` VALUES (6, '期末考试', 2, 1, '123123', '2026-01-02 00:14:43', '2026-01-03 15:18:57');
INSERT INTO `teams` VALUES (10, '复习数学', 2, 1, '123123', '2026-01-02 02:57:27', '2026-01-03 15:19:11');
INSERT INTO `teams` VALUES (3001, '学习小队', 2003, 1, NULL, '2026-01-07 16:02:36', '2026-01-07 16:02:36');

-- ----------------------------
-- Table structure for users
-- ----------------------------
DROP TABLE IF EXISTS `users`;
CREATE TABLE `users`  (
  `user_id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `role` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `nickname` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '',
  `privacy_level` int NULL DEFAULT NULL,
  `status` int NULL DEFAULT NULL,
  `points` int NULL DEFAULT 0 COMMENT '累积积分',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`) USING BTREE,
  UNIQUE INDEX `username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2004 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of users
-- ----------------------------
INSERT INTO `users` VALUES (1, 'admin', '123456', 'ADMIN', '系统管理员', '', 1, 1, 0, '2025-12-31 02:08:37', '2025-12-31 02:08:37');
INSERT INTO `users` VALUES (2, 'leader', '123456', 'TEAM_LEADER', '团队组长', '', NULL, 1, 0, '2025-12-31 02:08:37', '2026-01-04 09:28:23');
INSERT INTO `users` VALUES (3, 'user01', '123456', 'USER', '普通同学', '', NULL, 1, 0, '2025-12-31 02:08:37', '2025-12-31 02:08:37');
INSERT INTO `users` VALUES (4, 'bzy', '123456', 'USER', '柏哥', 'cd41bb32-c44a-441d-a8af-7231da049bf9_2022-07-07.png', NULL, 1, 3, '2025-12-31 03:11:30', '2025-12-31 03:11:30');
INSERT INTO `users` VALUES (5, 'bzyy', '123456', 'USER', '宇哥', NULL, NULL, 1, 0, '2026-01-03 14:15:06', '2026-01-03 14:15:06');
INSERT INTO `users` VALUES (6, 'bz', '123456', 'USER', '阿宇', NULL, NULL, 1, NULL, '2026-01-04 17:24:18', '2026-01-04 17:24:18');
INSERT INTO `users` VALUES (2001, 'alice', NULL, 'USER', 'Alice', '', NULL, NULL, 35, '2026-01-07 16:02:36', '2026-01-07 16:02:36');
INSERT INTO `users` VALUES (2002, 'bob', NULL, 'USER', 'Bob', '', NULL, NULL, 12, '2026-01-07 16:02:36', '2026-01-07 16:02:36');
INSERT INTO `users` VALUES (2003, 'carol', NULL, 'TEAM_LEADER', 'Carol', '', NULL, NULL, 80, '2026-01-07 16:02:36', '2026-01-07 16:02:36');

SET FOREIGN_KEY_CHECKS = 1;
