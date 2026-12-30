package com.school.flashmeal.controller;

import com.school.flashmeal.service.CustomerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customer")
@Tag(name = "客户管理", description = "客户相关接口")
@RequiredArgsConstructor
public class CustomerController {

    @Autowired
    private CustomerService customerService;


}
