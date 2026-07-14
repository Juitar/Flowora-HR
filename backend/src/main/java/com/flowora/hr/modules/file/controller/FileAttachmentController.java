package com.flowora.hr.modules.file.controller;
import com.flowora.hr.common.result.Result; import com.flowora.hr.modules.file.entity.FileAttachment; import com.flowora.hr.modules.file.service.FileAttachmentApplicationService; import lombok.RequiredArgsConstructor; import org.springframework.web.bind.annotation.*; import org.springframework.web.multipart.MultipartFile; import java.util.List;
@RestController @RequiredArgsConstructor public class FileAttachmentController { private final FileAttachmentApplicationService files;
 @PostMapping("/api/files/upload") public Result<FileAttachment> upload(@RequestHeader("X-Request-Id") String requestId,@RequestPart MultipartFile file,@RequestParam(required=false)String businessType,@RequestParam(required=false)Long businessId,@RequestParam(defaultValue="PRIVATE")String visibility){return Result.success(files.upload(requestId,file,businessType,businessId,visibility));}
 @GetMapping("/api/files/{id}") public Result<FileAttachment> get(@PathVariable Long id){return Result.success(files.get(id));}
 @GetMapping("/api/files") public Result<List<FileAttachment>> list(@RequestParam String businessType,@RequestParam Long businessId){return Result.success(files.list(businessType,businessId));}
 @PostMapping("/api/files/{id}/bind") public Result<FileAttachment> bind(@PathVariable Long id,@RequestParam String businessType,@RequestParam Long businessId){return Result.success(files.bind(id,businessType,businessId));}
 @GetMapping("/api/files/{id}/download-url") public Result<String> download(@PathVariable Long id){return Result.success(files.signedUrl(id,false));}
 @GetMapping("/api/files/{id}/preview-url") public Result<String> preview(@PathVariable Long id){return Result.success(files.signedUrl(id,true));}
 @DeleteMapping("/api/files/{id}") public Result<Void> delete(@PathVariable Long id){files.delete(id);return Result.success(null);}
}
