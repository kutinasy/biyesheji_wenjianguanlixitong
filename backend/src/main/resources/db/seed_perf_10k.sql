USE tenghui_dms;

SET NAMES utf8mb4;

DROP TEMPORARY TABLE IF EXISTS tmp_nums;
CREATE TEMPORARY TABLE tmp_nums (
    n INT PRIMARY KEY
);

INSERT INTO tmp_nums (n)
SELECT val
FROM (
    SELECT (a.d + b.d * 10 + c.d * 100 + d.d * 1000 + 1) AS val
    FROM (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) a
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) b
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) c
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) d
) t
WHERE val BETWEEN 501 AND 10000;

INSERT INTO doc_file (
    file_name, file_ext, mime_type, file_size, storage_path, storage_name, file_hash, tags,
    project_id, category_id, upload_user_id, file_status, lock_flag, top_flag, mark_flag, secret_level, created_at
)
SELECT
    CONCAT('perf_file_', LPAD(n, 5, '0'), '.pdf'),
    'pdf',
    'application/pdf',
    204800 + n,
    CONCAT('/perf/', YEAR(NOW()), '/', LPAD(MONTH(NOW()),2,'0'), '/', ((n - 1) % 10) + 1, '/', n, '/'),
    CONCAT('perf_hash_', LPAD(n, 8, '0'), '.pdf'),
    SHA2(CONCAT('perf-file-', n), 256),
    CASE WHEN n % 7 = 0 THEN '重点,保密' ELSE '性能压测' END,
    ((n - 1) % 10) + 1,
    ((n - 1) % 10) + 1,
    16 + ((n - 1) % 5),
    'ACTIVE',
    0,
    0,
    0,
    'NORMAL',
    NOW() - INTERVAL (10000 - n) SECOND
FROM tmp_nums t
WHERE NOT EXISTS (
    SELECT 1 FROM doc_file f WHERE f.file_name = CONCAT('perf_file_', LPAD(t.n, 5, '0'), '.pdf')
);

INSERT INTO doc_file_version (
    file_id, version_no, storage_path, storage_name, file_size, original_file_name, created_by, created_at
)
SELECT
    f.id,
    1,
    f.storage_path,
    f.storage_name,
    f.file_size,
    f.file_name,
    f.upload_user_id,
    f.created_at
FROM doc_file f
WHERE f.file_name LIKE 'perf_file_%'
  AND NOT EXISTS (
      SELECT 1 FROM doc_file_version v WHERE v.file_id = f.id AND v.version_no = 1
  );

DROP TEMPORARY TABLE IF EXISTS tmp_nums;
