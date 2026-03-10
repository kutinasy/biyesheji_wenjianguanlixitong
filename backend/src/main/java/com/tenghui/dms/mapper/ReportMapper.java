package com.tenghui.dms.mapper;

import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReportMapper {

    @Select("""
        SELECT
            COUNT(*) AS totalFiles,
            SUM(CASE WHEN file_status = 'LOCKED' THEN 1 ELSE 0 END) AS lockedFiles,
            SUM(CASE WHEN created_at >= NOW() - INTERVAL 7 DAY THEN 1 ELSE 0 END) AS recentUpload,
            (SELECT COUNT(*) FROM log_download) AS downloadCount,
            (SELECT COUNT(*) FROM doc_share_request) AS shareCount,
            (SELECT COUNT(*) FROM log_operation WHERE request_path LIKE '/api/v1/files/search%') AS searchCount
        FROM doc_file
        """)
    Map<String, Object> querySystemSummary();

    @Select("""
        SELECT
            p.department_id AS departmentId,
            d.department_name AS departmentName,
            COUNT(*) AS fileCount
        FROM doc_file f
        JOIN biz_project p ON p.id = f.project_id
        LEFT JOIN org_department d ON d.id = p.department_id
        GROUP BY p.department_id, d.department_name
        ORDER BY fileCount DESC
        LIMIT 20
        """)
    java.util.List<Map<String, Object>> queryDepartmentFileStats();

    @Select("""
        SELECT
            COUNT(*) AS totalFiles,
            SUM(CASE WHEN f.file_status = 'LOCKED' THEN 1 ELSE 0 END) AS lockedFiles,
            SUM(CASE WHEN f.created_at >= NOW() - INTERVAL 7 DAY THEN 1 ELSE 0 END) AS recentUpload,
            (
                SELECT COUNT(*)
                FROM log_download ld
                JOIN doc_file df ON df.id = ld.file_id
                JOIN biz_project bp ON bp.id = df.project_id
                WHERE bp.department_id = #{departmentId}
            ) AS downloadCount,
            (
                SELECT COUNT(*)
                FROM doc_share_request sr
                JOIN doc_file df ON df.id = sr.file_id
                JOIN biz_project bp ON bp.id = df.project_id
                WHERE bp.department_id = #{departmentId}
            ) AS shareCount,
            (
                SELECT COUNT(*)
                FROM log_operation lo
                JOIN sys_user su ON su.id = lo.user_id
                WHERE su.department_id = #{departmentId}
                  AND lo.request_path LIKE '/api/v1/files/search%'
            ) AS searchCount
        FROM doc_file f
        JOIN biz_project p ON p.id = f.project_id
        WHERE p.department_id = #{departmentId}
        """)
    Map<String, Object> querySystemSummaryByDepartment(@Param("departmentId") Long departmentId);

    @Select("""
        SELECT
            p.department_id AS departmentId,
            d.department_name AS departmentName,
            COUNT(*) AS fileCount
        FROM doc_file f
        JOIN biz_project p ON p.id = f.project_id
        LEFT JOIN org_department d ON d.id = p.department_id
        WHERE p.department_id = #{departmentId}
        GROUP BY p.department_id, d.department_name
        ORDER BY fileCount DESC
        """)
    java.util.List<Map<String, Object>> queryDepartmentFileStatsByDepartment(@Param("departmentId") Long departmentId);

    @Select("""
        SELECT
            f.project_id AS projectId,
            p.project_name AS projectName,
            COUNT(*) AS fileCount
        FROM doc_file f
        LEFT JOIN biz_project p ON p.id = f.project_id
        GROUP BY f.project_id, p.project_name
        ORDER BY fileCount DESC
        LIMIT 20
        """)
    java.util.List<Map<String, Object>> queryProjectFileStats();

    @Select("""
        SELECT
            COUNT(*) AS totalFiles,
            SUM(CASE WHEN f.file_status = 'LOCKED' THEN 1 ELSE 0 END) AS lockedFiles,
            SUM(CASE WHEN f.created_at >= NOW() - INTERVAL 7 DAY THEN 1 ELSE 0 END) AS recentUpload,
            (
                SELECT COUNT(*)
                FROM log_download ld
                JOIN doc_file df ON df.id = ld.file_id
                JOIN biz_project bp ON bp.id = df.project_id
                WHERE bp.project_leader_user_id = #{leaderUserId}
            ) AS downloadCount,
            (
                SELECT COUNT(*)
                FROM doc_share_request sr
                JOIN doc_file df ON df.id = sr.file_id
                JOIN biz_project bp ON bp.id = df.project_id
                WHERE bp.project_leader_user_id = #{leaderUserId}
            ) AS shareCount,
            (
                SELECT COUNT(*)
                FROM log_operation lo
                WHERE lo.user_id = #{leaderUserId}
                  AND lo.request_path LIKE '/api/v1/files/search%'
            ) AS searchCount
        FROM doc_file f
        JOIN biz_project p ON p.id = f.project_id
        WHERE p.project_leader_user_id = #{leaderUserId}
        """)
    Map<String, Object> querySystemSummaryByLeader(@Param("leaderUserId") Long leaderUserId);

    @Select("""
        SELECT
            f.project_id AS projectId,
            p.project_name AS projectName,
            COUNT(*) AS fileCount
        FROM doc_file f
        JOIN biz_project p ON p.id = f.project_id
        WHERE p.project_leader_user_id = #{leaderUserId}
        GROUP BY f.project_id, p.project_name
        ORDER BY fileCount DESC
        """)
    java.util.List<Map<String, Object>> queryProjectFileStatsByLeader(@Param("leaderUserId") Long leaderUserId);

    @Select("""
        SELECT approval_status AS status, COUNT(*) AS count
        FROM doc_approval_task
        GROUP BY approval_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryApprovalProgress();

    @Select("""
        SELECT t.approval_status AS status, COUNT(*) AS count
        FROM doc_approval_task t
        JOIN doc_file f ON f.id = t.biz_id
        JOIN biz_project p ON p.id = f.project_id
        WHERE p.project_leader_user_id = #{leaderUserId}
        GROUP BY t.approval_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryApprovalProgressByLeader(@Param("leaderUserId") Long leaderUserId);

    @Select("""
        SELECT share_status AS status, COUNT(*) AS count
        FROM doc_share_request
        GROUP BY share_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryShareProgress();

    @Select("""
        SELECT s.share_status AS status, COUNT(*) AS count
        FROM doc_share_request s
        JOIN doc_file f ON f.id = s.file_id
        JOIN biz_project p ON p.id = f.project_id
        WHERE p.project_leader_user_id = #{leaderUserId}
        GROUP BY s.share_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryShareProgressByLeader(@Param("leaderUserId") Long leaderUserId);

    @Select("""
        SELECT process_status AS status, COUNT(*) AS count
        FROM doc_collab_request
        GROUP BY process_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryCollabProgress();

    @Select("""
        SELECT c.process_status AS status, COUNT(*) AS count
        FROM doc_collab_request c
        JOIN biz_project p ON p.id = c.project_id
        WHERE p.project_leader_user_id = #{leaderUserId}
        GROUP BY c.process_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryCollabProgressByLeader(@Param("leaderUserId") Long leaderUserId);

    @Select("""
        SELECT process_status AS status, COUNT(*) AS count
        FROM doc_feedback
        GROUP BY process_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryFeedbackProgress();

    @Select("""
        SELECT fb.process_status AS status, COUNT(*) AS count
        FROM doc_feedback fb
        JOIN biz_project p ON p.id = fb.project_id
        WHERE p.project_leader_user_id = #{leaderUserId}
        GROUP BY fb.process_status
        ORDER BY count DESC
        """)
    java.util.List<Map<String, Object>> queryFeedbackProgressByLeader(@Param("leaderUserId") Long leaderUserId);
}
