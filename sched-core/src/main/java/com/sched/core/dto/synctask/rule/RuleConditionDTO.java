package com.sched.core.dto.synctask.rule;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 规则条件入参（对应 t_sync_rule_condition 的一行）。
 * <p>
 * 同一 area_num 内 AND，不同 area_num 之间 OR。
 */
@Data
public class RuleConditionDTO {

    @NotNull(message = "条件分组号不能为空")
    @Min(value = 1, message = "条件分组号至少为 1")
    @Max(value = 99, message = "条件分组号不能超过 99")
    private Integer areaNum;

    /** 列名必须是驼峰标识符，如 taxAmount */
    @NotBlank(message = "属性名不能为空")
    @Pattern(regexp = "[A-Za-z_][A-Za-z0-9_]*", message = "属性名必须是驼峰标识符")
    @Size(max = 64, message = "属性名最长 64 个字符")
    private String propertyName;

    /** 只允许白名单内的比较符，防止拼出非法表达式 */
    @NotBlank(message = "比较符不能为空")
    @Pattern(regexp = "=|!=|>|>=|<|<=|like", message = "不支持的比较符")
    @Size(max = 32, message = "比较符最长 32 个字符")
    private String operator;

    @Size(max = 512, message = "比较值最长 512 个字符")
    private String value;

    /** TEXT=字面量（加引号），COLUMN=另一列名（裸变量） */
    @NotBlank(message = "取值类型不能为空")
    @Pattern(regexp = "TEXT|COLUMN", message = "取值类型只能是 TEXT 或 COLUMN")
    private String valueType;

    @NotNull(message = "组内顺序不能为空")
    @Min(value = 0, message = "组内顺序不能为负数")
    private Integer sortNo;
}
