package org.example.biyeshejibackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文件上传结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadVO {

    /** 相对 URL，如 /uploads/xxx.png —— 前端直接用作 img src（走 Vite /uploads 代理或同源） */
    private String url;

    /** 服务端生成的文件名（UUID + 扩展名） */
    private String filename;
}
