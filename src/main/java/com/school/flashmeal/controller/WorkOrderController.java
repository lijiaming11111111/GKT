package com.school.flashmeal.controller;

import com.school.flashmeal.service.WorkOrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/workOrder")
@Tag(name = "工单管理", description = "工单相关接口")
@RequiredArgsConstructor
public class WorkOrderController {

    @Autowired
    private WorkOrderService workOrderService;

}
