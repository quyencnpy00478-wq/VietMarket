-- Run against the existing VietMarket schema. Adds Google linkage without replacing existing values.
SET @vm_google_ddl = IF(
    EXISTS(SELECT 1 FROM information_schema.COLUMNS
           WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'google_subject'),
    'SELECT ''google_subject đã tồn tại'' AS result',
    'ALTER TABLE users ADD COLUMN google_subject VARCHAR(255) NULL'
);
PREPARE vm_google_stmt FROM @vm_google_ddl;
EXECUTE vm_google_stmt;
DEALLOCATE PREPARE vm_google_stmt;

SET @vm_google_ddl = IF(
    EXISTS(SELECT INDEX_NAME FROM information_schema.STATISTICS
           WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND NON_UNIQUE = 0
           GROUP BY INDEX_NAME HAVING COUNT(*) = 1 AND MAX(COLUMN_NAME) = 'google_subject'),
    'SELECT ''Chỉ mục Google đã tồn tại'' AS result',
    'ALTER TABLE users ADD CONSTRAINT uk_users_google_subject UNIQUE (google_subject)'
);
PREPARE vm_google_stmt FROM @vm_google_ddl;
EXECUTE vm_google_stmt;
DEALLOCATE PREPARE vm_google_stmt;
SET @vm_google_ddl = NULL;
