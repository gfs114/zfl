-- 拾光约拍 大批量演示数据扩充脚本（MySQL 8.0+）
-- 前置：已执行 init_shiguang_photo.sql（seed_demo_data.sql 可执行可不执行，本脚本与其兼容）
-- 用法：mysql -uroot -p shiguang_photo_db < sql/seed_more_data.sql
-- 规模：30 摄影师 / 50 客户 / 84 套餐 / 约 3700 档期 / 120 订单（12 态全覆盖）/ 约 400 日志 / 36 评价 / 12 纠纷
-- 约定：新账号密码统一 123456（与 seed_demo_data.sql 同一 BCrypt 哈希）
-- 设计：全部数据由递归 CTE 按序号确定性生成，重复执行前需先执行文末的清理段或手工清表

USE shiguang_photo_db;

-- ============================================================
-- 一、用户：摄影师 photo04-photo33（id 100-129）、客户 client03-client52（id 200-249）
-- ============================================================
INSERT INTO sys_user (id, username, password, nickname, phone, status)
WITH RECURSIVE seq AS (SELECT 0 AS k UNION ALL SELECT k + 1 FROM seq WHERE k < 29)
SELECT
  100 + k,
  CONCAT('photo', LPAD(4 + k, 2, '0')),
  '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e',
  CONCAT(
    ELT(1 + (k % 10), '林', '陈', '苏', '沈', '顾', '江', '周', '许', '陆', '方'),
    ELT(1 + ((k + 3) % 8), '深', '屿', '禾', '念', '乔', '黎', '湛', '苒'),
    ELT(1 + (k % 4), '摄影', '写真馆', '影像', '照相馆')
  ),
  CONCAT('139', LPAD(2000 + k, 8, '0')),
  1
FROM seq;

INSERT INTO sys_user (id, username, password, nickname, phone, status)
WITH RECURSIVE seq AS (SELECT 0 AS k UNION ALL SELECT k + 1 FROM seq WHERE k < 49)
SELECT
  200 + k,
  CONCAT('client', LPAD(3 + k, 2, '0')),
  '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e',
  CONCAT(
    ELT(1 + (k % 10), '林', '陈', '苏', '沈', '顾', '江', '周', '许', '陆', '方'),
    ELT(1 + ((k + 5) % 8), '小', '晓', '亦', '子', '之', '若', '沐', '一'),
    ELT(1 + (k % 6), '晨', '曦', '岚', '禾', '舟', '棠')
  ),
  CONCAT('138', LPAD(3000 + k, 8, '0')),
  1
FROM seq;

-- 角色关联（只处理本脚本新增的账号，不影响原有账号）
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.role_code = 'ROLE_PHOTOGRAPHER'
WHERE u.id BETWEEN 100 AND 129;
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.role_code = 'ROLE_USER'
WHERE u.id BETWEEN 200 AND 249;

-- ============================================================
-- 二、摄影师档案（id 4-33）：25 位已通过 + 3 位已通过但少单 + 1 待审 + 1 驳回
-- ============================================================
INSERT INTO photographer_profiles (id, user_id, city, style_tags, bio, equipment_desc, audit_status, completed_orders, avg_rating, credit_score)
WITH RECURSIVE seq AS (SELECT 0 AS k UNION ALL SELECT k + 1 FROM seq WHERE k < 29)
SELECT
  4 + k,
  100 + k,
  ELT(1 + (k % 3), '福州', '厦门', '杭州'),
  CONCAT(
    ELT(1 + (k % 6), '日系', '胶片', '情绪', '古风', '毕业季', '情侣'),
    ',',
    ELT(1 + ((k + 2) % 6), '日系', '胶片', '情绪', '古风', '毕业季', '情侣')
  ),
  ELT(1 + (k % 6),
    '六年独立摄影，擅长自然光与故事感构图，约拍全程透明可追踪。',
    '前影楼总监单飞，擅长引导素人情绪，出片率高。',
    '专注胶片质感与黄昏光影，每组作品都有统一色调叙事。',
    '高校摄影协会出身，毕业照/校园纪实经验丰富。',
    '汉服同袍转职业摄影，国风造景与妆造建议一并提供。',
    '情侣与闺蜜照专精，擅长抓拍自然互动瞬间。'
  ),
  ELT(1 + (k % 5),
    'Sony A7M4 + 35mm F1.4 GM',
    'Canon R6 + 24-70mm F2.8',
    'Nikon Z7II + 85mm F1.8',
    'Fujifilm X-T5 + 56mm F1.2',
    'Sony A7C2 + 50mm F1.2 GM'
  ),
  CASE WHEN k = 28 THEN 0 WHEN k = 29 THEN 2 ELSE 1 END,
  0, 5.00, 100
FROM seq;

-- ============================================================
-- 三、套餐（id 7-90）：每位新摄影师 3 个，审核状态以已通过为主，混入待审/驳回/下架
-- ============================================================
INSERT INTO photo_packages (id, photographer_id, title, style_tag, price, duration_hours, raw_photo_count, retouch_count, extra_photo_price, max_revision_times, description, audit_status)
WITH RECURSIVE seq AS (SELECT 0 AS k UNION ALL SELECT k + 1 FROM seq WHERE k < 83)
SELECT
  7 + k,
  4 + (k DIV 3),
  CONCAT(
    ELT(1 + (k % 6), '日系', '胶片', '情绪', '古风', '毕业季', '情侣'),
    '·',
    ELT(1 + ((k DIV 2) % 6), '海边', '园林', '校园', '老街', '天台', '草地'),
    ELT(1 + (k % 3), '写真', '跟拍', '双人纪实')
  ),
  ELT(1 + (k % 6), '日系', '胶片', '情绪', '古风', '毕业季', '情侣'),
  199 + (k * 37) % 700,
  1.5 + (k % 3) * 0.5,
  40 + (k % 4) * 20,
  6 + (k % 3) * 3,
  15 + (k % 4) * 5,
  2 + (k % 2),
  '含造型引导与多场景拍摄，底片全送，精修张数与返修次数见套餐说明。',
  CASE WHEN k % 17 = 0 THEN 0 WHEN k % 23 = 0 THEN 2 WHEN k % 29 = 0 THEN 3 ELSE 1 END
FROM seq;

-- ============================================================
-- 四、档期：审核通过的摄影师 × 过去 30 天至未来 29 天 × 上午/下午
--    每周一惯例不可约（BLOCKED）；INSERT IGNORE 与已有档期兼容
-- ============================================================
INSERT IGNORE INTO booking_slots (photographer_id, shoot_date, time_slot, slot_status)
WITH RECURSIVE d AS (SELECT -45 AS n UNION ALL SELECT n + 1 FROM d WHERE n < 45)
SELECT
  p.id,
  CURDATE() + INTERVAL d.n DAY,
  ts.slot,
  CASE WHEN (p.id + d.n) % 7 = 0 THEN 'BLOCKED' ELSE 'AVAILABLE' END
FROM photographer_profiles p
JOIN d
CROSS JOIN (SELECT 'MORNING' AS slot UNION ALL SELECT 'AFTERNOON') ts
WHERE p.audit_status = 1;

-- ============================================================
-- 五、订单 120 张（SGM000001 起）：12 态全覆盖，摄影师 1-28 轮转
--    分布：COMPLETED 40% / CANCELLED 10% / 其余十态各 5%
-- ============================================================
INSERT INTO shoot_orders (
  order_no, client_id, photographer_id, package_id, slot_id, shoot_date, time_slot,
  shoot_location, client_note, base_amount, included_retouch_count, extra_photo_price,
  selected_retouch_count, extra_retouch_count, extra_fee, total_amount,
  pay_status, order_status, max_revision_times, completed_at, created_at
)
WITH RECURSIVE seq AS (SELECT 1 AS k UNION ALL SELECT k + 1 FROM seq WHERE k < 120)
SELECT
  CONCAT('SGM', LPAD(t.k, 6, '0')),
  200 + (t.k % 50),
  t.pid,
  t.pkg_id,
  (SELECT s.id FROM booking_slots s
   WHERE s.photographer_id = t.pid AND s.shoot_date = t.shoot_date AND s.time_slot = t.time_slot
   LIMIT 1),
  t.shoot_date,
  t.time_slot,
  ELT(1 + (t.k % 8),
    '福州烟台山历史风貌区', '福州三坊七巷', '厦门鼓浪屿', '厦门园博苑',
    '杭州西湖苏堤', '杭州良渚文化村', '福建师范大学旗山校区', '闽江公园北园'),
  ELT(1 + (t.k % 6),
    '想要日系胶片感，下午逆光。',
    '毕业照，宿舍四人合影为主。',
    '汉服自备，希望园林取景。',
    '情侣三周年纪念日跟拍。',
    '情绪风，暗调为主。',
    '家庭亲子照，带一位老人。'),
  pk.price,
  pk.retouch_count,
  pk.extra_photo_price,
  CASE WHEN t.st IN ('COMPLETED', 'PENDING_ACCEPTANCE', 'REVISION_REQUESTED') THEN pk.retouch_count ELSE 0 END,
  CASE WHEN t.st = 'COMPLETED' AND t.k % 5 = 0 THEN 2 ELSE 0 END,
  CASE WHEN t.st = 'COMPLETED' AND t.k % 5 = 0 THEN pk.extra_photo_price * 2 ELSE 0 END,
  pk.price + CASE WHEN t.st = 'COMPLETED' AND t.k % 5 = 0 THEN pk.extra_photo_price * 2 ELSE 0 END,
  CASE t.st
    WHEN 'PENDING_PAY' THEN 'UNPAID'
    WHEN 'CANCELLED' THEN 'REFUNDED'
    WHEN 'COMPLETED' THEN 'SETTLED'
    WHEN 'ARBITRATED_REFUND' THEN 'REFUNDED'
    ELSE 'ESCROWED'
  END,
  t.st,
  pk.max_revision_times,
  CASE WHEN t.st = 'COMPLETED' THEN t.created_at + INTERVAL 6 HOUR END,
  t.created_at
FROM (
  SELECT
    k,
    1 + (k % 28) AS pid,
    CASE WHEN 1 + (k % 28) <= 3
      THEN ((1 + (k % 28)) - 1) * 2 + 1 + (k % 2)
      ELSE 7 + ((1 + (k % 28)) - 4) * 3 + (k % 3)
    END AS pkg_id,
    CASE (k % 20)
      WHEN 8 THEN 'PENDING_PAY'
      WHEN 9 THEN 'PENDING_ACCEPT'
      WHEN 10 THEN 'ACCEPTED'
      WHEN 11 THEN 'SHOT_DONE'
      WHEN 12 THEN 'SELECTING'
      WHEN 13 THEN 'RETOUCHING'
      WHEN 14 THEN 'PENDING_ACCEPTANCE'
      WHEN 15 THEN 'REVISION_REQUESTED'
      WHEN 16 THEN 'CANCELLED'
      WHEN 17 THEN 'CANCELLED'
      WHEN 18 THEN 'DISPUTED'
      WHEN 19 THEN 'ARBITRATED_REFUND'
      ELSE 'COMPLETED'
    END AS st,
    IF(k % 2 = 0, 'MORNING', 'AFTERNOON') AS time_slot,
    -- 完结/取消/仲裁类用过去日期，进行态用未来日期，同摄影师订单按周错开
    CURDATE() + INTERVAL (
      CASE WHEN (k % 20) IN (0,1,2,3,4,5,6,7,16,17,19)
        THEN -(1 + (k % 17) + 7 * (k DIV 30))
        ELSE 3 + (k % 17) + 7 * (k DIV 30)
      END
    ) DAY AS shoot_date,
    CURDATE() - INTERVAL (k % 10) DAY AS created_at
  FROM seq
) t
JOIN photo_packages pk ON pk.id = t.pkg_id;

-- 档期联动：订单占用 → LOCKED；已取消订单 → 释档回 AVAILABLE
UPDATE booking_slots s JOIN shoot_orders o ON o.slot_id = s.id
SET s.slot_status = 'LOCKED', s.order_id = o.id
WHERE o.order_no LIKE 'SGM%';
UPDATE booking_slots s JOIN shoot_orders o ON o.slot_id = s.id
SET s.slot_status = 'AVAILABLE', s.order_id = NULL
WHERE o.order_no LIKE 'SGM%' AND o.order_status = 'CANCELLED';

-- ============================================================
-- 六、状态流转日志：每单 2-4 条，与订单当前状态自洽
-- ============================================================
-- 所有订单：创建
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark, created_at)
SELECT o.id, NULL, 'PENDING_PAY', o.client_id, 'USER', '客户下单并锁定档期', o.created_at
FROM shoot_orders o WHERE o.order_no LIKE 'SGM%';

-- 已支付订单：托管支付
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark, created_at)
SELECT o.id, 'PENDING_PAY', 'PENDING_ACCEPT', o.client_id, 'USER', '客户完成模拟托管支付', o.created_at + INTERVAL 20 MINUTE
FROM shoot_orders o WHERE o.order_no LIKE 'SGM%' AND o.order_status <> 'PENDING_PAY';

-- 摄影师已接单的订单（含后续一切状态与纠纷/仲裁）
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark, created_at)
SELECT o.id, 'PENDING_ACCEPT', 'ACCEPTED', o.photographer_id, 'PHOTOGRAPHER', '摄影师接单', o.created_at + INTERVAL 2 HOUR
FROM shoot_orders o
WHERE o.order_no LIKE 'SGM%'
  AND o.order_status NOT IN ('PENDING_PAY', 'PENDING_ACCEPT', 'CANCELLED');

-- 终态补充：已完成 / 已取消 / 仲裁退款
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark, created_at)
SELECT o.id, 'PENDING_ACCEPTANCE', 'COMPLETED', o.client_id, 'USER', '客户确认验收，订单结算完成', o.completed_at
FROM shoot_orders o WHERE o.order_no LIKE 'SGM%' AND o.order_status = 'COMPLETED';

INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark, created_at)
SELECT o.id, 'PENDING_ACCEPT', 'CANCELLED', o.client_id, 'USER', '客户取消订单，档期已释放', o.created_at + INTERVAL 3 HOUR
FROM shoot_orders o WHERE o.order_no LIKE 'SGM%' AND o.order_status = 'CANCELLED';

INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark, created_at)
SELECT o.id, 'DISPUTED', 'ARBITRATED_REFUND', 1, 'ADMIN', '平台仲裁：支持客户退款诉求', o.created_at + INTERVAL 2 DAY
FROM shoot_orders o WHERE o.order_no LIKE 'SGM%' AND o.order_status = 'ARBITRATED_REFUND';

-- ============================================================
-- 七、评价：已完成订单的 3/4 有评价（口碑墙数据源）
-- ============================================================
INSERT INTO order_reviews (order_id, client_id, photographer_id, rating, tags, content, created_at)
SELECT
  o.id,
  o.client_id,
  o.photographer_id,
  4 + (o.id % 2),
  ELT(1 + (o.id % 6), '出片快,会引导', '构图好,色调稳', '沟通顺畅', '守时,专业', '氛围感强', '精修细致'),
  ELT(1 + (o.id % 8),
    '全程体验很好，摄影师会引导动作，成片比预期还好看。',
    '选片平台很方便，水印预览清楚，验收后原图下载也快。',
    '黄昏那组照片绝了，朋友都说想约同一位摄影师。',
    '毕业照拍得很自然，宿舍四人都满意，推荐。',
    '返修一次就到位了，态度好效率高。',
    '园林取景很有想法，汉服照出片率很高。',
    '档期有点难抢，但绝对值得，已经约了下一组。',
    '精修色调统一，皮肤质感保留得很好，不假面。'),
  COALESCE(o.completed_at, o.created_at)
FROM shoot_orders o
WHERE o.order_no LIKE 'SGM%' AND o.order_status = 'COMPLETED' AND o.id % 4 != 0;

-- ============================================================
-- 八、纠纷：DISPUTED → 待仲裁；ARBITRATED_REFUND → 已结案（含退款与信用扣减）
-- ============================================================
INSERT INTO order_disputes (order_id, applicant_id, applicant_role, reason_type, description, dispute_status)
SELECT
  o.id,
  o.client_id,
  'USER',
  ELT(1 + (o.id % 3), 'NO_SHOW', 'DELIVERY_DELAY', 'QUALITY'),
  ELT(1 + (o.id % 3),
    '约定拍摄日摄影师未提前沟通即爽约，申请退款。',
    '精修交付已超约定时限三天，多次催告无果。',
    '成片与套餐描述差异较大，构图与色调均不符合约定风格。'),
  'OPEN'
FROM shoot_orders o WHERE o.order_no LIKE 'SGM%' AND o.order_status = 'DISPUTED';

INSERT INTO order_disputes (order_id, applicant_id, applicant_role, reason_type, description, evidence_urls, dispute_status, refund_amount, credit_penalty, arbitration_result, handler_admin_id, handled_at)
SELECT
  o.id,
  o.client_id,
  'USER',
  'DELIVERY_DELAY',
  '摄影师逾期交付且沟通消极，申请平台介入。',
  JSON_ARRAY('/uploads/evidence/chat-record.png'),
  'CLOSED',
  o.total_amount,
  10,
  '平台裁定：摄影师逾期交付属实，支持全额退款，扣除信用分 10 分，档期已释放。',
  1,
  o.created_at + INTERVAL 2 DAY
FROM shoot_orders o WHERE o.order_no LIKE 'SGM%' AND o.order_status = 'ARBITRATED_REFUND';

-- ============================================================
-- 九、摄影师统计回填：成交单数与平均评分按真实订单/评价聚合
-- ============================================================
UPDATE photographer_profiles p SET
  completed_orders = (SELECT COUNT(*) FROM shoot_orders o WHERE o.photographer_id = p.id AND o.order_status = 'COMPLETED'),
  avg_rating = COALESCE(
    (SELECT ROUND(AVG(r.rating), 2) FROM order_reviews r WHERE r.photographer_id = p.id),
    5.00
  );

-- ============================================================
-- 清理段（需要重跑本脚本时，先取消注释执行以下语句）
-- ============================================================
-- DELETE FROM order_disputes WHERE order_id IN (SELECT id FROM shoot_orders WHERE order_no LIKE 'SGM%');
-- DELETE FROM order_reviews WHERE order_id IN (SELECT id FROM shoot_orders WHERE order_no LIKE 'SGM%');
-- DELETE FROM order_status_logs WHERE order_id IN (SELECT id FROM shoot_orders WHERE order_no LIKE 'SGM%');
-- UPDATE booking_slots SET slot_status='AVAILABLE', order_id=NULL WHERE order_id IN (SELECT id FROM shoot_orders WHERE order_no LIKE 'SGM%');
-- DELETE FROM shoot_orders WHERE order_no LIKE 'SGM%';
-- DELETE FROM booking_slots WHERE photographer_id BETWEEN 4 AND 31;
-- DELETE FROM photo_packages WHERE id BETWEEN 7 AND 90;
-- DELETE FROM photographer_profiles WHERE id BETWEEN 4 AND 33;
-- DELETE FROM sys_user_role WHERE user_id BETWEEN 100 AND 129 OR user_id BETWEEN 200 AND 249;
-- DELETE FROM sys_user WHERE id BETWEEN 100 AND 129 OR id BETWEEN 200 AND 249;