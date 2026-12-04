package com.tanksslayer.purchase.model;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("purchase_plan")
public class PurchasePlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String planNo;
    private String title;
    private String department;
    private String applicant;
    private BigDecimal budget;
    private String detail;
    private String attachmentUrl;
    private String status;
    private String reviewComment;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
