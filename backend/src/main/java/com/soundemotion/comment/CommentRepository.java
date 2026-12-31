package com.soundemotion.comment;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentRepository extends JpaRepository<CommentEntity, String> {

    @EntityGraph(attributePaths = "author")
    @Query("select c from CommentEntity c where c.track.id = :trackId order by c.createdAt desc, c.id desc")
    List<CommentEntity> findFirstPage(@Param("trackId") String trackId, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    @Query("select c from CommentEntity c where c.track.id = :trackId and "
            + "(c.createdAt < :createdAt or (c.createdAt = :createdAt and c.id < :lastId)) "
            + "order by c.createdAt desc, c.id desc")
    List<CommentEntity> findAfterCursor(@Param("trackId") String trackId, @Param("createdAt") Instant createdAt,
                                        @Param("lastId") String lastId, Pageable pageable);
}
