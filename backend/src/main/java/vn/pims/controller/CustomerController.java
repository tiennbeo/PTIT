package vn.pims.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.pims.model.Actor;
import vn.pims.service.CustomerService;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService service;


    /** Danh sách khách hàng trong Phòng của người dùng, có tìm kiếm (q) và phân trang. Quyền CUSTOMER_MANAGE. */
    @GetMapping
    public Object list(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.list(a, q, page, size);
    }

    /** Tạo khách hàng mới trong Phòng của người dùng. Quyền CUSTOMER_MANAGE. */
    @PostMapping
    public Object create(
            @AuthenticationPrincipal Actor a,
            @RequestBody Map<String, Object> b
    ) {
        return service.save(a, null, b);
    }

    /** Sửa thông tin khách hàng; có kiểm tra version để tránh ghi đè khi hai người sửa cùng lúc. */
    @PutMapping("/{id}")
    public Object update(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        return service.save(a, id, b);
    }
}
