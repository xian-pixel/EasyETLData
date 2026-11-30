package com.sched.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sched.dao.entity.synctask.rule.SyncRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 规则头 Mapper，对应 t_sync_rule。
 */
@Mapper
public interface SyncRuleMapper extends BaseMapper<SyncRule> {
}
