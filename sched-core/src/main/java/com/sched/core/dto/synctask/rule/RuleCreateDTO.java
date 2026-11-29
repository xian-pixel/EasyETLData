package com.sched.core.dto.synctask.rule;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 新增规则入参：规则头 + 条件列表 + 动作列表。
 * <p>
 * taskId 指定规则归属的任务；ruleId 由服务层生成，不接受前端传入。
 */
@Data
public class RuleCreateDTO {

    @NotBlank(message = "所属任务 ID 不能为空")
    private String taskId;

    @Size(max = 128, message = "规则名称最长 128 个字符")
    private String ruleName;

    @NotNull(message = "优先级不能为空")
    @Min(value = 0, message = "优先级不能为负数")
    private Integer priority;

    /** 启用状态：'1' 启用，'0' 停用 */
    @NotBlank(message = "启用状态不能为空")
    @Pattern(regexp = "[01]", message = "启用状态只能是 0 或 1")
    private String enableStatus;

    /** 条件可以为空：表示无条件执行，规则引擎会拼出常量 true */
    @Valid
    private List<RuleConditionDTO> conditions = new ArrayList<>();

    /** 动作可以为空：表示命中后不改任何字段 */
    @Valid
    private List<RuleAssignmentDTO> assignments = new ArrayList<>();
}
