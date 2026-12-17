-- Safe migration for existing MySQL 8 VietMarket schemas:
-- Expands system_states.state_value from VARCHAR(255) to VARCHAR(2000) so long Google Maps embed URLs can be stored without data loss.
SET @vm_state_len = (
    SELECT CHARACTER_MAXIMUM_LENGTH
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'system_states' AND COLUMN_NAME = 'state_value'
);

SET @vm_state_ddl = IF(
    @vm_state_len IS NOT NULL AND @vm_state_len < 2000,
    'ALTER TABLE system_states MODIFY COLUMN state_value VARCHAR(2000) NOT NULL',
    'SELECT ''system_states.state_value already >= 2000 chars'' AS result'
);

PREPARE vm_state_stmt FROM @vm_state_ddl;
EXECUTE vm_state_stmt;
DEALLOCATE PREPARE vm_state_stmt;
SET @vm_state_ddl = NULL;
SET @vm_state_len = NULL;
