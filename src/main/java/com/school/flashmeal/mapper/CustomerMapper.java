package com.school.flashmeal.mapper;

import com.github.pagehelper.Page;
import com.school.flashmeal.dto.customer.PageCustomerDTO;
import com.school.flashmeal.entity.Customer;
import com.school.flashmeal.vo.customer.GetCustomerByIdVO;
import com.school.flashmeal.vo.customer.PageCustomerVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CustomerMapper {

    @Insert("INSERT INTO gkt_crm_customer(id,user_id, name, industry, region, scale, phone, email, status, " +
            "last_follow_time, next_follow_time, create_by, create_time) " +
            "VALUES (#{id},#{userId}, #{name}, #{industry}, #{region}, #{scale}, #{phone}, #{email}, #{status}, " +
            "#{lastFollowTime}, #{nextFollowTime}, #{createBy}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertCustomer(Customer customer);

    /**
     * 分页查询客户列表，SQL 见 resources/mapper/CustomerMapper.xml
     */
    Page<PageCustomerVO> pageCustomer(PageCustomerDTO pageCustomerDTO);

    @Select("SELECT id, user_id, name, industry, region, scale, phone, email, status, " +
            "last_follow_time, next_follow_time, create_by, create_time, update_by, update_time " +
            "FROM gkt_crm_customer WHERE id = #{id}")
    GetCustomerByIdVO getCustomerById(Long id);

    /**
     * 更新客户信息，SQL 见 resources/mapper/CustomerMapper.xml
     */
    Boolean updateCustomer(Customer customer);

    @Delete("DELETE FROM gkt_crm_customer WHERE id = #{id}")
    Boolean deleteCustomer(Long id);
}
