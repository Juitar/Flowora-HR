package com.flowora.hr.modules.file.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.file.service.FileAttachmentApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class FileAttachmentController {
    private final FileAttachmentApplicationService files;
    private final PermissionGuard permissions;

    @PostMapping("/api/files/upload")
    public Result<FileAttachmentView> upload(@RequestHeader("X-Request-Id") String requestId,
                                             @RequestPart MultipartFile file,
                                             @RequestParam(required = false) String businessType,
                                             @RequestParam(required = false) Long businessId,
                                             @RequestParam(defaultValue = "PRIVATE") String visibility) {
        permissions.require("file:upload");
        return Result.success(FileAttachmentView.from(
                files.upload(requestId, file, businessType, businessId, visibility)));
    }

    @GetMapping("/api/files/{id}")
    public Result<FileAttachmentView> get(@PathVariable Long id) {
        permissions.require("file:download");
        return Result.success(FileAttachmentView.from(files.get(id)));
    }

    @GetMapping("/api/files")
    public Result<List<FileAttachmentView>> list(@RequestParam String businessType,
                                                 @RequestParam Long businessId) {
        permissions.require("file:download");
        return Result.success(files.list(businessType, businessId).stream()
                .map(FileAttachmentView::from).toList());
    }

    @PostMapping("/api/files/{id}/bind")
    public Result<FileAttachmentView> bind(@PathVariable Long id, @RequestParam String businessType,
                                           @RequestParam Long businessId) {
        permissions.require("file:upload");
        return Result.success(FileAttachmentView.from(files.bind(id, businessType, businessId)));
    }

    @GetMapping("/api/files/{id}/download-url")
    public Result<String> download(@PathVariable Long id) {
        permissions.require("file:download");
        return Result.success(files.signedUrl(id, false));
    }

    @GetMapping("/api/files/{id}/preview-url")
    public Result<String> preview(@PathVariable Long id) {
        permissions.require("file:preview");
        return Result.success(files.signedUrl(id, true));
    }

    @DeleteMapping("/api/files/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        permissions.require("file:delete");
        files.delete(id);
        return Result.success(null);
    }
}
