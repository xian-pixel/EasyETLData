package com.sched.core.vo.user;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户对外视图：只暴露可展示字段，绝不包含 password。
 */
@Data
public class UserVO {

    /** 雪花 ID，序列化为字符串，避免 JS Number 精度丢失 */
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long userId;

    private String username;

    private String nickname;

    private String realName;

    /** 头像文件ID，前端据此调 /api/file/{fileId}/preview 展示 */
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long avatarFileId;

    private String mobile;

    private String email;

    private Integer gender;

    private String profile;

    private String deptName;

    private Integer status;

    private LocalDateTime createTime;
}
