package com.photostudio.mapper;

import com.photostudio.entity.ScheduleSlot;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ScheduleSlotMapper extends BaseMapper<ScheduleSlot> {

    /**
     * 悲观锁版本：SELECT ... FOR UPDATE（PRD 9.2 对比方案）。
     * 仅在 app.booking.lock-mode=for-update 时调用，用于论文的两种锁方案对比测试。
     */
    @Select("SELECT * FROM schedule_slot WHERE id = #{id} FOR UPDATE")
    ScheduleSlot selectForUpdate(@Param("id") Long id);
}
