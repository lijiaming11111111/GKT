package com.school.flashmeal.service;

import com.github.pagehelper.PageInfo;
import com.school.flashmeal.common.PageResult;
import com.school.flashmeal.dto.customer.CreateCustomerDTO;
import com.school.flashmeal.dto.customer.PageCustomerDTO;
import com.school.flashmeal.dto.customer.UpdateCustomerDTO;
import com.school.flashmeal.vo.customer.GetCustomerByIdVO;
import com.school.flashmeal.vo.customer.PageCustomerVO;

public interface CustomerService {
    String createCustomer(CreateCustomerDTO createCustomerDTO);

    PageResult<PageCustomerVO> pageCustomer(PageCustomerDTO pageCustomerDTO);

    GetCustomerByIdVO getCustomerById(Long id);

    Boolean updateCustomer(UpdateCustomerDTO updateCustomerDTO);

    Boolean deleteCustomer(Long id);
}
