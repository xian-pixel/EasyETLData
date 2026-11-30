package com.sched.core.vo.synctask.rule;

import lombok.Data;

/**
 * 规则条件对外视图，字段与 RuleConditionDTO 一一对应，额外带出 conditionId。
 */
@Data
public class RuleConditionVO {

    private String conditionId;

    private Integer areaNum;

    private String propertyName;

    private String operator;

    private String value;

    private String valueType;

    private Integer sortNo;
}
