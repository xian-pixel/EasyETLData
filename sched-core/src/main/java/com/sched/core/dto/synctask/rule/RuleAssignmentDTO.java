package com.sched.core.dto.synctask.rule;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 规则动作入参（对应 t_sync_rule_assignment 的一行）。
 * <p>
 * 条件命中后，按 sortNo 顺序给目标列赋值。
 */
@Data
public class RuleAssignmentDTO {

    /** 目标列是数据库列名，使用下划线命名 */
    @NotBlank(message = "目标列不能为空")
    @Pattern(regexp = "[a-z_][a-z0-9_]*", message = "目标列必须是小写下划线命名")
    @Size(max = 64, message = "目标列最长 64 个字符")
    private String targetColumn;

    /** EXPR=执行表达式（如 减(amount, taxAmount)），TEXT=直接写常量 */
    @NotBlank(message = "取值类型不能为空")
    @Pattern(regexp = "EXPR|TEXT", message = "取值类型只能是 EXPR 或 TEXT")
    private String valueType;

    @Size(max = 512, message = "表达式或常量最长 512 个字符")
    private String value;

    @NotNull(message = "执行顺序不能为空")
    @Min(value = 0, message = "执行顺序不能为负数")
    private Integer sortNo;

    /** 启用状态：'1' 启用，'0' 停用 */
    @NotBlank(message = "启用状态不能为空")
    @Pattern(regexp = "[01]", message = "启用状态只能是 0 或 1")
    private String enableStatus;
}
