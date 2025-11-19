-- 为 device 表添加缺失的列
-- 注意：如果列已存在，这些语句会报错 "Duplicate column name"，可以安全忽略
-- 对于 MySQL 8.0+，可以使用 IF NOT EXISTS 语法

-- 添加 batch_id 列（如果不存在）
-- MySQL 8.0+ 语法：
-- ALTER TABLE device ADD COLUMN IF NOT EXISTS batch_id INT NULL DEFAULT NULL COMMENT '分区id，空为没有绑定分区';
-- MySQL 5.7 及以下版本，如果列已存在会报错，可以忽略：
ALTER TABLE device ADD COLUMN batch_id INT NULL DEFAULT NULL COMMENT '分区id，空为没有绑定分区';

-- 添加 fish_pasture_id 列
ALTER TABLE device ADD COLUMN fish_pasture_id INT NULL DEFAULT NULL COMMENT '鱼棚id，空为没有绑定鱼棚';

-- 添加 fish_pasture_batch_id 列
ALTER TABLE device ADD COLUMN fish_pasture_batch_id INT NULL DEFAULT NULL COMMENT '鱼分区id，空为没有绑定鱼分区';

-- 添加 address 列
ALTER TABLE device ADD COLUMN address VARCHAR(255) NULL DEFAULT NULL COMMENT '区块地址';

-- 添加 sensorType 列
ALTER TABLE device ADD COLUMN sensorType VARCHAR(10) NULL DEFAULT NULL COMMENT '传感器序号';

-- 添加 sensor_command 列
ALTER TABLE device ADD COLUMN sensor_command VARCHAR(255) NULL DEFAULT NULL COMMENT '传感器指令';

