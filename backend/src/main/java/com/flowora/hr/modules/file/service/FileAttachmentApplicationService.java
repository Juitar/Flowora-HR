package com.flowora.hr.modules.file.service;
import com.flowora.hr.modules.file.entity.FileAttachment; import org.springframework.web.multipart.MultipartFile; import java.util.List;
public interface FileAttachmentApplicationService { FileAttachment upload(String requestId, MultipartFile file, String businessType, Long businessId, String visibility); FileAttachment bind(Long id,String businessType,Long businessId); FileAttachment get(Long id); List<FileAttachment> list(String businessType,Long businessId); String signedUrl(Long id,boolean preview); void delete(Long id); }
