# 修复 "Unknown column 'batch_id' in 'field list'" 错误

## 问题描述

当登录游客账号并重新运行应用时，出现 SQL 错误：
```
Unknown column 'batch_id' in 'field list'
```

## 问题原因

`device` 表中缺少以下列：
- `batch_id` - 分区ID
- `fish_pasture_id` - 鱼棚ID
- `fish_pasture_batch_id` - 鱼分区ID
- `address` - 区块地址
- `sensorType` - 传感器序号
- `sensor_command` - 传感器指令

但代码中的 `Device` 实体类和查询语句都使用了这些列。

## 解决方案

### 方案1：执行 SQL 迁移脚本（推荐）

执行 `sql/migration_add_device_columns.sql` 文件中的 SQL 语句，为 `device` 表添加缺失的列：

```sql
-- 在数据库中执行以下语句
ALTER TABLE device ADD COLUMN batch_id INT NULL DEFAULT NULL COMMENT '分区id，空为没有绑定分区';
ALTER TABLE device ADD COLUMN fish_pasture_id INT NULL DEFAULT NULL COMMENT '鱼棚id，空为没有绑定鱼棚';
ALTER TABLE device ADD COLUMN fish_pasture_batch_id INT NULL DEFAULT NULL COMMENT '鱼分区id，空为没有绑定鱼分区';
ALTER TABLE device ADD COLUMN address VARCHAR(255) NULL DEFAULT NULL COMMENT '区块地址';
ALTER TABLE device ADD COLUMN sensorType VARCHAR(10) NULL DEFAULT NULL COMMENT '传感器序号';
ALTER TABLE device ADD COLUMN sensor_command VARCHAR(255) NULL DEFAULT NULL COMMENT '传感器指令';
```

**注意**：如果列已存在，这些语句会报错 "Duplicate column name"，可以安全忽略。

### 方案2：如果无法修改数据库结构

如果无法执行 SQL 脚本，需要修改代码中的查询语句，只查询确定存在的列。但这会导致功能不完整。

## 已修复的代码

1. **DeviceMapper.java**: 修改了 `selectInfoById` 方法，明确指定要查询的列
2. **SoilSensorValueServiceImpl.java**: 添加了 null 值检查，避免 NullPointerException

## 验证

执行 SQL 脚本后，重新运行应用，错误应该消失。如果仍有问题，请检查：
1. 数据库连接是否正常
2. 是否有足够的权限执行 ALTER TABLE 语句
3. 表名是否正确（应该是 `device`）

