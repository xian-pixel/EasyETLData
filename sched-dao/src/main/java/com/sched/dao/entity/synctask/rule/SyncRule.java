package com.sched.dao.entity.synctask.rule;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 规则头，对应 t_sync_rule。
 * <p>
 * 一个规则属于一个任务，priority 数字小的先执行；
 * 条件在 t_sync_rule_condition，动作在 t_sync_rule_assignment。
 */
@Data
@TableName("t_sync_rule")
public class SyncRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 规则 ID：32 位字符串雪花 ID，由服务层生成 */
    @TableId(value = "rule_id", type = IdType.INPUT)
    private String ruleId;

    /** 所属任务 ID（t_sync_task.task_id） */
    private String taskId;

    /** 规则名称 */
    private String ruleName;

    /** 优先级，数字小的先执行 */
    private Integer priority;

    /** 启用状态：'1' 启用，'0' 停用 */
    private String enableStatus;
}
