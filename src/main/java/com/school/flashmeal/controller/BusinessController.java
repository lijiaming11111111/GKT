package com.school.flashmeal.controller;

import com.school.flashmeal.service.BusinessService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/business")
@Tag(name = "商机管理", description = "商机相关接口")
@RequiredArgsConstructor
public class BusinessController {

    @Autowired
    private BusinessService businessService;
    
}
