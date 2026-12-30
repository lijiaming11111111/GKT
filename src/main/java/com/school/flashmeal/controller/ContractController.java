package com.school.flashmeal.controller;

import com.school.flashmeal.service.ContractService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/business")
@Tag(name = "合同管理", description = "合同相关接口")
@RequiredArgsConstructor
public class ContractController {

    @Autowired
    private ContractService contractService;
    
}
