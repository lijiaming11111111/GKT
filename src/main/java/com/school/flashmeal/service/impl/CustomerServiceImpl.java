package com.school.flashmeal.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.school.flashmeal.common.BusinessException;
import com.school.flashmeal.common.PageResult;
import com.school.flashmeal.context.BaseContext;
import com.school.flashmeal.dto.customer.CreateCustomerDTO;
import com.school.flashmeal.dto.customer.PageCustomerDTO;
import com.school.flashmeal.dto.customer.UpdateCustomerDTO;
import com.school.flashmeal.entity.Customer;
import com.school.flashmeal.mapper.CustomerMapper;
import com.school.flashmeal.service.CustomerService;
import com.school.flashmeal.vo.customer.GetCustomerByIdVO;
import com.school.flashmeal.vo.customer.PageCustomerVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CustomerServiceImpl implements CustomerService {

    @Autowired
    private CustomerMapper customerMapper;

    @Override
    @Transactional
    public String createCustomer(CreateCustomerDTO createCustomerDTO) {
        Customer customer = new Customer();
        BeanUtils.copyProperties(createCustomerDTO, customer);
        Long currentUserId = BaseContext.getCurrentUserLongId();
        customer.setId(IdWorker.getId());
        customer.setUserId(currentUserId);
        customer.setCreateBy(currentUserId);
        customer.setCreateTime(LocalDateTime.now());
        // 未指定状态时默认为 0（潜在客户）
        if (customer.getStatus() == null) {
            customer.setStatus(0);
        }
        customerMapper.insertCustomer(customer);
        return String.valueOf(customer.getId());
    }

    @Override
    public PageResult<PageCustomerVO> pageCustomer(PageCustomerDTO pageCustomerDTO) {
        PageHelper.startPage(pageCustomerDTO.getPage(),pageCustomerDTO.getPageSize());
        Page<PageCustomerVO> list = customerMapper.pageCustomer(pageCustomerDTO);
        return new PageResult<>(list.getTotal(),list.getResult());
    }

    @Override
    public GetCustomerByIdVO getCustomerById(Long id) {
        GetCustomerByIdVO customer = customerMapper.getCustomerById(id);
        if (customer == null) {
            throw new BusinessException("客户不存在");
        }
        return customer;
    }

    @Override
    @Transactional
    public Boolean updateCustomer(UpdateCustomerDTO updateCustomerDTO) {
        if (customerMapper.getCustomerById(updateCustomerDTO.getId()) == null) {
            throw new BusinessException("客户不存在");
        }
        Customer customer = new Customer();
        BeanUtils.copyProperties(updateCustomerDTO, customer);
        customer.setId(updateCustomerDTO.getId());
        Long currentUserId = BaseContext.getCurrentUserLongId();
        customer.setUpdateBy(currentUserId);
        customer.setUpdateTime(LocalDateTime.now());
        return customerMapper.updateCustomer(customer);
    }

    @Override
    @Transactional
    public Boolean deleteCustomer(Long id) {
        if (customerMapper.getCustomerById(id) == null) {
            throw new BusinessException("客户不存在");
        }
        return customerMapper.deleteCustomer(id);
    }
}
