-- ============================================================================
-- 个人健康运动管理平台 —— 数据库脚本
-- 数据库：health    MySQL 8.0    字符集：utf8mb4 / utf8mb4_general_ci
--
-- 表清单：
--   user           用户表
--   body_info      身体信息表
--   sport_category 运动项目表（含初始化数据）
--   sport_goal     运动目标表
--   sport_record   运动记录表
--   ai_analysis    AI 分析记录表
--
-- 说明：
--   1. 本脚本按实际运行的 health 库反向导出整理，字段类型、长度、可空性、
--      默认值、注释、索引均与线上库一致。
--   2. 已去掉 Hibernate 自动生成的重复唯一索引
--      （原库 user、sport_category 上各有两条内容相同的唯一索引）。
--   3. 已去掉 AUTO_INCREMENT 起始值，保证空库安装时从 1 开始自增。
--
-- 警告：脚本会先 DROP 同名表再重建，请先在空库或开发环境执行，或提前备份数据。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `health`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE `health`;

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. 用户表
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`         bigint       NOT NULL AUTO_INCREMENT,
  `username`   varchar(50)  NOT NULL COMMENT '用户名',
  `password`   varchar(255) NOT NULL COMMENT '密码(MD5/BCrypt存储)',
  `nickname`   varchar(255) DEFAULT NULL,
  `gender`     varchar(255) DEFAULT NULL,
  `birthday`   date         DEFAULT NULL COMMENT '出生日期',
  `phone`      varchar(255) DEFAULT NULL,
  `email`      varchar(255) DEFAULT NULL,
  `avatar`     varchar(255) DEFAULT NULL COMMENT '头像地址',
  `role`       varchar(20)  NOT NULL DEFAULT 'USER' COMMENT '角色:USER/ADMIN',
  `created_at` datetime     DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '用户表';

-- ----------------------------------------------------------------------------
-- 2. 身体信息表
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `body_info`;
CREATE TABLE `body_info` (
  `id`           bigint       NOT NULL AUTO_INCREMENT,
  `user_id`      bigint       NOT NULL COMMENT '用户id',
  `height`       decimal(38,2) DEFAULT NULL,
  `weight`       decimal(38,2) DEFAULT NULL,
  `bmi`          decimal(38,2) DEFAULT NULL,
  `bmi_category` varchar(20)  DEFAULT NULL COMMENT 'BMI分类',
  `record_date`  date         NOT NULL COMMENT '记录日期',
  `note`         varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at`   datetime     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_body_user_date` (`user_id`, `record_date`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '身体信息表';

-- ----------------------------------------------------------------------------
-- 3. 运动项目表
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `sport_category`;
CREATE TABLE `sport_category` (
  `id`             bigint      NOT NULL AUTO_INCREMENT,
  `name`           varchar(50) NOT NULL COMMENT '项目名称',
  `unit`           varchar(20) DEFAULT NULL COMMENT '计量单位:次/小时/公里',
  `calorie_per_hr` int         DEFAULT '0' COMMENT '每小时消耗热量(kcal)参考值',
  `icon`           varchar(50) DEFAULT NULL COMMENT '图标标识',
  `sort_order`     int         DEFAULT '0' COMMENT '排序',
  `created_at`     datetime    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '运动项目表';

-- 运动项目初始化数据
INSERT INTO `sport_category` (`id`, `name`, `unit`, `calorie_per_hr`, `icon`, `sort_order`) VALUES
  (1,  '跑步',        '公里', 600, 'run',        1),
  (2,  '快走',        '公里', 300, 'walk',       2),
  (3,  '骑行',        '公里', 400, 'ride',       3),
  (4,  '游泳',        '次',   500, 'swim',       4),
  (5,  '健身/力量训练', '次',  300, 'gym',        5),
  (6,  '篮球',        '次',   500, 'basketball', 6),
  (7,  '羽毛球',      '次',   400, 'badminton',  7),
  (8,  '跳绳',        '次',   500, 'jump',       8),
  (9,  '瑜伽',        '次',   200, 'yoga',       9),
  (10, '其他',        '次',   300, 'other',      99);

-- ----------------------------------------------------------------------------
-- 4. 运动目标表
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `sport_goal`;
CREATE TABLE `sport_goal` (
  `id`             bigint        NOT NULL AUTO_INCREMENT,
  `user_id`        bigint        NOT NULL COMMENT '用户id',
  `goal_type`      varchar(30)   NOT NULL COMMENT '目标类型:次数/时长MIN/热量KCAL',
  `target_value`   decimal(38,2) NOT NULL,
  `achieved_value` decimal(38,2) DEFAULT NULL,
  `period_start`   date          NOT NULL COMMENT '目标周期开始',
  `period_end`     date          NOT NULL COMMENT '目标周期结束',
  `status`         varchar(20)   DEFAULT '进行中' COMMENT '状态:进行中/已完成/已过期',
  `created_at`     datetime      DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_goal_user` (`user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '运动目标表';

-- ----------------------------------------------------------------------------
-- 5. 运动记录表
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `sport_record`;
CREATE TABLE `sport_record` (
  `id`           bigint        NOT NULL AUTO_INCREMENT,
  `user_id`      bigint        NOT NULL COMMENT '用户id',
  `category_id`  bigint        DEFAULT NULL COMMENT '运动项目id',
  `sport_name`   varchar(50)   NOT NULL COMMENT '运动名称',
  `duration_min` int           DEFAULT '0' COMMENT '运动时长(分钟)',
  `distance_km`  decimal(38,2) DEFAULT NULL,
  `calories`     decimal(38,2) DEFAULT NULL,
  `record_date`  date          NOT NULL COMMENT '运动日期',
  `note`         varchar(255)  DEFAULT NULL COMMENT '备注',
  `created_at`   datetime      DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_record_user_date` (`user_id`, `record_date`),
  KEY `idx_record_category` (`category_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '运动记录表';

-- ----------------------------------------------------------------------------
-- 6. AI 分析记录表
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `ai_analysis`;
CREATE TABLE `ai_analysis` (
  `id`            bigint      NOT NULL AUTO_INCREMENT,
  `user_id`       bigint      NOT NULL COMMENT '用户id',
  `analysis_type` varchar(30) DEFAULT NULL COMMENT '类型:总结/建议/分析/对话',
  `question`      varchar(500) DEFAULT NULL COMMENT '用户提问(仅对话类型有值)',
  `content`       text COMMENT 'AI生成内容',
  `source`        varchar(20) DEFAULT 'ai' COMMENT '来源:ai/本地降级',
  `created_at`    datetime    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_analysis_user` (`user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = 'AI分析记录表';