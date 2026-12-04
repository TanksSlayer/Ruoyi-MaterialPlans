package com.tanksslayer.purchase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tanksslayer.purchase.mapper.PurchasePlanMapper;
import com.tanksslayer.purchase.model.PurchasePlan;
import com.tanksslayer.purchase.model.PurchasePlanRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class PurchasePlanService {
    private final PurchasePlanMapper mapper;
    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    public Page<PurchasePlan> page(int page, int size, String keyword, String status) {
        LambdaQueryWrapper<PurchasePlan> query = new LambdaQueryWrapper<PurchasePlan>()
                .and(StringUtils.hasText(keyword), q -> q.like(PurchasePlan::getPlanNo, keyword)
                        .or().like(PurchasePlan::getTitle, keyword)
                        .or().like(PurchasePlan::getApplicant, keyword))
                .eq(StringUtils.hasText(status), PurchasePlan::getStatus, status)
                .orderByDesc(PurchasePlan::getCreatedAt);
        return mapper.selectPage(new Page<>(page, size), query);
    }

    public PurchasePlan create(PurchasePlanRequest req, String user) {
        PurchasePlan p = new PurchasePlan();
        copy(req, p);
        p.setPlanNo("PP" + LocalDateTime.now().format(NO_FORMAT));
        p.setStatus("DRAFT");
        p.setCreatedBy(user);
        p.setCreatedAt(LocalDateTime.now());
        p.setUpdatedAt(LocalDateTime.now());
        mapper.insert(p);
        return p;
    }

    public PurchasePlan update(Long id, PurchasePlanRequest req) {
        PurchasePlan p = get(id);
        if (!"DRAFT".equals(p.getStatus()) && !"REJECTED".equals(p.getStatus())) {
            throw new IllegalStateException("当前状态不可编辑");
        }
        copy(req, p);
        p.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(p);
        return p;
    }

    public PurchasePlan get(Long id) {
        PurchasePlan p = mapper.selectById(id);
        if (p == null) throw new IllegalArgumentException("采购计划不存在");
        return p;
    }

    public PurchasePlan transition(Long id, String action, String comment) {
        PurchasePlan p = get(id);
        if ("submit".equals(action) && ("DRAFT".equals(p.getStatus()) || "REJECTED".equals(p.getStatus()))) p.setStatus("PENDING");
        else if ("approve".equals(action) && "PENDING".equals(p.getStatus())) p.setStatus("APPROVED");
        else if ("reject".equals(action) && "PENDING".equals(p.getStatus())) p.setStatus("REJECTED");
        else throw new IllegalStateException("当前状态不允许执行该操作");
        p.setReviewComment(comment);
        p.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(p);
        return p;
    }

    public void delete(Long id) {
        PurchasePlan p = get(id);
        if (!"DRAFT".equals(p.getStatus()) && !"REJECTED".equals(p.getStatus())) throw new IllegalStateException("当前状态不可删除");
        mapper.deleteById(id);
    }

    private void copy(PurchasePlanRequest r, PurchasePlan p) {
        p.setTitle(r.getTitle()); p.setDepartment(r.getDepartment()); p.setApplicant(r.getApplicant());
        p.setBudget(r.getBudget()); p.setDetail(r.getDetail()); p.setAttachmentUrl(r.getAttachmentUrl());
    }
}
