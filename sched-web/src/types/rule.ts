/** 规则条件草稿：与后端 RuleConditionDTO 字段一一对应 */
export interface RuleConditionDraft {
  areaNum: number
  propertyName: string
  operator: string
  value: string
  valueType: string
  sortNo: number
}

/** 规则动作草稿：与后端 RuleAssignmentDTO 字段一一对应 */
export interface RuleAssignmentDraft {
  targetColumn: string
  valueType: string
  value: string
  sortNo: number
  enableStatus: string
}

/** 规则草稿：ruleId 为空表示新增，任务保存后再落库 */
export interface RuleDraft {
  ruleId: string
  ruleName: string
  priority: number
  enableStatus: string
  conditions: RuleConditionDraft[]
  assignments: RuleAssignmentDraft[]
}

export const OPERATORS = ['=', '!=', '>', '>=', '<', '<=', 'like'] as const

export const CONDITION_VALUE_TYPES = [
  { label: '常量', value: 'TEXT' },
  { label: '列引用', value: 'COLUMN' }
]

export const ASSIGNMENT_VALUE_TYPES = [
  { label: '表达式', value: 'EXPR' },
  { label: '常量', value: 'TEXT' }
]

/** 新建一条空规则，priority 默认取当前条数，保证顺序可预期 */
export function createRuleDraft(priority = 0): RuleDraft {
  return {
    ruleId: '',
    ruleName: '',
    priority,
    enableStatus: '1',
    conditions: [],
    assignments: []
  }
}

export function createConditionDraft(sortNo = 0): RuleConditionDraft {
  return {
    areaNum: 1,
    propertyName: '',
    operator: '=',
    value: '',
    valueType: 'TEXT',
    sortNo
  }
}

export function createAssignmentDraft(sortNo = 0): RuleAssignmentDraft {
  return {
    targetColumn: '',
    valueType: 'EXPR',
    value: '',
    sortNo,
    enableStatus: '1'
  }
}
