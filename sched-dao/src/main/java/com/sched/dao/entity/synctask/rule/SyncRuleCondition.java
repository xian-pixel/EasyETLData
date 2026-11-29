package com.sched.dao.entity.synctask.rule;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 规则条件，对应 t_sync_rule_condition。
 * <p>
 * 同一 area_num 内用 AND 连接，不同 area_num 之间用 OR 连接；
 * sort_no 决定组内拼接顺序。
 * 注意：本表没有 enable_status 列，条件一旦存在就参与计算。
 */
@Data
@TableName("t_sync_rule_condition")
public class SyncRuleCondition implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 条件 ID：32 位字符串雪花 ID，由服务层生成 */
    @TableId(value = "condition_id", type = IdType.INPUT)
    private String conditionId;

    /** 所属规则 ID */
    private String ruleId;

    /** 条件分组号：组内 AND，组间 OR */
    private Integer areaNum;

    /** 列名（驼峰形式，如 taxAmount） */
    private String propertyName;

    /** 比较符：= / != / > / >= / < / <= / like 等 */
    private String operator;

    /** 比较值：字面量或列名，含义由 valueType 决定 */
    private String value;

    /** 取值类型：TEXT=字面量，COLUMN=取某列的值 */
    private String valueType;

    /** 组内顺序 */
    private Integer sortNo;
}
