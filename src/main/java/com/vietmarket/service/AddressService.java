package com.vietmarket.service;

import com.vietmarket.util.Provinces;
import com.vietmarket.entity.Address;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Nghiệp vụ sổ địa chỉ nhận hàng. */
@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;

    public List<Address> ofUser(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescIdDesc(userId);
    }

    public Address findForUser(Long id, User user) {
        Address a = addressRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Địa chỉ không tồn tại"));
        if (!a.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Địa chỉ này không thuộc về bạn");
        }
        return a;
    }

    @Transactional
    public Address create(User user, String fullName, String phone, String province,
                          String ward, String detail, boolean isDefault) {
        if (fullName == null || fullName.isBlank()) {
            throw new BusinessException("Vui lòng nhập họ tên người nhận");
        }
        if (detail == null || detail.trim().length() < 5) {
            throw new BusinessException("Địa chỉ chi tiết phải có ít nhất 5 ký tự");
        }
        if (province == null || province.isBlank()) {
            throw new BusinessException("Vui lòng chọn tỉnh/thành phố");
        }

        Address a = new Address();
        a.setUser(user);
        a.setFullName(fullName.trim());
        a.setPhone(phone == null ? "" : phone.trim());
        Provinces.requireWard(province, ward);
        a.setProvince(province);
        a.setWard(ward);
        a.setDetail(detail.trim());

        boolean first = addressRepository.countByUserId(user.getId()) == 0;
        a.setDefaultAddress(first || isDefault);

        if (a.isDefaultAddress()) {
            // Bỏ mặc định của các địa chỉ cũ
            addressRepository.findByUserIdOrderByDefaultAddressDescIdDesc(user.getId())
                    .forEach(old -> {
                        if (old.isDefaultAddress()) {
                            old.setDefaultAddress(false);
                            addressRepository.save(old);
                        }
                    });
        }
        return addressRepository.save(a);
    }

    @Transactional
    public void delete(Long id, User user) {
        Address a = findForUser(id, user);
        addressRepository.delete(a);
    }

    @Transactional
    public void setDefault(Long id, User user) {
        Address a = findForUser(id, user);
        addressRepository.findByUserIdOrderByDefaultAddressDescIdDesc(user.getId())
                .forEach(old -> {
                    if (old.isDefaultAddress()) {
                        old.setDefaultAddress(false);
                        addressRepository.save(old);
                    }
                });
        a.setDefaultAddress(true);
        addressRepository.save(a);
    }
}
