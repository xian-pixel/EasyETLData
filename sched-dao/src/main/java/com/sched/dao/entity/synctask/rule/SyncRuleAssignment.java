package com.sched.dao.entity.synctask.rule;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 规则动作，对应 t_sync_rule_assignment。
 * <p>
 * 条件命中后，按 sort_no 顺序给目标列赋值：
 * EXPR=执行表达式（如 减(amount, taxAmount)），TEXT=直接写常量。
 */
@Data
@TableName("t_sync_rule_assignment")
public class SyncRuleAssignment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 动作 ID：32 位字符串雪花 ID，由服务层生成 */
    @TableId(value = "assignment_id", type = IdType.INPUT)
    private String assignmentId;

    /** 所属规则 ID */
    private String ruleId;

    /** 目标列名 */
    private String targetColumn;

    /** 取值类型：EXPR=表达式，TEXT=常量 */
    private String valueType;

    /** 表达式或常量值 */
    private String value;

    /** 执行顺序 */
    private Integer sortNo;

    /** 启用状态：'1' 启用，'0' 停用（RuleEngine 只取启用的动作） */
    private String enableStatus;
}
