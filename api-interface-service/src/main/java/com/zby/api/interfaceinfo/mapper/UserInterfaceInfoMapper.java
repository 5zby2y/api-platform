package com.zby.api.interfaceinfo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zby.api.interfaceinfo.entity.UserInterfaceInfo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface UserInterfaceInfoMapper extends BaseMapper<UserInterfaceInfo> {

    /**
     * 原子扣减 1 次配额并累加总调用次数（通过 left_num > 0 防止并发超扣）
     */
    @Update("UPDATE user_interface_info "
            + "SET left_num = left_num - 1, total_num = total_num + 1 "
            + "WHERE user_id = #{userId} AND interface_id = #{interfaceId} "
            + "AND status = 1 AND is_delete = 0 AND left_num > 0")
    int deductQuotaAtomically(@Param("userId") Long userId, @Param("interfaceId") Long interfaceId);
}
