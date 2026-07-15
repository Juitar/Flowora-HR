package com.flowora.hr.modules.file.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data;
@Data @TableName("file_attachment") public class FileAttachment { @TableId(type=IdType.ASSIGN_ID) private Long id; private String requestId; private String originalName; private String fileExt; private String contentType; private Long fileSize; private String bucketName; private String objectKey; private String fileHash; private String businessType; private Long businessId; private Long uploadUserId; private String fileStatus; private String visibility; private Integer isDeleted; }
