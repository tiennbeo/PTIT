package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.Customer;

import javax.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {
    Optional<Customer> findByIdAndDepartmentId(Long id, Long departmentId);

    Optional<Customer> findByDepartmentIdAndName(Long departmentId, String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id and c.createdById = :user and c.departmentId = :dept")
    Optional<Customer> lockOwned(@Param("id") Long id, @Param("user") Long userId, @Param("dept") Long departmentId);

    @Query("select count(c) from Customer c where c.departmentId = :dept and c.id <> :id "
            + "and ((:phone <> '' and c.phone = :phone) or (:email <> '' and lower(c.email) = lower(:email)))")
    long countDuplicates(@Param("dept") Long dept, @Param("id") Long id, @Param("phone") String phone, @Param("email") String email);

    /** Tên khách hàng theo lô: (id, name). */
    @Query("select c.id, c.name from Customer c where c.id in :ids")
    List<Object[]> names(@Param("ids") Collection<Long> ids);
}
