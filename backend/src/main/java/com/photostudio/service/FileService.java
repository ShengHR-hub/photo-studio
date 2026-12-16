package com.photostudio.service;

import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.config.AppProperties;
import com.photostudio.vo.UploadVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

/** 图片上传：扩展名 + MIME 双重白名单，UUID 重命名，目录不可执行（PRD 9.3） */
@Service
public class FileService {

    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp");
    private static final Set<String> ALLOWED_FOLDER = Set.of(
            "packages", "samples", "photographers", "banners", "avatars", "categories");

    private final AppProperties properties;

    public FileService(AppProperties properties) {
        this.properties = properties;
    }

    public UploadVO upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BizException(BizCode.PARAM_ERROR, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(BizCode.PARAM_ERROR, "单个文件不能超过 5 MB");
        }
        if (!ALLOWED_FOLDER.contains(folder)) {
            throw new BizException(BizCode.PARAM_ERROR, "上传目录不合法");
        }

        String original = file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(original);
        if (ext == null || !properties.getUpload().allowedTypeList().contains(ext.toLowerCase())) {
            throw new BizException(BizCode.FILE_TYPE_NOT_ALLOWED, "只允许上传 jpg / png / webp 图片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME.contains(contentType.toLowerCase())) {
            throw new BizException(BizCode.FILE_TYPE_NOT_ALLOWED, "只允许上传 jpg / png / webp 图片");
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext.toLowerCase();
        Path dir = Paths.get(properties.getUpload().getDir(), folder).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(filename).normalize();
            if (!target.startsWith(dir)) {
                throw new BizException(BizCode.PARAM_ERROR, "上传目录不合法");
            }
            file.transferTo(target.toFile());
        } catch (IOException e) {
            throw new BizException(BizCode.ERROR, "文件保存失败，请稍后重试");
        }

        UploadVO vo = new UploadVO();
        vo.setUrl("/uploads/" + folder + "/" + filename);
        vo.setFilename(filename);
        return vo;
    }
}
