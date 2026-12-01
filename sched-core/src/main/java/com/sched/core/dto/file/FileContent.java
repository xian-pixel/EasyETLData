package com.sched.core.dto.file;

import com.sched.dao.entity.file.FileRecord;
import org.springframework.http.MediaType;

import java.io.InputStream;

/**
 * 下载/预览用的文件内容载体：元数据 + 流，流由 Controller 负责关闭。
 *
 * @param mediaType 预览时使用的响应 MIME；下载时为空
 */
public record FileContent(FileRecord meta, InputStream stream, MediaType mediaType) {

    public FileContent(FileRecord meta, InputStream stream) {
        this(meta, stream, null);
    }
}
