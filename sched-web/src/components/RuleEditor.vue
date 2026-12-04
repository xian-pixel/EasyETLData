<template>
  <div class="rule-editor">
    <div class="section-head">
      <h3>清洗规则</h3>
      <el-button size="small" @click="addRule">
        <el-icon><Plus /></el-icon><span class="btn-text">添加规则</span>
      </el-button>
    </div>

    <div v-if="modelValue.length === 0" class="rule-empty">
      暂无规则
    </div>

    <div v-for="(rule, index) in modelValue"
         :key="rule.ruleId || `new-${index}`"
         class="rule-card"
         :class="{ 'is-off': rule.enableStatus !== '1' }">
      <div class="rule-head">
        <span class="rule-order">{{ String(index + 1).padStart(2, '0') }}</span>
        <el-input v-model="rule.ruleName" size="small" class="rule-name" placeholder="规则名称，如 税额回填" />
        <span class="rule-count">{{ rule.conditions.length }} 条件 · {{ rule.assignments.length }} 动作</span>
        <div class="rule-prio">
          <span>优先级</span>
          <el-input-number v-model="rule.priority" :min="0" :max="9999" :controls="false"
                           size="small" class="prio-input" />
        </div>
        <el-switch v-model="rule.enableStatus" active-value="1" inactive-value="0" size="small" />
        <el-icon class="rule-toggle" :class="{ 'is-open': isOpen(rule) }" @click="toggle(rule)">
          <ArrowDown />
        </el-icon>
        <el-button link type="danger" class="rule-remove" @click="removeRule(index)">
          <el-icon><Delete /></el-icon>
        </el-button>
      </div>

      <div v-show="isOpen(rule)" class="rule-body">
        <div class="rule-group">
          <div class="rule-group-head">
            <h4>条件</h4>
            <el-button link size="small" @click="addCondition(rule)">+ 添加条件</el-button>
          </div>
          <div class="rule-grid rule-grid-head cols-cond">
            <span>组</span><span>字段名</span><span>比较符</span><span>比较值</span>
            <span>值类型</span><span>顺序</span><span></span>
          </div>
          <div v-for="(cond, ci) in rule.conditions" :key="ci" class="rule-grid rule-row cols-cond">
            <el-input-number v-model="cond.areaNum" :min="1" :max="99" :controls="false"
                             size="small" placeholder="1" />
            <el-input v-model="cond.propertyName" size="small" placeholder="taxAmount" />
            <el-select v-model="cond.operator" size="small">
              <el-option v-for="op in OPERATORS" :key="op" :label="op" :value="op" />
            </el-select>
            <el-input v-model="cond.value" size="small" placeholder="常量值或列名" />
            <el-select v-model="cond.valueType" size="small">
              <el-option v-for="t in CONDITION_VALUE_TYPES" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
            <el-input-number v-model="cond.sortNo" :min="0" :controls="false"
                             size="small" placeholder="0" />
            <el-button link type="danger" class="row-del" @click="rule.conditions.splice(ci, 1)">
              <el-icon><Close /></el-icon>
            </el-button>
          </div>
          <div v-if="rule.conditions.length === 0" class="rule-tip">未设置条件</div>
        </div>

        <div class="rule-group">
          <div class="rule-group-head">
            <h4>动作</h4>
            <el-button link size="small" @click="addAssignment(rule)">+ 添加动作</el-button>
          </div>
          <div class="rule-grid rule-grid-head cols-act">
            <span>目标列</span><span>值类型</span><span>表达式 / 常量</span>
            <span>顺序</span><span>启用</span><span></span>
          </div>
          <div v-for="(act, ai) in rule.assignments" :key="ai" class="rule-grid rule-row cols-act">
            <el-input v-model="act.targetColumn" size="small" placeholder="tax_amount" />
            <el-select v-model="act.valueType" size="small">
              <el-option v-for="t in ASSIGNMENT_VALUE_TYPES" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
            <el-input v-model="act.value" size="small" placeholder="subtract(amount, taxAmount)" />
            <el-input-number v-model="act.sortNo" :min="0" :controls="false"
                             size="small" placeholder="0" />
            <el-switch v-model="act.enableStatus" active-value="1" inactive-value="0" size="small" />
            <el-button link type="danger" class="row-del" @click="rule.assignments.splice(ai, 1)">
              <el-icon><Close /></el-icon>
            </el-button>
          </div>
          <div v-if="rule.assignments.length === 0" class="rule-tip">未设置动作</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import {
  ASSIGNMENT_VALUE_TYPES,
  CONDITION_VALUE_TYPES,
  OPERATORS,
  createAssignmentDraft,
  createConditionDraft,
  createRuleDraft,
  type RuleDraft
} from '@/types/rule'

const props = defineProps<{ modelValue: RuleDraft[] }>()
const emit = defineEmits<{ 'update:modelValue': [RuleDraft[]] }>()

/** 折叠状态按规则对象引用记录，默认全部展开 */
const collapsed = reactive(new Set<RuleDraft>())

function isOpen(rule: RuleDraft): boolean {
  return !collapsed.has(rule)
}

function toggle(rule: RuleDraft): void {
  if (collapsed.has(rule)) {
    collapsed.delete(rule)
  } else {
    collapsed.add(rule)
  }
}

function commit(next: RuleDraft[]): void {
  emit('update:modelValue', next)
}

function addRule(): void {
  commit([...props.modelValue, createRuleDraft(props.modelValue.length)])
}

function removeRule(index: number): void {
  const next = [...props.modelValue]
  next.splice(index, 1)
  commit(next)
}

function addCondition(rule: RuleDraft): void {
  rule.conditions.push(createConditionDraft(rule.conditions.length))
}

function addAssignment(rule: RuleDraft): void {
  rule.assignments.push(createAssignmentDraft(rule.assignments.length))
}
</script>
