package com.zikrelahi.api.lyrics;

import com.zikrelahi.api.common.ContentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LyricSubjectRepository extends JpaRepository<LyricSubject, String> {

    @Query(value = """
            SELECT subject.id AS id, subject.name AS name, mapping.id AS numericId
            FROM lyric_subjects subject
            JOIN subject_numeric_mappings mapping ON mapping.subject_key = subject.id
            ORDER BY subject.name, subject.id
            """, nativeQuery = true)
    List<LyricSubjectOption> findAllOptions();

    @Query("""
            SELECT DISTINCT subject
            FROM LyricSubject subject
            JOIN subject.lyrics lyric
            WHERE lyric.status = :status
            ORDER BY subject.name, subject.id
            """)
    List<LyricSubject> findByLyricStatus(@Param("status") ContentStatus status);

    @Query(value = """
            SELECT subject.*
            FROM lyric_subjects subject
            WHERE EXISTS (
                SELECT 1
                FROM lyric_subject_assignments lsa
                JOIN lyrics lyric ON lyric.id = lsa.lyric_id
                WHERE lsa.subject_id = subject.id
                  AND lyric.status = :status
            )
              AND (:letter IS NULL OR (
                  (:letter = '0-9' AND LEFT(subject.name, 1) REGEXP '^[0-9]')
                  OR (:letter <> '0-9' AND UPPER(LEFT(subject.name, 1)) = :letter)
              ))
              AND (:query IS NULL OR LOWER(subject.name) LIKE CONCAT('%', :query, '%') ESCAPE '!'
                  OR EXISTS (
                      SELECT 1
                      FROM lyric_subject_assignments lsa
                      JOIN lyrics lyric ON lyric.id = lsa.lyric_id
                      WHERE lsa.subject_id = subject.id
                        AND lyric.status = :status
                        AND LOWER(lyric.title) LIKE CONCAT('%', :query, '%') ESCAPE '!'
                  ))
            ORDER BY subject.name ASC, subject.id ASC
            """, countQuery = """
            SELECT COUNT(DISTINCT subject.id)
            FROM lyric_subjects subject
            WHERE EXISTS (
                SELECT 1
                FROM lyric_subject_assignments lsa
                JOIN lyrics lyric ON lyric.id = lsa.lyric_id
                WHERE lsa.subject_id = subject.id
                  AND lyric.status = :status
            )
              AND (:letter IS NULL OR (
                  (:letter = '0-9' AND LEFT(subject.name, 1) REGEXP '^[0-9]')
                  OR (:letter <> '0-9' AND UPPER(LEFT(subject.name, 1)) = :letter)
              ))
              AND (:query IS NULL OR LOWER(subject.name) LIKE CONCAT('%', :query, '%') ESCAPE '!'
                  OR EXISTS (
                      SELECT 1
                      FROM lyric_subject_assignments lsa
                      JOIN lyrics lyric ON lyric.id = lsa.lyric_id
                      WHERE lsa.subject_id = subject.id
                        AND lyric.status = :status
                        AND LOWER(lyric.title) LIKE CONCAT('%', :query, '%') ESCAPE '!'
                  ))
            """, nativeQuery = true)
    Page<LyricSubject> searchPublicPage(
            @Param("status") String status,
            @Param("letter") String letter,
            @Param("query") String query,
            Pageable pageable);

    interface LyricSubjectOption {
        String getId();

        String getName();

        Long getNumericId();
    }
}