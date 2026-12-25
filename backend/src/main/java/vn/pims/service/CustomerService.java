package vn.pims.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.Customer;
import vn.pims.model.Actor;
import vn.pims.repository.CustomerRepository;
import vn.pims.repository.spec.CustomerSpecs;
import vn.pims.util.Input;
import vn.pims.util.Paging;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static vn.pims.exception.ApiError.found;
import static vn.pims.exception.ApiError.require;
import static vn.pims.util.Maps.params;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customers;
    private final Audit audit;
    private final LinkGuard links;


    /** Danh sách khách hàng trong phạm vi, tìm theo tên, mã, số điện thoại; phân trang phía server. */
    @Transactional(readOnly = true)
    public Map<String, Object> list(Actor a, String q, int page, int size) {
        require(
                a.permissions.contains("CUSTOMER_MANAGE") ||
                        a.permissions.contains("PROJECT_CREATE_DEPT") ||
                        a.permissions.contains("PROJECT_CREATE_TEAM"),
                403,
                "Bạn không có quyền xem khách hàng"
        );
        Page<Customer> result = customers.findAll(
                CustomerSpecs.search(a, q),
                PageRequest.of(Paging.page(page), Paging.size(size), Sort.by(Sort.Direction.DESC, "id"))
        );
        List<Map<String, Object>> items = result.getContent().stream().map(Views::customer).collect(Collectors.toList());
        return Paging.result(items, result.getTotalElements(), page, size);
    }

    @Transactional
    public Object save(Actor a, Long customerId, Map<String, Object> b) {
        a.need("CUSTOMER_MANAGE");
        require(a.departmentId > 0, 400, "Tài khoản cần thuộc một Phòng");
        String name = Input.text(b, "name", 180, true), contact = Input.text(b, "contact_name", 150, true),
                phone = Input.text(b, "phone", 30, false), email = Input.text(b, "email", 150, false);
        Input.email(email);
        require(
                phone.isEmpty() || phone.matches("[+0-9() .-]{8,30}"),
                400,
                "Số điện thoại không hợp lệ"
        );
        String address = Input.text(b, "address", 500, false), notes = Input.text(b, "notes", 2000, false);
        Customer c;
        if (customerId == null) {
            c = new Customer();
            // Liên kết bắt buộc: Phòng phải tồn tại; người tạo là tài khoản đang đăng nhập.
            c.setDepartmentId(links.department(a.departmentId).getId());
            c.setCreatedById(a.id);
        } else {
            c = found(customers.lockOwned(customerId, a.id, a.departmentId));
            require(
                    c.getVersion() == Input.version(b),
                    409,
                    "Khách hàng đã thay đổi. Vui lòng tải lại"
            );
            c.setVersion(c.getVersion() + 1);
            c.setUpdatedAt(OffsetDateTime.now());
        }
        c.setName(name);
        c.setContactName(contact);
        c.setPhone(phone);
        c.setEmail(email);
        c.setAddress(address);
        c.setNotes(notes);
        c = customers.saveAndFlush(c);
        long id = c.getId();
        boolean duplicate = customers.countDuplicates(a.departmentId, id, phone, email) > 0;
        audit.log(
                a,
                customerId == null ? "CREATE_CUSTOMER" : "UPDATE_CUSTOMER",
                "CUSTOMER",
                id,
                name
        );
        return params(
                "id",
                id,
                "warning",
                duplicate
                        ? "Có khách hàng trùng email hoặc số điện thoại trong Phòng"
                        : ""
        );
    }
}
