package com.sched.core.service.synctask.rule;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sched.core.dto.synctask.rule.RuleCreateDTO;
import com.sched.core.dto.synctask.rule.RuleUpdateDTO;
import com.sched.core.vo.synctask.rule.RuleVO;
import com.sched.dao.entity.synctask.rule.SyncRule;

import java.util.List;

/**
 * 规则配置服务。
 * 规则是"头 + 条件 + 动作"的聚合，写操作在一个事务里完成。
 */
public interface RuleService extends IService<SyncRule> {

    /** 新增规则（含子表），返回生成的 ruleId */
    String create(RuleCreateDTO dto);

    /** 修改规则，条件和动作采用全量替换 */
    void update(String ruleId, RuleUpdateDTO dto);

    /** 删除规则及其所有条件、动作（物理删除，表上没有 del_flag） */
    void delete(String ruleId);

    /** 规则详情（含条件和动作） */
    RuleVO detail(String ruleId);

    /** 分页查询规则头，不查子表（避免 N+1） */
    IPage<RuleVO> page(int pageNum, int pageSize, String keyword, String taskId);

    /** 查询某任务下的全部规则（含子表，配置数据量小） */
    List<RuleVO> listByTask(String taskId);

    /** 启用 / 停用规则 */
    void changeStatus(String ruleId, boolean enabled);
}
