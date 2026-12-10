package lt.kompiuteriai.backend.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lt.kompiuteriai.backend.model.AssemblyOrder;
import lt.kompiuteriai.backend.model.AssemblyOrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssemblyOrderRepository extends JpaRepository<AssemblyOrder, Long> {

    @EntityGraph(attributePaths = "parts")
    @Query(
            """
            select item from AssemblyOrder item
            where item.company.id = :companyId
              and item.completedAt is null
              and item.status <> :rejectedStatus
            order by item.id desc
            """)
    List<AssemblyOrder> findActiveByCompanyId(
            @Param("companyId") Long companyId,
            @Param("rejectedStatus") AssemblyOrderStatus rejectedStatus);

    @EntityGraph(attributePaths = "parts")
    @Query(
            """
            select item from AssemblyOrder item
            where item.company.id = :companyId
              and (item.status = :rejectedStatus or item.completedAt is not null)
            order by item.id desc
            """)
    List<AssemblyOrder> findHistoryByCompanyId(
            @Param("companyId") Long companyId,
            @Param("rejectedStatus") AssemblyOrderStatus rejectedStatus);

    @EntityGraph(attributePaths = "parts")
    @Query(
            """
            select item from AssemblyOrder item
            where item.company.id = :companyId
              and item.completedAt is not null
            order by item.completedAt desc, item.id desc
            """)
    List<AssemblyOrder> findCompletedByCompanyId(@Param("companyId") Long companyId);

    Optional<AssemblyOrder> findByCompany_IdAndReference(Long companyId, UUID reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AssemblyOrder> findByCompany_IdAndId(Long companyId, Long id);
}
