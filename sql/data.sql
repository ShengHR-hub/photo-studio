-- ============================================================================
-- 摄影工作室预约管理系统 · 演示数据
-- 对应 PRD V1.1 第 8.3 节「数据规则与初始化数据」
--
-- 数据量（均满足或超过 PRD 8.3 的下限）：
--   套餐类型 6 / 套餐 12 / 样片 48 / 摄影师 5 / 客户档案 12 / 沟通备注 14
--   订单 34（覆盖 10/20/30/40/50/60/90/91 全部 8 个状态）
--   评价 8 / 站内通知 10 / 轮播图 5 / 系统参数 11
--   档期：今天往前 120 天 ~ 往后 30 天，5 位摄影师 × 上午/下午 = 1510 条
--
-- 【演示账号】（密码满足 PRD 9.3：8-20 位且含字母和数字）
--   管理员：admin        / Studio2027
--   客户：  13800000001  / Client2027   （其余 7 个客户账号密码相同，见 sys_user）
--   登录页 /login 按角色自动跳转（PRD 6.2）
--
-- 【重要】本脚本按「今天」动态生成档期与订单日期，
--         因此在任何一天重新导入都能得到「未来 30 天可预约 + 历史订单」的演示状态。
--         图片路径指向 backend/uploads/demo/，需先用 scripts/gen-demo-images.py 生成占位图。
--
-- 用法：mysql --default-character-set=utf8mb4 -u <user> -p photo_studio < data.sql
--       （必须先执行 schema.sql）
-- ============================================================================

SET NAMES utf8mb4;
SET @now = NOW();

-- ===========================================================================
-- 1. 用户
-- ===========================================================================
INSERT INTO `sys_user` (`id`, `username`, `password`, `phone`, `nickname`, `role`, `status`, `token_version`) VALUES
(1, 'admin',       '$2a$10$ha4XQ6rN4KLO1bPKgWHGVucj56Xq8w.QGZiz5cmlKDtpqnnV5.3qm', '13800000000', '系统管理员', 'ADMIN',    1, 0),
(2, '13800000001', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000001', '林夏',       'CUSTOMER', 1, 0),
(3, '13800000002', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000002', '周屿',       'CUSTOMER', 1, 0),
(4, '13800000003', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000003', '许星晚',     'CUSTOMER', 1, 0),
(5, '13800000004', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000004', '陈牧野',     'CUSTOMER', 1, 0),
(6, '13800000005', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000005', '宋清浅',     'CUSTOMER', 1, 0),
(7, '13800000006', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000006', '何嘉树',     'CUSTOMER', 1, 0),
(8, '13800000007', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000007', '唐语汐',     'CUSTOMER', 1, 0),
(9, '13800000008', '$2a$10$2QwNQ13NHo54dRscsL869.9NR5DIC20cvNqZOVy.tlotKUMeGuEoK', '13800000008', '顾言深',     'CUSTOMER', 1, 0);

-- 演示头像：客户头像没有上传入口，直接写库；文件放在 backend/uploads/demo/ 随仓库一起提交
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-admin.jpg' WHERE `id` = 1;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user1.jpg' WHERE `id` = 2;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user2.jpg' WHERE `id` = 3;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user3.jpg' WHERE `id` = 4;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user4.jpg' WHERE `id` = 5;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user5.jpg' WHERE `id` = 6;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user6.jpg' WHERE `id` = 7;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user7.jpg' WHERE `id` = 8;
UPDATE `sys_user` SET `avatar` = '/uploads/demo/avatar-user8.jpg' WHERE `id` = 9;

-- ===========================================================================
-- 2. 摄影师（specialty 为擅长类型，逗号分隔的 package_category.id）
-- ===========================================================================
INSERT INTO `photographer` (`id`, `name`, `avatar`, `title`, `specialty`, `years`, `intro`, `sort`, `status`) VALUES
(1, '沈知白', '/uploads/demo/photographer1.jpg', '首席摄影师',   '1,2,3', 12, '十二年婚纱与个人写真经验，擅长用自然光塑造干净的画面，主张「少摆拍、多记录」。', 10, 1),
(2, '顾清禾', '/uploads/demo/photographer2.jpg', '资深摄影师',   '1,4,6', 8,  '擅长情侣与毕业题材，节奏轻快，善于引导不擅面对镜头的客户放松下来。',           20, 1),
(3, '陆景行', '/uploads/demo/photographer3.jpg', '纪实摄影师',   '3,4,5', 6,  '偏好纪实风格，擅长抓拍孩子与家人的真实互动，成片克制、耐看。',                 30, 1),
(4, '温以宁', '/uploads/demo/photographer4.jpg', '妆造摄影总监', '2,3,5', 10, '兼做妆造设计，能把造型与光线一起规划，婚纱与全家福的出片稳定度最高。',         40, 1),
(5, '江叙白', '/uploads/demo/photographer5.jpg', '新锐摄影师',   '1,5,6', 3,  '年轻一代摄影师，风格明亮简洁，证件形象照与毕业纪念照的主力。',                   50, 1);

-- ===========================================================================
-- 3. 套餐类型
-- ===========================================================================
INSERT INTO `package_category` (`id`, `name`, `icon`, `sort`, `status`) VALUES
(1, '个人写真',   '/uploads/demo/cat1.jpg', 10, 1),
(2, '婚纱摄影',   '/uploads/demo/cat2.jpg', 20, 1),
(3, '亲子家庭',   '/uploads/demo/cat3.jpg', 30, 1),
(4, '情侣写真',   '/uploads/demo/cat4.jpg', 40, 1),
(5, '证件形象照', '/uploads/demo/cat5.jpg', 50, 1),
(6, '毕业纪念',   '/uploads/demo/cat6.jpg', 60, 1);

-- ===========================================================================
-- 4. 套餐（id 12 为「未上架」，用于演示上下架与「历史订单不依赖套餐当前数据」）
-- ===========================================================================
INSERT INTO `photo_package`
(`id`, `category_id`, `name`, `cover`, `price`, `deposit`, `outfit_count`, `retouch_count`, `negative_count`,
 `duration_desc`, `max_people`, `content`, `notice`, `is_recommend`, `sort`, `status`, `deleted`) VALUES
(1,  1, '清风个人写真（2 套）', '/uploads/demo/pkg1-cover.jpg',   399.00,  100.00, 2,  9,   0, '约 2 小时',   1,
 '含 2 套服装造型、9 张精修、化妆造型一次；以棚拍为主，可加选一组外景。',
 '请提前 1 天预约；拍摄前一晚避免熬夜，妆容以自然为主。', 1, 10, 1, 0),
(2,  1, '浮光个人写真（4 套）', '/uploads/demo/pkg2-cover.jpg',   699.00,  200.00, 4, 18,  30, '约 3 小时',   1,
 '含 4 套服装造型、18 张精修、30 张底片；棚拍与城市外景各一组。',
 '外景拍摄需自备交通；如遇雨天可免费改期一次。', 1, 20, 1, 0),
(3,  2, '拾光婚纱轻旅拍',       '/uploads/demo/pkg3-cover.jpg',  2999.00,  800.00, 2, 30,  60, '约 3.5 小时', 2,
 '含 2 套服装、30 张精修、60 张底片；含妆造与外景车费。',
 '需自备婚纱或提前到店选款；外景以西湖周边为主。', 1, 30, 1, 0),
(4,  2, '锦瑟婚纱全套系',       '/uploads/demo/pkg4-cover.jpg',  5999.00, 1500.00, 4, 45, 120, '约 3.5 小时', 2,
 '含 4 套服装、45 张精修、120 张底片；含妆造、跟妆与相册一本。',
 '档期紧张，建议提前 30 天预约；如需加拍请提前说明。', 1, 40, 1, 0),
(5,  3, '暖阳亲子双人',         '/uploads/demo/pkg5-cover.jpg',   599.00,  150.00, 2, 12,  20, '约 2 小时',   2,
 '含 2 套服装、12 张精修、20 张底片；适合 1 位家长与 1 位儿童。',
 '儿童请穿着舒适衣物；可自带玩具或安抚物品。', 1, 50, 1, 0),
(6,  3, '阖家欢全家福（4 人）', '/uploads/demo/pkg6-cover.jpg',   899.00,  200.00, 2, 20,  40, '约 2.5 小时', 4,
 '含 2 套服装、20 张精修、40 张底片；最多 4 人入镜。',
 '超过 4 人按每人 80 元加收；请提前确认到场人数。', 0, 60, 1, 0),
(7,  4, '鹿鸣情侣写真',         '/uploads/demo/pkg7-cover.jpg',   799.00,  200.00, 2, 15,  30, '约 2.5 小时', 2,
 '含 2 套服装、15 张精修、30 张底片；林间或街景外景一组。',
 '外景以傍晚时段效果最佳，建议预约下午档期。', 1, 70, 1, 0),
(8,  4, '暮色情侣夜景',         '/uploads/demo/pkg8-cover.jpg',   999.00,  300.00, 2, 18,  30, '约 3 小时',   2,
 '含 2 套服装、18 张精修、30 张底片；城市夜景外景拍摄。',
 '夜间拍摄请注意保暖；如遇限行或施工将调整拍摄地点。', 0, 80, 1, 0),
(9,  5, '职业形象照（1 张）',   '/uploads/demo/pkg9-cover.jpg',   129.00,    0.00, 1,  1,   0, '约 1 小时',   1,
 '含 1 套服装、1 张精修；浅灰或纯白背景任选。',
 '请着正装或商务休闲装；可现场提供衬衫借用。', 0, 90, 1, 0),
(10, 5, '证件照＋形象照套餐',   '/uploads/demo/pkg10-cover.jpg',  239.00,    0.00, 1,  4,   0, '约 1.5 小时', 1,
 '含 1 套服装、4 张精修：白底与蓝底证件照各 1 张，形象照 2 张。',
 '证件照请说明用途（简历、工牌、签证等），以便调整构图。', 0, 100, 1, 0),
(11, 6, '毕业季宿舍合拍',       '/uploads/demo/pkg11-cover.jpg',  699.00,  200.00, 1, 24,  60, '约 3 小时',   4,
 '含 1 套服装（学士服自备）、24 张精修、60 张底片；校园外景拍摄。',
 '需自备学士服；如需学校许可请提前办理。', 1, 110, 1, 0),
(12, 6, '毕业季个人纪念',       '/uploads/demo/pkg12-cover.jpg',  399.00,  100.00, 2, 12,  20, '约 2 小时',   1,
 '含 2 套服装（学士服自备）、12 张精修、20 张底片。',
 '学士服需自备；建议携带学位证或纪念道具。', 0, 120, 0, 0);

-- ===========================================================================
-- 5. 样片（12 个套餐 × 4 张 = 48 张）
-- ===========================================================================
INSERT INTO `sample_photo` (`package_id`, `url`, `title`, `is_featured`, `sort`) VALUES
-- 套餐 1 清风个人写真
(1,  '/uploads/demo/pkg1-1.jpg', '窗边侧光',     1, 10),
(1,  '/uploads/demo/pkg1-2.jpg', '黑白肖像',     0, 20),
(1,  '/uploads/demo/pkg1-3.jpg', '白衬衫特写',   0, 30),
(1,  '/uploads/demo/pkg1-4.jpg', '逆光半身',     0, 40),
-- 套餐 2 浮光个人写真
(2,  '/uploads/demo/pkg2-1.jpg', '胶片街拍',     1, 10),
(2,  '/uploads/demo/pkg2-2.jpg', '天台黄昏',     0, 20),
(2,  '/uploads/demo/pkg2-3.jpg', '旧书店',       0, 30),
(2,  '/uploads/demo/pkg2-4.jpg', '蓝调时刻',     0, 40),
-- 套餐 3 拾光婚纱轻旅拍
(3,  '/uploads/demo/pkg3-1.jpg', '草坪远景',     1, 10),
(3,  '/uploads/demo/pkg3-2.jpg', '头纱特写',     1, 20),
(3,  '/uploads/demo/pkg3-3.jpg', '牵手游走',     0, 30),
(3,  '/uploads/demo/pkg3-4.jpg', '夕阳剪影',     0, 40),
-- 套餐 4 锦瑟婚纱全套系
(4,  '/uploads/demo/pkg4-1.jpg', '教堂正面',     1, 10),
(4,  '/uploads/demo/pkg4-2.jpg', '捧花细节',     0, 20),
(4,  '/uploads/demo/pkg4-3.jpg', '交换戒指',     0, 30),
(4,  '/uploads/demo/pkg4-4.jpg', '礼服全身',     0, 40),
-- 套餐 5 暖阳亲子双人
(5,  '/uploads/demo/pkg5-1.jpg', '牵手奔跑',     1, 10),
(5,  '/uploads/demo/pkg5-2.jpg', '举高高',       0, 20),
(5,  '/uploads/demo/pkg5-3.jpg', '额头相抵',     0, 30),
(5,  '/uploads/demo/pkg5-4.jpg', '草地野餐',     0, 40),
-- 套餐 6 阖家欢全家福
(6,  '/uploads/demo/pkg6-1.jpg', '四口合影',     1, 10),
(6,  '/uploads/demo/pkg6-2.jpg', '父母对望',     0, 20),
(6,  '/uploads/demo/pkg6-3.jpg', '孩子特写',     0, 30),
(6,  '/uploads/demo/pkg6-4.jpg', '全家背影',     0, 40),
-- 套餐 7 鹿鸣情侣写真
(7,  '/uploads/demo/pkg7-1.jpg', '林间漫步',     1, 10),
(7,  '/uploads/demo/pkg7-2.jpg', '相视而笑',     0, 20),
(7,  '/uploads/demo/pkg7-3.jpg', '额头相抵',     0, 30),
(7,  '/uploads/demo/pkg7-4.jpg', '逆光剪影',     0, 40),
-- 套餐 8 暮色情侣夜景
(8,  '/uploads/demo/pkg8-1.jpg', '城市天际线',   1, 10),
(8,  '/uploads/demo/pkg8-2.jpg', '霓虹街角',     0, 20),
(8,  '/uploads/demo/pkg8-3.jpg', '车流光轨',     0, 30),
(8,  '/uploads/demo/pkg8-4.jpg', '夜景剪影',     0, 40),
-- 套餐 9 职业形象照
(9,  '/uploads/demo/pkg9-1.jpg', '正面半身',     1, 10),
(9,  '/uploads/demo/pkg9-2.jpg', '侧面 45 度',   0, 20),
(9,  '/uploads/demo/pkg9-3.jpg', '浅灰背景',     0, 30),
(9,  '/uploads/demo/pkg9-4.jpg', '深色西装',     0, 40),
-- 套餐 10 证件照＋形象照套餐
(10, '/uploads/demo/pkg10-1.jpg', '白底证件照',  1, 10),
(10, '/uploads/demo/pkg10-2.jpg', '蓝底证件照',  0, 20),
(10, '/uploads/demo/pkg10-3.jpg', '职业形象',    0, 30),
(10, '/uploads/demo/pkg10-4.jpg', '形象照侧身',  0, 40),
-- 套餐 11 毕业季宿舍合拍
(11, '/uploads/demo/pkg11-1.jpg', '四人抛帽',    1, 10),
(11, '/uploads/demo/pkg11-2.jpg', '宿舍门口',    0, 20),
(11, '/uploads/demo/pkg11-3.jpg', '操场奔跑',    0, 30),
(11, '/uploads/demo/pkg11-4.jpg', '学士服特写',  0, 40),
-- 套餐 12 毕业季个人纪念
(12, '/uploads/demo/pkg12-1.jpg', '学士服正面',  1, 10),
(12, '/uploads/demo/pkg12-2.jpg', '抛帽瞬间',    0, 20),
(12, '/uploads/demo/pkg12-3.jpg', '校园长椅',    0, 30),
(12, '/uploads/demo/pkg12-4.jpg', '学位服细节',  0, 40);

-- ===========================================================================
-- 6. 客户档案（1-8 线上注册并绑定账号；9-12 线下录入，无账号）
-- ===========================================================================
INSERT INTO `customer_profile`
(`id`, `user_id`, `name`, `phone`, `gender`, `wechat`, `style_tags`, `shoot_types`, `special_note`, `source`) VALUES
(1,  2,    '林夏',   '13800000001', 2, 'linxia_0312',  '清新,自然光,黑白', '个人写真,情侣写真', '偏好安静环境，不喜欢闪光灯直射',       1),
(2,  3,    '周屿',   '13800000002', 1, 'zhouyu_photo', '纪实,胶片',        '亲子家庭,个人写真', '孩子两岁，拍摄时需要耐心引导',         1),
(3,  4,    '许星晚', '13800000003', 2, 'xingwan_x',    '黄昏,逆光,氛围感', '情侣写真,个人写真', '习惯预约下午档期',                       1),
(4,  5,    '陈牧野', '13800000004', 1, 'chenmuye',     '大气,正式',        '婚纱摄影,证件形象照', '对妆造要求较高，需提前沟通造型',     1),
(5,  6,    '宋清浅', '13800000005', 2, 'songqq',       '胶片,复古',        '个人写真,毕业纪念', '喜欢低饱和色调',                         1),
(6,  7,    '何嘉树', '13800000006', 1, 'hejiashu',     '夜景,城市',        '情侣写真,证件形象照', '常在晚间拍摄，注意保暖',             1),
(7,  8,    '唐语汐', '13800000007', 2, 'tangyuxi',     '自然,生活感',      '亲子家庭,婚纱摄影', '希望带宠物入镜',                       1),
(8,  9,    '顾言深', '13800000008', 1, 'guyanshen',    '简约,干净',        '个人写真,亲子家庭', '需要浅色背景',                         1),
(9,  NULL, '孟昭然', '13900000001', 1, 'mzr_1988',     '商务,正式',        '证件形象照',         '线下到店咨询，预算 200 元以内',       2),
(10, NULL, '白露',   '13900000002', 2, 'bailu_studio', '清新,日系',        '个人写真',           '朋友推荐到店，尚未注册账号',           2),
(11, NULL, '秦望舒', '13900000003', 2, 'qinwangshu',   '复古,油画感',      '婚纱摄影',           '计划明年春季拍婚纱照，先做咨询',       2),
(12, NULL, '叶知秋', '13900000004', 1, 'yezhiqiu',     '纪实,黑白',        '毕业纪念',           '班级统一组织，需提前两周排期',         2);

-- ===========================================================================
-- 7. 档期
--    用递归 CTE 生成「今天 -120 天 ~ 今天 +30 天」的日期序列（151 天），
--    再与 5 位摄影师 × 上午/下午 做笛卡尔积，共 151 × 5 × 2 = 1510 条。
--    注意：这里不能用临时数字表做自连接，MySQL 不允许同一条语句里多次引用同一张临时表。
-- ===========================================================================
INSERT INTO `schedule_slot`
(`shoot_date`, `period`, `start_time`, `end_time`, `photographer_id`, `status`, `version`, `remark`)
WITH RECURSIVE `days` (`n`) AS (
    SELECT 0
    UNION ALL
    SELECT `n` + 1 FROM `days` WHERE `n` < 150
)
SELECT DATE_SUB(DATE_ADD(CURDATE(), INTERVAL d.`n` DAY), INTERVAL 120 DAY),
       p.period, p.start_time, p.end_time, ph.id, 0, 0, NULL
FROM `days` d
CROSS JOIN (
    SELECT 'AM' AS period, CAST('09:00:00' AS TIME) AS start_time, CAST('12:00:00' AS TIME) AS end_time
    UNION ALL
    SELECT 'PM' AS period, CAST('14:00:00' AS TIME) AS start_time, CAST('17:30:00' AS TIME) AS end_time
) p
CROSS JOIN `photographer` ph
WHERE ph.status = 1;

-- ===========================================================================
-- 8. 订单
--    先把 34 条订单的「计划」写进临时表，再由它关联套餐、档期、摄影师
--    一次性生成 booking_order，避免手工拼 34 条超长 INSERT。
--
--    约束自检（导入后可用文末的汇总查询复核）：
--      · 34 条订单的 (day_offset, period, photographer_id) 两两不同，不占用同一档期
--      · 每个账号「待审核 + 已确认」合计 2 条，不超过 Q7 的上限 3
--      · 状态 10/20 用未来档期，30/40/50/60 用历史档期
-- ===========================================================================
DROP TEMPORARY TABLE IF EXISTS `tmp_order_plan`;
CREATE TEMPORARY TABLE `tmp_order_plan` (
  `seq`             INT          NOT NULL PRIMARY KEY,
  `status`          TINYINT      NOT NULL,
  `profile_id`      BIGINT       NOT NULL,
  `package_id`      BIGINT       NOT NULL,
  `photographer_id` BIGINT       NOT NULL,
  `period`          VARCHAR(8)   NOT NULL,
  `day_offset`      INT          NOT NULL COMMENT '拍摄日相对今天的偏移天数',
  `create_ago`      INT          NOT NULL COMMENT '下单时间距今天数',
  `people_count`    INT          NOT NULL,
  `customer_remark` VARCHAR(200) DEFAULT NULL,
  `deposit_status`  TINYINT      NOT NULL DEFAULT 0,
  `selected_count`  INT          DEFAULT NULL,
  `extra_count`     INT          DEFAULT NULL,
  `extra_fee_desc`  VARCHAR(100) DEFAULT NULL,
  `delivery_type`   VARCHAR(16)  DEFAULT NULL,
  `delivery_link`   VARCHAR(255) DEFAULT NULL,
  `delivery_code`   VARCHAR(10)  DEFAULT NULL,
  `express_company` VARCHAR(30)  DEFAULT NULL,
  `express_no`      VARCHAR(30)  DEFAULT NULL,
  `delivery_remark` VARCHAR(200) DEFAULT NULL,
  `cancel_by_role`  VARCHAR(16)  DEFAULT NULL,
  `cancel_reason`   VARCHAR(200) DEFAULT NULL,
  `reject_reason`   VARCHAR(200) DEFAULT NULL,
  `review_shoot`    TINYINT      DEFAULT NULL,
  `review_service`  TINYINT      DEFAULT NULL,
  `review_content`  VARCHAR(500) DEFAULT NULL,
  `review_reply`    VARCHAR(300) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO `tmp_order_plan` VALUES
-- ---- 待审核 10 条（3 条在 24 小时内开拍，用于演示审核列表高亮）----
(1,  10, 1, 3,  1, 'AM',  1, 2, 2, '希望安排在户外草坪，喜欢自然光',       0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(2,  10, 1, 1,  2, 'PM',  6, 3, 1, '想要干净的黑白风格',                   0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(3,  10, 2, 5,  3, 'AM',  1, 1, 2, '宝宝两岁，可能会迟到十分钟',           0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(4,  10, 2, 9,  5, 'PM',  9, 4, 1, '用于简历，需要正装',                   0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(5,  10, 3, 7,  4, 'PM',  2, 2, 2, '想拍黄昏逆光',                         0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(6,  10, 3, 11, 2, 'AM', 14, 5, 4, '四人宿舍，服装自备',                   0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(7,  10, 4, 4,  1, 'PM',  1, 2, 2, '需要提前沟通妆造',                     0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(8,  10, 4, 12, 5, 'PM', 18, 3, 1, '学士服已借好',                         0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(9,  10, 5, 2,  3, 'AM',  5, 2, 1, '偏爱胶片质感',                         0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(10, 10, 5, 6,  4, 'PM', 22, 6, 4, '父母从外地过来，时间比较紧',           0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
-- ---- 已确认 6 条（定金状态有收有未收，便于演示「定金不作为审核前置条件」）----
(11, 20, 6, 8,  1, 'PM',  3, 5, 2, '想拍城市夜景',       1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(12, 20, 6, 10, 5, 'AM', 11, 6, 1, '用于工牌',           0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(13, 20, 7, 3,  2, 'AM',  4, 5, 2, '希望带宠物一起拍',   1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(14, 20, 7, 5,  3, 'PM', 16, 7, 2, '小朋友有点怕生',     1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(15, 20, 8, 1,  4, 'AM',  7, 6, 1, '需要浅色背景',       0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(16, 20, 8, 6,  2, 'PM', 25, 8, 4, '全家四口',           0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
-- ---- 已拍摄 2 条（等待选片登记）----
(17, 30, 1, 2,  2, 'AM',  -3, 10, 1, '胶片质感', 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(18, 30, 3, 7,  5, 'PM',  -6, 14, 2, '黄昏逆光', 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
-- ---- 选片完成 2 条 ----
(19, 40, 2, 1,  1, 'PM', -12, 20, 1, '黑白风格', 1, 12, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(20, 40, 5, 9,  4, 'AM', -18, 26, 1, '简历用',   0,  2, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
-- ---- 已交付 2 条 ----
(21, 50, 4, 5,  3, 'AM', -27, 35, 2, '宝宝两岁', 1, 20, 3, '加选 3 张，每张 30 元，线下已付',
 '网盘', 'https://pan.example.com/s/abc123', '7k2m', NULL, NULL, '成片已上传，保留 30 天', NULL, NULL, NULL, NULL, NULL, NULL, NULL),
(22, 50, 7, 10, 5, 'PM', -34, 42, 1, '工牌用', 0, 4, 0, NULL,
 '到店领取', NULL, NULL, NULL, NULL, '已到店取件并签字', NULL, NULL, NULL, NULL, NULL, NULL, NULL),
-- ---- 已评价 8 条（对应 8 条评价）----
(23, 60, 1, 1,  1, 'AM', -45, 53, 1, NULL, 1, 12, 2, '加选 2 张，每张 30 元',
 '网盘', 'https://pan.example.com/s/xk91', 'q3d8', NULL, NULL, '成片已上传', NULL, NULL, NULL, 5, 5,
 '摄影师很专业，引导自然，成片比预期好。', NULL),
(24, 60, 2, 3,  2, 'AM', -52, 60, 2, NULL, 1, 30, 5, '加选 5 张，每张 30 元',
 '网盘', 'https://pan.example.com/s/mz07', 'p1v5', NULL, NULL, '成片已上传', NULL, NULL, NULL, 5, 4,
 '整体满意，就是等片时间略长。', '感谢反馈，我们已优化修图排期。'),
(25, 60, 3, 5,  3, 'PM', -60, 68, 2, NULL, 1, 20, 0, NULL,
 '快递', NULL, NULL, '顺丰速运', 'SF1234567890', '已寄出，注意查收', NULL, NULL, NULL, 4, 5,
 '宝宝全程很开心，摄影师很有耐心。', NULL),
(26, 60, 4, 11, 4, 'AM', -68, 76, 4, NULL, 1, 24, 4, '加选 4 张，每张 30 元',
 '网盘', 'https://pan.example.com/s/ty66', 'w9x2', NULL, NULL, '成片已上传', NULL, NULL, NULL, 5, 5,
 '四个人的合拍很难协调，摄影师处理得很好。', NULL),
(27, 60, 5, 2,  2, 'PM', -75, 83, 1, NULL, 1, 16, 0, NULL,
 '网盘', 'https://pan.example.com/s/hq28', 'z4r7', NULL, NULL, '成片已上传', NULL, NULL, NULL, 4, 4,
 '风格符合预期，沟通顺畅。', '谢谢支持，期待下次合作。'),
(28, 60, 6, 7,  1, 'AM', -83, 91, 2, NULL, 1, 18, 0, NULL,
 '到店领取', NULL, NULL, NULL, NULL, '已到店取件', NULL, NULL, NULL, 5, 5,
 '夜景效果很好，朋友都问在哪里拍的。', NULL),
(29, 60, 7, 4,  3, 'AM', -90, 98, 2, NULL, 1, 40, 8, '加选 8 张，每张 30 元',
 '快递', NULL, NULL, '顺丰速运', 'SF9876543210', '已寄出', NULL, NULL, NULL, 5, 4,
 '婚纱照很满意，妆造也很用心。', NULL),
(30, 60, 8, 12, 5, 'PM', -97, 105, 1, NULL, 1, 12, 0, NULL,
 '网盘', 'https://pan.example.com/s/bn44', 'c6h1', NULL, NULL, '成片已上传', NULL, NULL, NULL, 4, 5,
 '学士服拍得很有纪念意义。', NULL),
-- ---- 已驳回 2 条（档期已释放，仍可被他人预约）----
(31, 90, 6, 6, 2, 'AM', 12, 3, 4, '全家四口', 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
 '所选时段摄影师已有安排，建议改约下午或更换摄影师', NULL, NULL, NULL, NULL),
(32, 90, 8, 8, 4, 'PM', 20, 4, 2, '想拍夜景', 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
 '信息不完整，请补充拍摄人数与联系方式', NULL, NULL, NULL, NULL),
-- ---- 已取消 2 条（档期已释放）----
(33, 91, 2, 2, 4, 'PM', -20, 25, 1, '胶片质感', 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
 'CUSTOMER', '个人行程冲突，提前取消', NULL, NULL, NULL, NULL, NULL),
(34, 91, 5, 8, 1, 'AM',   8,  6, 2, '夜景',     0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
 'ADMIN', '客户临时变更，经沟通由门店取消', NULL, NULL, NULL, NULL, NULL);

-- ---- 生成订单：关联客户档案、套餐、类型、摄影师与档期，写入快照字段 ----
--      下单时刻在派生表里按 seq 派生（9:00-19:59 之间分散），
--      避免 34 条订单的时分秒完全相同、订单号看起来像批量生成。
INSERT INTO `booking_order`
(`order_no`, `user_id`, `profile_id`, `package_id`,
 `pkg_name`, `pkg_category`, `pkg_price`, `pkg_deposit`, `outfit_count`, `retouch_count`, `negative_count`,
 `slot_id`, `photographer_id`,
 `shoot_date`, `period`, `start_time`, `end_time`, `photographer_name`,
 `contact_name`, `contact_phone`, `people_count`, `customer_remark`,
 `status`, `audit_by`, `audit_time`, `audit_remark`, `reject_reason`,
 `cancel_reason`, `cancel_by_role`, `cancel_time`,
 `selected_count`, `extra_count`, `extra_fee_desc`,
 `delivery_type`, `delivery_link`, `delivery_code`, `express_company`, `express_no`, `delivery_remark`, `delivery_time`,
 `deposit_status`, `deposit_amount`, `deposit_remark`,
 `create_time`)
SELECT
  CONCAT('PS', DATE_FORMAT(p.create_time, '%Y%m%d%H%i%s'), LPAD(p.seq, 4, '0')),
  pr.user_id,
  p.profile_id,
  p.package_id,
  pkg.name,
  cat.name,
  pkg.price,
  pkg.deposit,
  pkg.outfit_count,
  pkg.retouch_count,
  pkg.negative_count,
  s.id,
  p.photographer_id,
  s.shoot_date,
  s.period,
  s.start_time,
  s.end_time,
  ph.name,
  pr.name,
  pr.phone,
  p.people_count,
  p.customer_remark,
  p.status,
  CASE WHEN p.status IN (20, 30, 40, 50, 60, 90) THEN 1 ELSE NULL END,
  CASE WHEN p.status IN (20, 30, 40, 50, 60, 90)
       THEN DATE_ADD(p.create_time, INTERVAL 1 DAY) ELSE NULL END,
  CASE WHEN p.status IN (20, 30, 40, 50, 60) THEN '资料齐全，档期可安排' ELSE NULL END,
  p.reject_reason,
  p.cancel_reason,
  p.cancel_by_role,
  CASE WHEN p.status = 91
       THEN DATE_ADD(p.create_time, INTERVAL 2 DAY) ELSE NULL END,
  p.selected_count,
  COALESCE(p.extra_count, 0),
  p.extra_fee_desc,
  p.delivery_type,
  p.delivery_link,
  p.delivery_code,
  p.express_company,
  p.express_no,
  p.delivery_remark,
  CASE WHEN p.status IN (50, 60)
       THEN DATE_ADD(TIMESTAMP(s.shoot_date, '15:00:00'), INTERVAL 7 DAY) ELSE NULL END,
  p.deposit_status,
  CASE WHEN p.deposit_status = 1 THEN pkg.deposit ELSE 0.00 END,
  CASE WHEN p.deposit_status = 1 THEN '门店现场收取，已开具收据' ELSE NULL END,
  p.create_time
FROM (
    SELECT q.*,
           TIMESTAMP(DATE(DATE_SUB(@now, INTERVAL q.create_ago DAY)),
                     MAKETIME(9 + (q.seq % 11), (q.seq * 7) % 60, (q.seq * 13) % 60)) AS create_time
    FROM `tmp_order_plan` q
) p
JOIN `customer_profile` pr ON pr.id = p.profile_id
JOIN `photo_package` pkg    ON pkg.id = p.package_id
JOIN `package_category` cat ON cat.id = pkg.category_id
JOIN `photographer` ph      ON ph.id = p.photographer_id
JOIN `schedule_slot` s      ON s.shoot_date = DATE_ADD(CURDATE(), INTERVAL p.day_offset DAY)
                           AND s.period = p.period
                           AND s.photographer_id = p.photographer_id
ORDER BY p.seq;

-- ---- 建立「计划序号 -> 订单 id」的映射，供后续日志与评价使用 ----
DROP TEMPORARY TABLE IF EXISTS `tmp_order_link`;
CREATE TEMPORARY TABLE `tmp_order_link` (
  `seq`      INT    NOT NULL PRIMARY KEY,
  `order_id` BIGINT NOT NULL
) ENGINE=InnoDB;

INSERT INTO `tmp_order_link` (`seq`, `order_id`)
SELECT p.seq, o.id
FROM `tmp_order_plan` p
JOIN `schedule_slot` s ON s.shoot_date = DATE_ADD(CURDATE(), INTERVAL p.day_offset DAY)
                      AND s.period = p.period
                      AND s.photographer_id = p.photographer_id
JOIN `booking_order` o ON o.slot_id = s.id;

-- ---- 占用档期：有效订单（10/20/30/40/50/60）占用，驳回与取消（90/91）释放 ----
UPDATE `schedule_slot` s
JOIN `booking_order` o ON o.slot_id = s.id
SET s.status = 1, s.order_id = o.id, s.version = s.version + 1
WHERE o.status IN (10, 20, 30, 40, 50, 60);

UPDATE `schedule_slot` s
JOIN `booking_order` o ON o.slot_id = s.id
SET s.status = 0, s.order_id = NULL, s.version = s.version + 1,
    s.remark = CONCAT('订单 ', o.order_no, ' 已释放')
WHERE o.status IN (90, 91);

-- ---- 停用档期：三种原因各举一例（PRD 8.2 备注要求记录原因）----
UPDATE `schedule_slot` SET status = 2, remark = '门店休息'
WHERE shoot_date = DATE_ADD(CURDATE(), INTERVAL 13 DAY);

UPDATE `schedule_slot` SET status = 2, remark = '摄影师休假'
WHERE shoot_date = DATE_ADD(CURDATE(), INTERVAL 2 DAY) AND photographer_id = 5;

UPDATE `schedule_slot` SET status = 2, remark = '设备检修'
WHERE shoot_date = DATE_ADD(CURDATE(), INTERVAL 17 DAY) AND photographer_id = 3 AND period = 'AM';

-- ===========================================================================
-- 9. 订单状态日志（只增不改；按状态机逐个事件补齐）
-- ===========================================================================
-- 提交
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, NULL, 10, 'SUBMIT', o.user_id, 'CUSTOMER', '客户提交预约', o.create_time
FROM `booking_order` o;

-- 审核通过
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, 10, 20, 'APPROVE', o.audit_by, 'ADMIN', o.audit_remark, o.audit_time
FROM `booking_order` o
WHERE o.status IN (20, 30, 40, 50, 60);

-- 驳回
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, 10, 90, 'REJECT', o.audit_by, 'ADMIN', o.reject_reason, o.audit_time
FROM `booking_order` o
WHERE o.status = 90;

-- 取消
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, 10, 91, 'CANCEL',
       CASE WHEN o.cancel_by_role = 'ADMIN' THEN 1 ELSE o.user_id END,
       o.cancel_by_role, o.cancel_reason, o.cancel_time
FROM `booking_order` o
WHERE o.status = 91;

-- 标记已拍摄
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, 20, 30, 'SHOOT', 1, 'ADMIN', '标记已拍摄', TIMESTAMP(o.shoot_date, o.start_time)
FROM `booking_order` o
WHERE o.status IN (30, 40, 50, 60);

-- 选片登记
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, 30, 40, 'SELECT', 1, 'ADMIN',
       CONCAT('选片 ', o.selected_count, ' 张',
              CASE WHEN o.extra_count > 0 THEN CONCAT('，加选 ', o.extra_count, ' 张') ELSE '' END),
       DATE_ADD(TIMESTAMP(o.shoot_date, '10:00:00'), INTERVAL 3 DAY)
FROM `booking_order` o
WHERE o.status IN (40, 50, 60);

-- 交付登记
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, 40, 50, 'DELIVER', 1, 'ADMIN', CONCAT('交付方式：', o.delivery_type), o.delivery_time
FROM `booking_order` o
WHERE o.status IN (50, 60);

-- 客户评价
INSERT INTO `order_status_log`
(`order_id`, `from_status`, `to_status`, `event`, `operator_id`, `operator_role`, `remark`, `create_time`)
SELECT o.id, 50, 60, 'REVIEW', o.user_id, 'CUSTOMER', '客户提交评价',
       DATE_ADD(TIMESTAMP(o.shoot_date, '20:00:00'), INTERVAL 9 DAY)
FROM `booking_order` o
WHERE o.status = 60;

-- ===========================================================================
-- 10. 评价（8 条，对应 8 条「已评价」订单）
-- ===========================================================================
INSERT INTO `review`
(`order_id`, `user_id`, `package_id`, `photographer_id`, `shoot_score`, `service_score`, `content`,
 `is_visible`, `hide_reason`, `reply`, `reply_time`, `create_time`)
SELECT o.id, o.user_id, o.package_id, o.photographer_id,
       p.review_shoot, p.review_service, p.review_content, 1, NULL, p.review_reply,
       CASE WHEN p.review_reply IS NULL THEN NULL
            ELSE DATE_ADD(TIMESTAMP(o.shoot_date, '20:00:00'), INTERVAL 11 DAY) END,
       DATE_ADD(TIMESTAMP(o.shoot_date, '20:00:00'), INTERVAL 9 DAY)
FROM `booking_order` o
JOIN `tmp_order_link` l ON l.order_id = o.id
JOIN `tmp_order_plan` p ON p.seq = l.seq
WHERE o.status = 60;

-- ===========================================================================
-- 11. 沟通备注（14 条；线下客户 9-12 必须有记录）
-- ===========================================================================
INSERT INTO `communication_note` (`profile_id`, `order_id`, `channel`, `content`, `admin_id`) VALUES
(1,  NULL, 2, '微信咨询个人写真档期，告知可预约次日起 30 天内档期。',                     1),
(2,  NULL, 1, '电话确认宝宝年龄与拍摄时间，建议预约上午档期，孩子状态更好。',           1),
(3,  NULL, 2, '客户询问黄昏逆光的最佳时段，建议预约下午档期并提前 15 分钟到店。',       1),
(4,  NULL, 3, '到店试穿婚纱并沟通妆造方案，客户对妆造要求较高，已安排温以宁负责。',     1),
(5,  NULL, 2, '微信沟通胶片风格样片，客户确认偏好低饱和色调。',                         1),
(6,  NULL, 1, '电话确认夜景拍摄地点，因施工需调整至备选街区。',                         1),
(7,  NULL, 2, '客户希望带宠物入镜，已告知需自备牵引绳并注意安全。',                     1),
(8,  NULL, 3, '到店咨询全家福套餐，确认四人入镜与服装套数。',                           1),
(9,  NULL, 3, '线下到店咨询证件形象照，预算 200 元以内，推荐套餐 9，已报价 129 元。',   1),
(9,  NULL, 1, '回访电话：客户暂时不需要拍摄，保留档案待后续联系。',                     1),
(10, NULL, 3, '朋友推荐到店咨询个人写真，客户尚未注册账号，已建线下档案。',             1),
(10, NULL, 2, '微信发送套餐介绍与样片，客户表示下月再决定。',                           1),
(11, NULL, 3, '到店咨询明年春季婚纱照，已介绍套餐 3 与套餐 4 的差异。',                 1),
(12, NULL, 1, '班级统一组织毕业合拍，需提前两周排期，已登记需求等待确认人数。',         1);

-- ===========================================================================
-- 12. 站内通知（P1，10 条，含未读）
-- ===========================================================================
INSERT INTO `notification` (`user_id`, `title`, `content`, `order_id`, `is_read`) VALUES
(2, '预约已提交',     '您的预约已提交，门店将在 24 小时内完成审核。',           NULL, 0),
(2, '档期提醒',       '您有一单预约将于明天开拍，请提前 15 分钟到店。',         NULL, 0),
(3, '预约已提交',     '您的预约已提交，门店将在 24 小时内完成审核。',           NULL, 0),
(4, '预约已提交',     '您的预约已提交，门店将在 24 小时内完成审核。',           NULL, 1),
(5, '预约已提交',     '您的预约已提交，门店将在 24 小时内完成审核。',           NULL, 0),
(6, '预约已确认',     '您的预约已通过审核，请按约定时间到店。',                 NULL, 1),
(7, '预约已确认',     '您的预约已通过审核，请按约定时间到店。',                 NULL, 1),
(8, '预约已确认',     '您的预约已通过审核，请按约定时间到店。',                 NULL, 0),
(7, '成片已上传',     '您的成片已上传至网盘，请在 30 天内下载保存。',           NULL, 1),
(9, '预约被驳回',     '您的预约未通过审核，原因见订单详情，可重新选择档期。',   NULL, 0);

-- ===========================================================================
-- 13. 轮播图（P2，供二期展示页）
-- ===========================================================================
INSERT INTO `banner` (`id`, `title`, `image`, `link_type`, `link_value`, `sort`, `status`) VALUES
(1, '光屿影像 · 十二月档期开放', '/uploads/demo/banner1.jpg', 'PACKAGE', '3',  10, 1),
(2, '个人写真 · 两人同行优惠',   '/uploads/demo/banner2.jpg', 'PACKAGE', '2',  20, 1),
(3, '毕业季 · 提前预约立减',     '/uploads/demo/banner3.jpg', 'PACKAGE', '11', 30, 1),
(4, '亲子家庭 · 记录成长瞬间',   '/uploads/demo/banner4.jpg', 'PACKAGE', '5',  40, 1),
(5, '证件形象照 · 职场新人专享', '/uploads/demo/banner5.jpg', 'PACKAGE', '9',  50, 1);

-- ===========================================================================
-- 14. 系统参数（P2）
-- ===========================================================================
INSERT INTO `sys_config` (`cfg_key`, `cfg_value`, `remark`) VALUES
('cancel_limit_hours', '48',                       '已确认订单可在线取消的最短提前小时数（Q4）'),
('bookable_days',      '30',                       '可预约窗口：次日起 N 天内（Q11）'),
('max_active_orders',  '3',                        '每个客户「待审核 + 已确认」合计上限（Q7）'),
('slot_am_start',      '09:00',                    '上午档期开始时间（Q1）'),
('slot_am_end',        '12:00',                    '上午档期结束时间（Q1）'),
('slot_pm_start',      '14:00',                    '下午档期开始时间（Q1）'),
('slot_pm_end',        '17:30',                    '下午档期结束时间（Q1）'),
('shop_name',          '光屿影像 · 摄影工作室预约管理系统', '门店名称（首页大标题，演示用虚构名称）'),
('shop_phone',         '0571-88880000',            '门店联系电话（演示用虚构号码）'),
('shop_address',       '杭州市西湖区文三路 199 号 3 层', '门店地址（演示用虚构地址）'),
('glass_enabled',      '1',                        '是否启用毛玻璃效果，0 时使用近不透明降级样式（Q19）');

-- ===========================================================================
-- 15. 清理临时表
-- ===========================================================================
DROP TEMPORARY TABLE IF EXISTS `tmp_order_link`;
DROP TEMPORARY TABLE IF EXISTS `tmp_order_plan`;

-- ===========================================================================
-- 16. 导入结果自检（对照 PRD 8.3 的初始化数据量要求）
-- ===========================================================================
SELECT '套餐类型' AS 项目, COUNT(*) AS 数量, '≥ 5'  AS 要求 FROM `package_category`
UNION ALL SELECT '套餐',       COUNT(*), '≥ 10' FROM `photo_package`
UNION ALL SELECT '样片',       COUNT(*), '≥ 40' FROM `sample_photo`
UNION ALL SELECT '摄影师',     COUNT(*), '≥ 4'  FROM `photographer`
UNION ALL SELECT '客户档案',   COUNT(*), '≥ 10' FROM `customer_profile`
UNION ALL SELECT '沟通备注',   COUNT(*), '含备注' FROM `communication_note`
UNION ALL SELECT '订单',       COUNT(*), '≥ 10' FROM `booking_order`
UNION ALL SELECT '评价',       COUNT(*), '≥ 8'  FROM `review`
UNION ALL SELECT '轮播图',     COUNT(*), '3-5'  FROM `banner`
UNION ALL SELECT '档期',       COUNT(*), '含未来 30 天' FROM `schedule_slot`
UNION ALL SELECT '未来 30 天档期', COUNT(*), '> 0' FROM `schedule_slot`
          WHERE shoot_date > CURDATE() AND shoot_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY);

SELECT `status` AS 订单状态, COUNT(*) AS 数量
FROM `booking_order` GROUP BY `status` ORDER BY `status`;

SELECT `status` AS 档期状态, COUNT(*) AS 数量
FROM `schedule_slot` GROUP BY `status` ORDER BY `status`;

-- ============================================================================
-- 演示数据导入完成。
-- 下一步：python scripts/gen-demo-images.py 生成 backend/uploads/demo/ 占位图
-- ============================================================================
