MERGE INTO sys_user (username, password, nickname, email, phone, avatar_url, role, status, total_quota, used_quota, deleted)
KEY(username)
VALUES
('admin', '$2b$12$ysRtnhYUM8/LWWB57WRz2.cjb74E.YwGdDzHrfyYmsRtHVmxXybF6', 'Administrator', 'admin@clouddrive.local', '13800000000', NULL, 'ADMIN', 1, 5368709120, 0, 0),
('test', '$2b$12$WHGMFJtK1T9y4zC04AFD5uSgB8DOep1y4DvbQsZ4909iq6G7Bw67i', 'Test User', 'test@clouddrive.local', '13900000000', NULL, 'USER', 1, 5368709120, 0, 0);
