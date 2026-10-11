package com.quinvoracode.iecmcr.notification.repository;

import com.quinvoracode.iecmcr.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<Notification> findTop10ByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndReadAtIsNull(Long userId);

    @Modifying
    @Query("UPDATE Notification n SET n.readAt = :moment WHERE n.user.id = :userId AND n.readAt IS NULL")
    int markAllAsRead(Long userId, OffsetDateTime moment);

    /**
     * Notifica a todos los alumnos con matricula activa en un salon con una sola sentencia.
     * Antes se buscaba el usuario de cada alumno y se insertaba una fila a la vez.
     */
    @Modifying
    @Query(value = """
            INSERT INTO notifications (user_id, type, title, message, reference_type, reference_id, created_at)
            SELECT u.id, :type, :title, :message, :referenceType, :referenceId, now()
            FROM enrollments e
            JOIN students st ON st.id = e.student_id
            JOIN users u ON u.person_id = st.person_id
            WHERE e.section_id = :sectionId AND e.status = 'ACTIVE'
            """, nativeQuery = true)
    int pushToActiveStudentsOfSection(Long sectionId, String type, String title, String message,
                                      String referenceType, Long referenceId);
}
