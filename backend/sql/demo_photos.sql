-- 拾光约拍 演示图片回填脚本（需先执行 init + seed_more_data）
-- 图片来源：Lorem Picsum（Unsplash 免费可商用），已本地化到 frontend/public/demo/p0-47.jpg
-- 用法：mysql -uroot -p --default-character-set=utf8mb4 shiguang_photo_db < sql/demo_photos.sql

USE shiguang_photo_db;

-- ============================================================
-- 一、摄影师封面与作品集：31 位摄影师各 1 张封面 + 4 张代表作
--    用 id 偏移错开，保证不同摄影师的图组合不同
-- ============================================================
UPDATE photographer_profiles SET
  cover_url = CONCAT('/demo/p', (id * 7) % 48, '.jpg'),
  portfolio_urls = JSON_ARRAY(
    CONCAT('/demo/p', (id * 7 + 1) % 48, '.jpg'),
    CONCAT('/demo/p', (id * 7 + 2) % 48, '.jpg'),
    CONCAT('/demo/p', (id * 7 + 3) % 48, '.jpg'),
    CONCAT('/demo/p', (id * 7 + 4) % 48, '.jpg')
  )
WHERE deleted = 0;

-- ============================================================
-- 二、订单照片演示数据：让选片台 / 验收页有图
--    file_info 为演示元数据；preview_url 指向本地演示图（真实环境应为后端水印图）
-- ============================================================
INSERT INTO file_info (original_name, stored_name, file_category, relative_url, file_path, file_size, content_type, uploader_id)
SELECT
  CONCAT('demo-', n, '.jpg'),
  CONCAT('demo-', n, '.jpg'),
  'ORDER_PHOTO',
  CONCAT('/demo/p', n, '.jpg'),
  CONCAT('/demo/p', n, '.jpg'),
  120000,
  'image/jpeg',
  2
FROM (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3) t
WHERE NOT EXISTS (SELECT 1 FROM file_info f WHERE f.stored_name = CONCAT('demo-', t.n, '.jpg'));

-- 底片（RAW）：选片中 / 精修中 / 返修中 的订单各 8 张
INSERT INTO order_photos (order_id, photo_type, parent_raw_id, original_file_id, preview_url, is_selected, revision_round, sort_order)
WITH RECURSIVE s AS (SELECT 0 AS n UNION ALL SELECT n + 1 FROM s WHERE n < 7)
SELECT
  o.id,
  'RAW',
  NULL,
  (SELECT id FROM file_info WHERE stored_name = 'demo-0.jpg' LIMIT 1),
  CONCAT('/demo/p', (o.id * 3 + s.n) % 48, '.jpg'),
  0,
  1,
  s.n
FROM shoot_orders o
JOIN s
WHERE o.order_no LIKE 'SGM%'
  AND o.order_status IN ('SELECTING', 'RETOUCHING', 'REVISION_REQUESTED');

-- 精修成片（RETOUCHED）：待验收 / 返修中 的订单各 6 张
INSERT INTO order_photos (order_id, photo_type, parent_raw_id, original_file_id, preview_url, is_selected, revision_round, sort_order)
WITH RECURSIVE s AS (SELECT 0 AS n UNION ALL SELECT n + 1 FROM s WHERE n < 5)
SELECT
  o.id,
  'RETOUCHED',
  (SELECT p.id FROM order_photos p WHERE p.order_id = o.id AND p.photo_type = 'RAW' ORDER BY p.sort_order LIMIT 1),
  (SELECT id FROM file_info WHERE stored_name = 'demo-1.jpg' LIMIT 1),
  CONCAT('/demo/p', (o.id * 5 + s.n + 20) % 48, '.jpg'),
  1,
  1,
  s.n
FROM shoot_orders o
JOIN s
WHERE o.order_no LIKE 'SGM%'
  AND o.order_status IN ('PENDING_ACCEPTANCE', 'REVISION_REQUESTED');