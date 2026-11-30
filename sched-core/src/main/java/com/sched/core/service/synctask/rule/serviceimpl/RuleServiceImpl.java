package com.sched.core.service.synctask.rule.serviceimpl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sched.core.dto.synctask.rule.RuleAssignmentDTO;
import com.sched.core.dto.synctask.rule.RuleConditionDTO;
import com.sched.core.dto.synctask.rule.RuleCreateDTO;
import com.sched.core.dto.synctask.rule.RuleUpdateDTO;
import com.sched.core.service.synctask.rule.RuleService;
import com.sched.core.support.BizException;
import com.sched.core.vo.synctask.rule.RuleAssignmentVO;
import com.sched.core.vo.synctask.rule.RuleConditionVO;
import com.sched.core.vo.synctask.rule.RuleVO;
import com.sched.dao.entity.synctask.rule.SyncRule;
import com.sched.dao.entity.synctask.rule.SyncRuleAssignment;
import com.sched.dao.entity.synctask.rule.SyncRuleCondition;
import com.sched.dao.mapper.SyncRuleAssignmentMapper;
import com.sched.dao.mapper.SyncRuleConditionMapper;
import com.sched.dao.mapper.SyncRuleMapper;
import com.sched.enmu.EnableStatus;
import com.sched.enmu.ResultValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 规则配置服务实现。
 * <p>
 * 规则头、条件、动作三张表在写操作时必须同事务，避免出现"有头没子表"的半截配置。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleServiceImpl extends ServiceImpl<SyncRuleMapper, SyncRule> implements RuleService {

    private static final int MAX_PAGE_SIZE = 200;

    private final SyncRuleConditionMapper conditionMapper;
    private final SyncRuleAssignmentMapper assignmentMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String create(RuleCreateDTO dto) {
        SyncRule rule = new SyncRule();
        BeanUtils.copyProperties(dto, rule);
        rule.setRuleId(String.valueOf(IdWorker.getId()));
        save(rule);

        insertConditions(rule.getRuleId(), dto.getConditions());
        insertAssignments(rule.getRuleId(), dto.getAssignments());

        log.info("新增规则成功 ruleId={} taskId={}", rule.getRuleId(), rule.getTaskId());
        return rule.getRuleId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(String ruleId, RuleUpdateDTO dto) {
        requireRule(ruleId);

        SyncRule update = new SyncRule();
        BeanUtils.copyProperties(dto, update);
        update.setRuleId(ruleId);                   // 主键不可改，taskId 也不在 DTO 里
        updateById(update);

        // 子表全量替换：先删后插，避免逐行比对
        conditionMapper.delete(Wrappers.<SyncRuleCondition>lambdaQuery()
                .eq(SyncRuleCondition::getRuleId, ruleId));
        assignmentMapper.delete(Wrappers.<SyncRuleAssignment>lambdaQuery()
                .eq(SyncRuleAssignment::getRuleId, ruleId));

        insertConditions(ruleId, dto.getConditions());
        insertAssignments(ruleId, dto.getAssignments());

        log.info("修改规则成功 ruleId={}", ruleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String ruleId) {
        requireRule(ruleId);
        // 三张表都没有 del_flag，只能物理删除；先删子表再删头
        conditionMapper.delete(Wrappers.<SyncRuleCondition>lambdaQuery()
                .eq(SyncRuleCondition::getRuleId, ruleId));
        assignmentMapper.delete(Wrappers.<SyncRuleAssignment>lambdaQuery()
                .eq(SyncRuleAssignment::getRuleId, ruleId));
        removeById(ruleId);
        log.info("删除规则成功 ruleId={}", ruleId);
    }

    @Override
    public RuleVO detail(String ruleId) {
        return buildDetailVO(requireRule(ruleId));
    }

    @Override
    public IPage<RuleVO> page(int pageNum, int pageSize, String keyword, String taskId) {
        int current = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);

        Page<SyncRule> p = new Page<>(current, size);
        var wrapper = Wrappers.<SyncRule>lambdaQuery();
        if (StringUtils.hasText(taskId)) {
            wrapper.eq(SyncRule::getTaskId, taskId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SyncRule::getRuleName, keyword)
                    .or().like(SyncRule::getRuleId, keyword));
        }
        wrapper.orderByAsc(SyncRule::getPriority).orderByAsc(SyncRule::getRuleId);
        page(p, wrapper);

        // 列表页不查子表，避免 N+1
        Page<RuleVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(p.getRecords().stream().map(this::toRuleVO).toList());
        return result;
    }

    @Override
    public List<RuleVO> listByTask(String taskId) {
        List<SyncRule> rules = lambdaQuery()
                .eq(SyncRule::getTaskId, taskId)
                .eq(SyncRule::getEnableStatus, EnableStatus.ENABLED.getCode())
                .orderByAsc(SyncRule::getPriority)
                .list();
        // 规则配置表数据量很小，这里逐条查子表可以接受
        return rules.stream().map(this::buildDetailVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(String ruleId, boolean enabled) {
        requireRule(ruleId);
        SyncRule update = new SyncRule();
        update.setRuleId(ruleId);
        update.setEnableStatus(enabled ? EnableStatus.ENABLED.getCode() : EnableStatus.DISABLED.getCode());
        updateById(update);
        log.info("切换规则状态 ruleId={} enabled={}", ruleId, enabled);
    }

    private SyncRule requireRule(String ruleId) {
        SyncRule rule = lambdaQuery().eq(SyncRule::getRuleId, ruleId).one();
        if (rule == null) {
            throw new BizException(ResultValue.DATA_NOT_FOUND, "规则不存在");
        }
        return rule;
    }

    private void insertConditions(String ruleId, List<RuleConditionDTO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<SyncRuleCondition> rows = new ArrayList<>(list.size());
        for (RuleConditionDTO dto : list) {
            SyncRuleCondition row = new SyncRuleCondition();
            BeanUtils.copyProperties(dto, row);
            row.setConditionId(String.valueOf(IdWorker.getId()));
            row.setRuleId(ruleId);
            rows.add(row);
        }
        for (SyncRuleCondition row : rows) {
            conditionMapper.insert(row);
        }
    }

    private void insertAssignments(String ruleId, List<RuleAssignmentDTO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<SyncRuleAssignment> rows = new ArrayList<>(list.size());
        for (RuleAssignmentDTO dto : list) {
            SyncRuleAssignment row = new SyncRuleAssignment();
            BeanUtils.copyProperties(dto, row);
            row.setAssignmentId(String.valueOf(IdWorker.getId()));
            row.setRuleId(ruleId);
            rows.add(row);
        }
        for (SyncRuleAssignment row : rows) {
            assignmentMapper.insert(row);
        }
    }

    /** 规则头 + 子表一起组装详情 */
    private RuleVO buildDetailVO(SyncRule rule) {
        RuleVO vo = toRuleVO(rule);

        List<SyncRuleCondition> conditions = conditionMapper.selectList(
                Wrappers.<SyncRuleCondition>lambdaQuery()
                        .eq(SyncRuleCondition::getRuleId, rule.getRuleId())
                        .orderByAsc(SyncRuleCondition::getAreaNum)
                        .orderByAsc(SyncRuleCondition::getSortNo));
        vo.setConditions(conditions.stream().map(c -> {
            RuleConditionVO v = new RuleConditionVO();
            BeanUtils.copyProperties(c, v);
            return v;
        }).toList());

        List<SyncRuleAssignment> assignments = assignmentMapper.selectList(
                Wrappers.<SyncRuleAssignment>lambdaQuery()
                        .eq(SyncRuleAssignment::getRuleId, rule.getRuleId())
                        .orderByAsc(SyncRuleAssignment::getSortNo));
        vo.setAssignments(assignments.stream().map(a -> {
            RuleAssignmentVO v = new RuleAssignmentVO();
            BeanUtils.copyProperties(a, v);
            return v;
        }).toList());

        return vo;
    }

    private RuleVO toRuleVO(SyncRule rule) {
        RuleVO vo = new RuleVO();
        BeanUtils.copyProperties(rule, vo);
        return vo;
    }
}
