package com.sched.core.vo.synctask.rule;

import lombok.Data;

/**
 * 规则动作对外视图，字段与 RuleAssignmentDTO 一一对应，额外带出 assignmentId。
 */
@Data
public class RuleAssignmentVO {

    private String assignmentId;

    private String targetColumn;

    private String valueType;

    private String value;

    private Integer sortNo;

    private String enableStatus;
}
