package org.example.biyeshejibackend.controller;

import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.common.annotation.Log;
import org.example.biyeshejibackend.dto.FileUploadVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传接口（仅图片；ADMIN / MERCHANT 可用；不在匿名白名单）。
 * <p>
 * 三重校验：扩展名白名单 + Content-Type 白名单（去参数）+ 文件头魔数；
 * 服务端生成 UUID 文件名（不使用原文件名），存到 {@code ${file.upload-dir:./uploads}}；
 * 返回相对 URL {@code /uploads/<uuid>.<ext>}（浏览器 &lt;img&gt; 走同源或 Vite /uploads 代理）。
 */
@RestController
@RequestMapping("/file")
public class FileController {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CT = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    private final String uploadDir;

    public FileController(@Value("${file.upload-dir:./uploads}") String uploadDir) {
        this.uploadDir = uploadDir;
    }

    /** 上传图片（multipart 字段名 file），返回 {url, filename} */
    @PostMapping("/upload")
    @RequireRole({"ADMIN", "MERCHANT"})
    @Log(title = "上传文件", businessType = 0)
    public Result<FileUploadVO> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(400, "文件不能超过 5MB");
        }

        // ① 扩展名白名单
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null) {
            int dot = original.lastIndexOf('.');
            if (dot >= 0) {
                ext = original.substring(dot + 1).toLowerCase();
            }
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(400, "仅支持图片（jpg/png/webp）");
        }

        // ② Content-Type 双重校验（去掉 ;charset=... 之类的参数后比对）
        String ct = file.getContentType();
        String ctBase = ct == null ? "" : ct.split(";")[0].trim().toLowerCase();
        if (!ALLOWED_CT.contains(ctBase)) {
            throw new BizException(400, "仅支持图片（jpg/png/webp）");
        }

        // ③ 文件头魔数校验（防伪造 Content-Type）
        try {
            if (!checkMagic(file, ext)) {
                throw new BizException(400, "文件内容与扩展名不符");
            }
        } catch (IOException e) {
            throw new BizException(400, "读取文件失败");
        }

        // ④ 服务端生成文件名（UUID + 白名单扩展名，不用原文件名）
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        // ⑤ 路径规范化校验（防路径穿越）
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path dest = root.resolve(filename).normalize();
        if (!dest.startsWith(root)) {
            throw new BizException(400, "非法文件路径");
        }

        try {
            Files.createDirectories(root);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BizException(500, "保存文件失败：" + e.getMessage());
        }

        return Result.success(new FileUploadVO("/uploads/" + filename, filename));
    }

    /**
     * 文件头魔数校验：
     * JPEG: FF D8 FF
     * PNG:  89 50 4E 47
     * WebP: 52 49 46 46 .... 57 45 42 50（RIFF....WEBP）
     * <p>
     * InputStream.read(byte[]) 可能只返回部分字节，必须循环读到 12 字节或 EOF。
     */
    private boolean checkMagic(MultipartFile file, String ext) throws IOException {
        byte[] head = new byte[12];
        int n = 0;
        try (InputStream in = file.getInputStream()) {
            while (n < head.length) {
                int r = in.read(head, n, head.length - n);
                if (r < 0) {
                    break;
                }
                n += r;
            }
        }
        if (n < 4) {
            return false;
        }
        return switch (ext) {
            case "jpg", "jpeg" ->
                    (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF;
            case "png" ->
                    (head[0] & 0xFF) == 0x89 && (head[1] & 0xFF) == 0x50
                            && (head[2] & 0xFF) == 0x4E && (head[3] & 0xFF) == 0x47;
            case "webp" -> {
                if (n < 12) {
                    yield false;
                }
                yield (head[0] & 0xFF) == 'R' && (head[1] & 0xFF) == 'I'
                        && (head[2] & 0xFF) == 'F' && (head[3] & 0xFF) == 'F'
                        && (head[8] & 0xFF) == 'W' && (head[9] & 0xFF) == 'E'
                        && (head[10] & 0xFF) == 'B' && (head[11] & 0xFF) == 'P';
            }
            default -> false;
        };
    }
}
