package com.tanksslayer.purchase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tanksslayer.purchase.model.*;
import com.tanksslayer.purchase.service.PurchasePlanService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.net.URLEncoder;

@RestController
@RequestMapping("/api/purchase-plans")
@RequiredArgsConstructor
public class PurchasePlanController {
    private final PurchasePlanService service;

    @GetMapping public Page<PurchasePlan> page(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String status) {
        return service.page(page, size, keyword, status);
    }
    @GetMapping("/{id}") public PurchasePlan get(@PathVariable Long id) { return service.get(id); }
    @PostMapping public PurchasePlan create(@Valid @RequestBody PurchasePlanRequest req,
                                             @RequestHeader(value = "X-User-Name", defaultValue = "admin") String user) { return service.create(req, user); }
    @PutMapping("/{id}") public PurchasePlan update(@PathVariable Long id, @Valid @RequestBody PurchasePlanRequest req) { return service.update(id, req); }
    @DeleteMapping("/{id}") public void delete(@PathVariable Long id) { service.delete(id); }
    @PostMapping("/{id}/actions/{action}") public PurchasePlan action(@PathVariable Long id, @PathVariable String action,
                                                                         @RequestParam(required = false) String comment) { return service.transition(id, action, comment); }

    @GetMapping("/export") public void export(HttpServletResponse response, @RequestParam(required = false) String status) throws IOException {
        var plans = service.page(1, 10000, null, status).getRecords();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode("采购计划.xlsx", "UTF-8"));
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("采购计划");
            String[] headers = {"计划编号", "标题", "部门", "申请人", "预算", "状态", "审核意见", "创建时间"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);
            for (int i = 0; i < plans.size(); i++) {
                PurchasePlan p = plans.get(i); Row row = sheet.createRow(i + 1);
                Object[] values = {p.getPlanNo(), p.getTitle(), p.getDepartment(), p.getApplicant(), p.getBudget().toPlainString(), p.getStatus(), p.getReviewComment(), String.valueOf(p.getCreatedAt())};
                for (int j = 0; j < values.length; j++) row.createCell(j).setCellValue(String.valueOf(values[j] == null ? "" : values[j]));
            }
            wb.write(response.getOutputStream());
        }
    }
}
