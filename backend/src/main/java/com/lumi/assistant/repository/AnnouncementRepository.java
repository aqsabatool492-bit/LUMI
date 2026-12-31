package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    List<Announcement> findByPublishedTrueOrderByPublishedAtDesc();
    List<Announcement> findByPublishedTrueAndAudienceInOrderByPublishedAtDesc(List<String> audiences);
}
