package com.tanksslayer.purchase.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/uploads")
public class UploadController {
    private final Path uploadDirectory;
    private final Set<String> allowedTypes;

    public UploadController(@Value("${app.upload.directory}") String directory,
                            @Value("${app.upload.allowed-types}") String allowedTypes) {
        this.uploadDirectory = Paths.get(directory).toAbsolutePath().normalize();
        this.allowedTypes = Set.of(allowedTypes.split(","));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> upload(@RequestPart("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new IllegalArgumentException("上传文件不能为空");
        if (!allowedTypes.contains(file.getContentType())) throw new IllegalArgumentException("不支持的文件类型");
        Files.createDirectories(uploadDirectory);
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String storedName = UUID.randomUUID() + (StringUtils.hasText(extension) ? "." + extension : "");
        Path target = uploadDirectory.resolve(storedName).normalize();
        if (!target.startsWith(uploadDirectory)) throw new IllegalArgumentException("非法文件名");
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        return Map.of("name", storedName, "url", "/api/uploads/" + storedName);
    }

    @GetMapping("/{name:.+}")
    public ResponseEntity<Resource> download(@PathVariable String name) throws IOException {
        Path target = uploadDirectory.resolve(name).normalize();
        if (!target.startsWith(uploadDirectory) || !Files.exists(target)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().body(new UrlResource(target.toUri()));
    }
}
