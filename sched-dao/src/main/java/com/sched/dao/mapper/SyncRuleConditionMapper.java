package com.sched.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sched.dao.entity.synctask.rule.SyncRuleCondition;
import org.apache.ibatis.annotations.Mapper;

/**
 * 规则条件 Mapper，对应 t_sync_rule_condition。
 */
@Mapper
public interface SyncRuleConditionMapper extends BaseMapper<SyncRuleCondition> {
}
