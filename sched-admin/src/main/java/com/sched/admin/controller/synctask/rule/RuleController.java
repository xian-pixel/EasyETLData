package com.sched.admin.controller.synctask.rule;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sched.annotation.OperLog;
import com.sched.core.dto.synctask.rule.RuleCreateDTO;
import com.sched.core.dto.synctask.rule.RuleUpdateDTO;
import com.sched.core.service.synctask.rule.RuleService;
import com.sched.core.vo.synctask.rule.RuleVO;
import com.sched.entity.dto.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 规则配置管理接口。
 * 写操作统一带 @OperLog，自动记入 t_oper_log。
 */
@RestController
@RequestMapping("/api/rule")
@RequiredArgsConstructor
public class RuleController {

    private final RuleService ruleService;

    /** 新增规则，返回生成的 ruleId */
    @OperLog(module = "规则管理", action = "新增规则")
    @PostMapping
    public Result<String> create(@Valid @RequestBody RuleCreateDTO dto) {
        return Result.success(ruleService.create(dto));
    }

    /** 修改规则（ruleId 由路径指定，taskId 不可改） */
    @OperLog(module = "规则管理", action = "修改规则")
    @PutMapping("/{ruleId}")
    public Result<Void> update(@PathVariable String ruleId,
                               @Valid @RequestBody RuleUpdateDTO dto) {
        ruleService.update(ruleId, dto);
        return Result.success();
    }

    /** 删除规则及其条件、动作 */
    @OperLog(module = "规则管理", action = "删除规则", recordParams = false)
    @DeleteMapping("/{ruleId}")
    public Result<Void> delete(@PathVariable String ruleId) {
        ruleService.delete(ruleId);
        return Result.success();
    }

    /** 规则详情（含条件和动作） */
    @GetMapping("/{ruleId}")
    public Result<RuleVO> detail(@PathVariable String ruleId) {
        return Result.success(ruleService.detail(ruleId));
    }

    /** 分页查询规则头，不查子表 */
    @GetMapping("/page")
    public Result<IPage<RuleVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                      @RequestParam(defaultValue = "10") int pageSize,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) String taskId) {
        return Result.success(ruleService.page(pageNum, pageSize, keyword, taskId));
    }

    /** 某任务下的全部启用规则（含条件和动作） */
    @GetMapping("/by-task/{taskId}")
    public Result<List<RuleVO>> listByTask(@PathVariable String taskId) {
        return Result.success(ruleService.listByTask(taskId));
    }

    /** 启用 / 停用规则 */
    @OperLog(module = "规则管理", action = "切换规则状态")
    @PutMapping("/{ruleId}/status")
    public Result<Void> changeStatus(@PathVariable String ruleId,
                                     @RequestParam boolean enabled) {
        ruleService.changeStatus(ruleId, enabled);
        return Result.success();
    }
}
