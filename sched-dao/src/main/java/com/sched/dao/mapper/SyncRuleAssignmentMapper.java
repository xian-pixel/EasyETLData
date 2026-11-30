package com.sched.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sched.dao.entity.synctask.rule.SyncRuleAssignment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 规则动作 Mapper，对应 t_sync_rule_assignment。
 */
@Mapper
public interface SyncRuleAssignmentMapper extends BaseMapper<SyncRuleAssignment> {
}
