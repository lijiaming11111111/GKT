package com.school.flashmeal.controller;

import com.github.pagehelper.PageInfo;
import com.school.flashmeal.common.PageResult;
import com.school.flashmeal.common.Result;
import com.school.flashmeal.dto.customer.CreateCustomerDTO;
import com.school.flashmeal.dto.customer.PageCustomerDTO;
import com.school.flashmeal.dto.customer.UpdateCustomerDTO;
import com.school.flashmeal.service.CustomerService;
import com.school.flashmeal.vo.customer.GetCustomerByIdVO;
import com.school.flashmeal.vo.customer.PageCustomerVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customer")
@Tag(name = "客户管理", description = "客户相关接口")
public class CustomerController {

    @Autowired
    private CustomerService customerService;

    @PostMapping("/create")
    @Operation(summary = "创建客户", description = "新增一个客户")
    public Result<String> createCustomer(@RequestBody @Valid CreateCustomerDTO createCustomerDTO) {
        return Result.success(customerService.createCustomer(createCustomerDTO));
    }

    @PostMapping("/page")
    @Operation(summary = "分页查询客户列表", description = "支持按关键词和客户状态筛选分页查询客户信息")
    public Result<PageResult<PageCustomerVO>> pageCustomer(@RequestBody @Valid PageCustomerDTO pageCustomerDTO) {
        return Result.success(customerService.pageCustomer(pageCustomerDTO));
    }

    @GetMapping("/create/{id}")
    @Operation(summary = "根据ID查询客户", description = "根据客户ID获取客户详细信息")
    public Result<GetCustomerByIdVO> getCustomerById(@Parameter(description = "客户ID") @PathVariable Long id) {
        return Result.success(customerService.getCustomerById(id));
    }

    @PutMapping("/update")
    @Operation(summary = "更新客户信息", description = "根据ID更新客户信息，字段为空表示不修改")
    public Result<Boolean> updateCustomer(@RequestBody @Valid UpdateCustomerDTO updateCustomerDTO) {
        return Result.success(customerService.updateCustomer(updateCustomerDTO));
    }

    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除客户", description = "根据ID删除客户")
    public Result<Boolean> deleteCustomer(@Parameter(description = "客户ID") @PathVariable Long id) {
        return Result.success(customerService.deleteCustomer(id));
    }
}
