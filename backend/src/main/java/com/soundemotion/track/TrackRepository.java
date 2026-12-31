package com.soundemotion.track;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrackRepository extends JpaRepository<TrackEntity, String> {

    List<TrackEntity> findByPublishedTrueOrderByFeaturedOrderAsc();

    long countByPublishedTrue();

    Optional<TrackEntity> findBySlugAndPublishedTrue(String slug);

    Optional<TrackEntity> findByIdAndPublishedTrue(String id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update TrackEntity t set t.commentCount = t.commentCount + 1 where t.id = :id")
    int incrementCommentCount(@Param("id") String id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update TrackEntity t set t.commentCount = case when t.commentCount > 0 then t.commentCount - 1 else 0 end where t.id = :id")
    int decrementCommentCount(@Param("id") String id);
}
