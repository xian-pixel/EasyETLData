package com.sched.core.vo.operlog;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志对外视图。
 */
@Data
public class OperLogVO {

    /** 雪花 ID，序列化为字符串，避免 JS Number 精度丢失 */
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long logId;

    /** 操作人雪花 ID，同样字符串化 */
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long userId;

    private String username;

    private String module;

    private String action;

    private String method;

    private String requestMethod;

    private String requestUri;

    private String requestParams;

    /**
     * 1 成功，0 失败
     */
    private Integer resultStatus;

    private String errorMsg;

    private String ip;

    private Long costMs;

    private LocalDateTime createTime;
}
