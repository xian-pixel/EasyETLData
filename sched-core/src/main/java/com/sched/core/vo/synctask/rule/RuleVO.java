package com.sched.core.vo.synctask.rule;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 规则详情对外视图：规则头 + 条件列表 + 动作列表。
 * <p>
 * 分页列表也可以用这个类；如果列表页不需要子表，服务层把两个列表留空即可，
 * 避免查 N+1。
 */
@Data
public class RuleVO {

    private String ruleId;

    private String taskId;

    private String ruleName;

    private Integer priority;

    /** 启用状态：'1' 启用，'0' 停用 */
    private String enableStatus;

    private List<RuleConditionVO> conditions = new ArrayList<>();

    private List<RuleAssignmentVO> assignments = new ArrayList<>();
}
