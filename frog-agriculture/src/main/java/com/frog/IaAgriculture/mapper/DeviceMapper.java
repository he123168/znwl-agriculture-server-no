package com.frog.IaAgriculture.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.frog.IaAgriculture.domain.Device;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 设备mapper
 */
@Mapper
public interface DeviceMapper extends BaseMapper<Device> {

    @Update(" UPDATE device SET device_id= #{device.deviceId}, pasture_id = #{device.pastureId}, device_name = #{device.deviceName}, status = #{device.status}, date = #{device.date}, update_time = #{device.updateTime}, remark = #{device.remark} WHERE id = #{device.id}")
    int updateDevice(@Param("device") Device device);

    // 根据设备序号查询设备绑定信息
    @Select("SELECT pasture_id, batch_id FROM device WHERE sensorType = #{sensorType}")
    Device selectSensorById(String sensorType);

    // 根据设备序号查询水质设备绑定信息
    @Select("SELECT fish_pasture_id, fish_pasture_batch_id FROM device WHERE sensorType = #{sensorType}")
    Device selectWaterById(String sensorType);


    // 根据设备序号查询设备所有信息
    // 注意：只查询确定存在的列，避免查询不存在的列导致 SQL 错误
    // 如果表中确实有 batch_id 等列，可以取消注释下面的查询
    @Select("SELECT id, device_id, pasture_id, device_name, status, date, update_time, remark, " +
            "sensorType, sensor_command, batch_id, fish_pasture_id, fish_pasture_batch_id, address " +
            "FROM device WHERE sensorType = #{sensorType}")
    Device selectInfoById(String sensorType);



//    @Update("UPDATE device SET device_name = #{device.deviceName} WHERE id = #{device.id}")
//    int updateDevice(@Param("device") Device device);

}
