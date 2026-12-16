-- ============================================================================
-- 摄影工作室预约管理系统 · 建表脚本
-- 对应 PRD V1.1 第 8 章（数据库设计）
--
-- 说明：
--   1. 全部使用 InnoDB + utf8mb4 / utf8mb4_0900_ai_ci（MySQL 8.0+）。
--   2. 按 PRD 8.3「外键关系在应用层维护」，本脚本不建立任何 FOREIGN KEY。
--   3. 本脚本会先删除同名表再重建，重复执行是幂等的，但会清空已有数据。
--      已有真实数据时请改用 scripts/db-migrate.ps1 导出后再导入。
--
-- 用法：mysql --default-character-set=utf8mb4 -u <user> -p photo_studio < schema.sql
-- ============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `notification`;
DROP TABLE IF EXISTS `communication_note`;
DROP TABLE IF EXISTS `customer_profile`;
DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `order_status_log`;
DROP TABLE IF EXISTS `booking_order`;
DROP TABLE IF EXISTS `schedule_slot`;
DROP TABLE IF EXISTS `sample_photo`;
DROP TABLE IF EXISTS `photo_package`;
DROP TABLE IF EXISTS `package_category`;
DROP TABLE IF EXISTS `photographer`;
DROP TABLE IF EXISTS `banner`;
DROP TABLE IF EXISTS `sys_config`;
DROP TABLE IF EXISTS `sys_user`;

-- ---------------------------------------------------------------------------
-- 表8-2 sys_user 用户
-- ---------------------------------------------------------------------------
CREATE TABLE `sys_user` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`        VARCHAR(32)  NOT NULL COMMENT '登录账号，唯一；客户即手机号',
  `password`        VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
  `phone`           VARCHAR(11)  DEFAULT NULL COMMENT '手机号',
  `nickname`        VARCHAR(32)  DEFAULT NULL COMMENT '昵称',
  `avatar`          VARCHAR(255) DEFAULT NULL COMMENT '头像路径',
  `role`            VARCHAR(16)  NOT NULL DEFAULT 'CUSTOMER' COMMENT 'CUSTOMER / ADMIN',
  `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 / 0 禁用',
  `token_version`   INT          NOT NULL DEFAULT 0 COMMENT '改密或禁用时 +1，使旧 Token 失效',
  `last_login_time` DATETIME     DEFAULT NULL COMMENT '最近登录时间',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_user_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户（客户与管理员）';

-- ---------------------------------------------------------------------------
-- 表8-3 photographer 摄影师
-- ---------------------------------------------------------------------------
CREATE TABLE `photographer` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(20)  NOT NULL COMMENT '姓名',
  `avatar`      VARCHAR(255) DEFAULT NULL COMMENT '头像路径',
  `title`       VARCHAR(20)  DEFAULT NULL COMMENT '头衔，如首席摄影师',
  `specialty`   VARCHAR(100) DEFAULT NULL COMMENT '擅长类型，套餐类型 id，逗号分隔',
  `years`       INT          DEFAULT NULL COMMENT '从业年限',
  `intro`       VARCHAR(500) DEFAULT NULL COMMENT '简介',
  `sort`        INT          NOT NULL DEFAULT 100 COMMENT '排序，越小越靠前',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_photographer_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='摄影师';

-- ---------------------------------------------------------------------------
-- 表8-4 package_category 套餐类型
-- ---------------------------------------------------------------------------
CREATE TABLE `package_category` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(20)  NOT NULL COMMENT '类型名称，唯一',
  `icon`        VARCHAR(255) DEFAULT NULL COMMENT '图标或封面，可选',
  `sort`        INT          NOT NULL DEFAULT 100 COMMENT '排序，越小越靠前',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`),
  KEY `idx_category_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='套餐类型';

-- ---------------------------------------------------------------------------
-- 表8-5 photo_package 套餐
-- 说明：表5-5 要求「同一类型下不可重名」，因存在逻辑删除，该约束在应用层校验，
--       数据库只建普通索引（PRD 8.3 的一致性约束清单中也没有这一条）。
-- ---------------------------------------------------------------------------
CREATE TABLE `photo_package` (
  `id`             BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
  `category_id`    BIGINT         NOT NULL COMMENT '所属类型 id',
  `name`           VARCHAR(30)    NOT NULL COMMENT '套餐名称',
  `cover`          VARCHAR(255)   DEFAULT NULL COMMENT '封面路径',
  `price`          DECIMAL(10, 2) NOT NULL COMMENT '价格（元）',
  `deposit`        DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '定金（元），仅展示与线下登记参考',
  `outfit_count`   INT            NOT NULL DEFAULT 1 COMMENT '服装套数',
  `retouch_count`  INT            NOT NULL DEFAULT 1 COMMENT '精修张数',
  `negative_count` INT            NOT NULL DEFAULT 0 COMMENT '底片数量，0 表示不赠送',
  `duration_desc`  VARCHAR(30)    DEFAULT NULL COMMENT '拍摄时长说明，如约 3 小时',
  `max_people`     INT            NOT NULL DEFAULT 1 COMMENT '适用人数',
  `content`        TEXT           COMMENT '服务内容',
  `notice`         VARCHAR(500)   DEFAULT NULL COMMENT '预约须知',
  `is_recommend`   TINYINT        NOT NULL DEFAULT 0 COMMENT '1 首页推荐 / 0 否',
  `sort`           INT            NOT NULL DEFAULT 100 COMMENT '排序，越小越靠前',
  `status`         TINYINT        NOT NULL DEFAULT 0 COMMENT '0 未上架 / 1 已上架',
  `deleted`        TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除标记，1 已删除',
  `create_time`    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_package_category` (`category_id`),
  KEY `idx_package_listing` (`deleted`, `status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='套餐';

-- ---------------------------------------------------------------------------
-- 表8-6 sample_photo 样片
-- ---------------------------------------------------------------------------
CREATE TABLE `sample_photo` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `package_id`   BIGINT       NOT NULL COMMENT '所属套餐 id',
  `url`          VARCHAR(255) NOT NULL COMMENT '图片路径',
  `title`        VARCHAR(30)  DEFAULT NULL COMMENT '标题',
  `is_featured`  TINYINT      NOT NULL DEFAULT 0 COMMENT '1 精选 / 0 否',
  `sort`         INT          NOT NULL DEFAULT 100 COMMENT '排序，越小越靠前',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sample_package` (`package_id`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='套餐样片';

-- ---------------------------------------------------------------------------
-- 表8-7 schedule_slot 档期
-- 说明：status 为存储状态（0 空闲 / 1 已占用 / 2 停用），
--       界面上的四态（可预约 / 待审核 / 已确认 / 已关闭）由 PRD 4.2 表4-2 计算得出。
--       并发预约依赖 uk_slot 唯一索引 + version 乐观锁。
-- ---------------------------------------------------------------------------
CREATE TABLE `schedule_slot` (
  `id`              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `shoot_date`      DATE        NOT NULL COMMENT '拍摄日期',
  `period`          VARCHAR(8)  NOT NULL COMMENT 'AM 上午 / PM 下午',
  `start_time`      TIME        NOT NULL COMMENT '开始时间',
  `end_time`        TIME        NOT NULL COMMENT '结束时间',
  `photographer_id` BIGINT      NOT NULL COMMENT '摄影师 id',
  `status`          TINYINT     NOT NULL DEFAULT 0 COMMENT '0 空闲 / 1 已占用 / 2 停用',
  `order_id`        BIGINT      DEFAULT NULL COMMENT '当前占用该档期的订单 id，可空',
  `version`         INT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号（MyBatis-Plus @Version）',
  `remark`          VARCHAR(100) DEFAULT NULL COMMENT '备注；停用时记录原因，释放时记录来源订单',
  `create_time`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_slot` (`shoot_date`, `period`, `photographer_id`),
  KEY `idx_slot_date_status` (`shoot_date`, `status`),
  KEY `idx_slot_photographer` (`photographer_id`, `shoot_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='档期';

-- ---------------------------------------------------------------------------
-- 表8-8 booking_order 预约订单
-- 说明：按 PRD 8.3「快照原则」，订单保存套餐与档期快照，
--       历史订单展示不依赖套餐与档期的当前数据。
--       order_status_log 的 event 取值：SUBMIT / APPROVE / REJECT / CANCEL /
--       AUTO_CANCEL / SHOOT / SELECT / DELIVER / REVIEW / RESCHEDULE。
-- ---------------------------------------------------------------------------
CREATE TABLE `booking_order` (
  `id`               BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no`         VARCHAR(24)    NOT NULL COMMENT '订单号，唯一',
  `user_id`          BIGINT         DEFAULT NULL COMMENT '下单账号 id，可空（线下建档客户）',
  `profile_id`       BIGINT         NOT NULL COMMENT '客户档案 id',
  `package_id`       BIGINT         NOT NULL COMMENT '套餐 id',
  -- 套餐快照
  `pkg_name`         VARCHAR(30)    NOT NULL COMMENT '套餐名称快照',
  `pkg_category`     VARCHAR(20)    DEFAULT NULL COMMENT '套餐类型名称快照',
  `pkg_price`        DECIMAL(10, 2) NOT NULL COMMENT '套餐价格快照',
  `pkg_deposit`      DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '定金快照',
  `outfit_count`     INT            DEFAULT NULL COMMENT '服装套数快照',
  `retouch_count`    INT            DEFAULT NULL COMMENT '精修张数快照',
  `negative_count`   INT            DEFAULT NULL COMMENT '底片数量快照',
  -- 档期与摄影师
  `slot_id`          BIGINT         NOT NULL COMMENT '档期 id',
  `photographer_id`  BIGINT         NOT NULL COMMENT '摄影师 id',
  -- 档期快照
  `shoot_date`       DATE           NOT NULL COMMENT '拍摄日期快照',
  `period`           VARCHAR(8)     NOT NULL COMMENT '时段快照 AM / PM',
  `start_time`       TIME           DEFAULT NULL COMMENT '开始时间快照',
  `end_time`         TIME           DEFAULT NULL COMMENT '结束时间快照',
  `photographer_name` VARCHAR(20)   DEFAULT NULL COMMENT '摄影师姓名快照',
  -- 预约表单信息
  `contact_name`     VARCHAR(20)    NOT NULL COMMENT '联系人姓名',
  `contact_phone`    VARCHAR(11)    NOT NULL COMMENT '联系人手机号',
  `people_count`     INT            NOT NULL DEFAULT 1 COMMENT '拍摄人数',
  `customer_remark`  VARCHAR(200)   DEFAULT NULL COMMENT '客户备注',
  -- 状态与审核
  `status`           TINYINT        NOT NULL DEFAULT 10 COMMENT '10 待审核 / 20 已确认 / 30 已拍摄 / 40 选片完成 / 50 已交付 / 60 已评价 / 90 已驳回 / 91 已取消',
  `audit_by`         BIGINT         DEFAULT NULL COMMENT '审核人 id',
  `audit_time`       DATETIME       DEFAULT NULL COMMENT '审核时间',
  `audit_remark`     VARCHAR(200)   DEFAULT NULL COMMENT '审核备注',
  `reject_reason`    VARCHAR(200)   DEFAULT NULL COMMENT '驳回原因',
  -- 取消信息
  `cancel_reason`    VARCHAR(200)   DEFAULT NULL COMMENT '取消原因',
  `cancel_by_role`   VARCHAR(16)    DEFAULT NULL COMMENT '取消方 CUSTOMER / ADMIN / SYSTEM',
  `cancel_time`      DATETIME       DEFAULT NULL COMMENT '取消时间',
  -- 选片信息
  `selected_count`   INT            DEFAULT NULL COMMENT '选片张数',
  `extra_count`      INT            DEFAULT 0 COMMENT '加选张数',
  `extra_fee_desc`   VARCHAR(100)   DEFAULT NULL COMMENT '加选费用说明',
  -- 交付信息
  `delivery_type`    VARCHAR(16)    DEFAULT NULL COMMENT '网盘 / 到店领取 / 快递',
  `delivery_link`    VARCHAR(255)   DEFAULT NULL COMMENT '网盘链接',
  `delivery_code`    VARCHAR(10)    DEFAULT NULL COMMENT '提取码',
  `express_company`  VARCHAR(30)    DEFAULT NULL COMMENT '快递公司',
  `express_no`       VARCHAR(30)    DEFAULT NULL COMMENT '快递单号',
  `delivery_remark`  VARCHAR(200)   DEFAULT NULL COMMENT '交付备注',
  `delivery_time`    DATETIME       DEFAULT NULL COMMENT '交付时间',
  -- 定金线下登记
  `deposit_status`   TINYINT        NOT NULL DEFAULT 0 COMMENT '0 未收 / 1 已收 / 2 已退',
  `deposit_amount`   DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '定金金额',
  `deposit_remark`   VARCHAR(100)   DEFAULT NULL COMMENT '定金备注',
  `create_time`      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  `update_time`      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_status_date` (`status`, `shoot_date`),
  KEY `idx_order_profile` (`profile_id`),
  KEY `idx_order_user` (`user_id`),
  KEY `idx_order_slot` (`slot_id`),
  KEY `idx_order_package` (`package_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='预约订单';

-- ---------------------------------------------------------------------------
-- 表8-9 order_status_log 订单状态日志
-- 说明：只增不改（PRD 8.3），因此不设 update_time。
-- ---------------------------------------------------------------------------
CREATE TABLE `order_status_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`      BIGINT       NOT NULL COMMENT '订单 id',
  `from_status`   TINYINT      DEFAULT NULL COMMENT '变更前状态，提交时为空',
  `to_status`     TINYINT      NOT NULL COMMENT '变更后状态',
  `event`         VARCHAR(20)  NOT NULL COMMENT 'SUBMIT / APPROVE / REJECT / CANCEL / AUTO_CANCEL / SHOOT / SELECT / DELIVER / REVIEW / RESCHEDULE',
  `operator_id`   BIGINT       DEFAULT NULL COMMENT '操作人 id，系统操作为空',
  `operator_role` VARCHAR(16)  DEFAULT NULL COMMENT 'CUSTOMER / ADMIN / SYSTEM',
  `remark`        VARCHAR(255) DEFAULT NULL COMMENT '说明，订单时间轴显示',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_order` (`order_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单状态日志';

-- ---------------------------------------------------------------------------
-- 表8-10 review 评价
-- ---------------------------------------------------------------------------
CREATE TABLE `review` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`        BIGINT       NOT NULL COMMENT '订单 id，一单一评',
  `user_id`         BIGINT       DEFAULT NULL COMMENT '评价人账号 id，冗余便于统计',
  `package_id`      BIGINT       DEFAULT NULL COMMENT '套餐 id，冗余便于统计',
  `photographer_id` BIGINT       DEFAULT NULL COMMENT '摄影师 id，冗余便于统计',
  `shoot_score`     TINYINT      NOT NULL COMMENT '拍摄评分 1-5',
  `service_score`   TINYINT      NOT NULL COMMENT '服务评分 1-5',
  `content`         VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
  `is_visible`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 可见 / 0 已隐藏',
  `hide_reason`     VARCHAR(200) DEFAULT NULL COMMENT '隐藏原因',
  `reply`           VARCHAR(300) DEFAULT NULL COMMENT '管理员回复（P2）',
  `reply_time`      DATETIME     DEFAULT NULL COMMENT '回复时间',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_order` (`order_id`),
  KEY `idx_review_package` (`package_id`, `is_visible`),
  KEY `idx_review_photographer` (`photographer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单评价';

-- ---------------------------------------------------------------------------
-- 表8-11 customer_profile 客户档案
-- 说明：user_id 唯一但可空——线下录入的客户没有账号，多个 NULL 不违反唯一索引。
-- ---------------------------------------------------------------------------
CREATE TABLE `customer_profile` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`       BIGINT       DEFAULT NULL COMMENT '关联账号 id，唯一，可空（线下客户）',
  `name`          VARCHAR(20)  NOT NULL COMMENT '姓名',
  `phone`         VARCHAR(11)  NOT NULL COMMENT '手机号，唯一',
  `gender`        TINYINT      DEFAULT NULL COMMENT '0 未知 / 1 男 / 2 女',
  `wechat`        VARCHAR(30)  DEFAULT NULL COMMENT '微信号',
  `style_tags`    VARCHAR(200) DEFAULT NULL COMMENT '偏好风格标签，逗号分隔',
  `shoot_types`   VARCHAR(200) DEFAULT NULL COMMENT '常拍类型，逗号分隔',
  `special_note`  VARCHAR(200) DEFAULT NULL COMMENT '特殊说明',
  `source`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 线上注册 / 2 线下录入',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_profile_user` (`user_id`),
  UNIQUE KEY `uk_profile_phone` (`phone`),
  KEY `idx_profile_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户档案';

-- ---------------------------------------------------------------------------
-- 表8-12 communication_note 沟通备注
-- ---------------------------------------------------------------------------
CREATE TABLE `communication_note` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `profile_id`  BIGINT       NOT NULL COMMENT '客户档案 id',
  `order_id`    BIGINT       DEFAULT NULL COMMENT '关联订单 id，可空',
  `channel`     TINYINT      NOT NULL DEFAULT 1 COMMENT '1 电话 / 2 微信 / 3 到店 / 4 其他',
  `content`     VARCHAR(500) NOT NULL COMMENT '沟通内容',
  `admin_id`    BIGINT       DEFAULT NULL COMMENT '记录人（管理员）id',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_note_profile` (`profile_id`, `create_time`),
  KEY `idx_note_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户沟通备注';

-- ---------------------------------------------------------------------------
-- 表8-13 notification 站内通知（P1）
-- ---------------------------------------------------------------------------
CREATE TABLE `notification` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT       NOT NULL COMMENT '接收人账号 id',
  `title`       VARCHAR(50)  NOT NULL COMMENT '标题',
  `content`     VARCHAR(500) DEFAULT NULL COMMENT '内容',
  `order_id`    BIGINT       DEFAULT NULL COMMENT '关联订单 id，可空',
  `is_read`     TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未读 / 1 已读',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_notify_user` (`user_id`, `is_read`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内通知';

-- ---------------------------------------------------------------------------
-- banner 轮播图（P2，供二期展示页）
-- ---------------------------------------------------------------------------
CREATE TABLE `banner` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`       VARCHAR(50)  DEFAULT NULL COMMENT '标题',
  `image`       VARCHAR(255) NOT NULL COMMENT '图片路径',
  `link_type`   VARCHAR(16)  NOT NULL DEFAULT 'PACKAGE' COMMENT 'PACKAGE / URL / NONE',
  `link_value`  VARCHAR(255) DEFAULT NULL COMMENT '跳转目标：套餐 id 或外部链接',
  `sort`        INT          NOT NULL DEFAULT 100 COMMENT '排序，越小越靠前',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_banner_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='展示页轮播图（P2）';

-- ---------------------------------------------------------------------------
-- sys_config 系统参数（P2）
-- ---------------------------------------------------------------------------
CREATE TABLE `sys_config` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cfg_key`     VARCHAR(50)  NOT NULL COMMENT '参数键，唯一',
  `cfg_value`   VARCHAR(255) NOT NULL COMMENT '参数值',
  `remark`      VARCHAR(200) DEFAULT NULL COMMENT '说明',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cfg_key` (`cfg_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统参数（P2）';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- 建表完成。演示数据见 sql/data.sql
-- ============================================================================
