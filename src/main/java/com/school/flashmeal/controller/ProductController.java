package com.school.flashmeal.controller;

import com.school.flashmeal.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/product")
@Tag(name = "产品管理", description = "产品相关接口")
@RequiredArgsConstructor
public class ProductController {

    @Autowired
    private ProductService productService;
}
