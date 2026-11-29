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
 * 修改规则入参。
 * <p>
 * ruleId 由路径参数指定、taskId 不可改，所以 DTO 里都不包含。
 * 条件和动作列表采用"全量替换"语义：服务层先删旧行再插新行。
 */
@Data
public class RuleUpdateDTO {

    @Size(max = 128, message = "规则名称最长 128 个字符")
    private String ruleName;

    @NotNull(message = "优先级不能为空")
    @Min(value = 0, message = "优先级不能为负数")
    private Integer priority;

    @NotBlank(message = "启用状态不能为空")
    @Pattern(regexp = "[01]", message = "启用状态只能是 0 或 1")
    private String enableStatus;

    @Valid
    private List<RuleConditionDTO> conditions = new ArrayList<>();

    @Valid
    private List<RuleAssignmentDTO> assignments = new ArrayList<>();
}
