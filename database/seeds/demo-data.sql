-- Demo accounts for local evaluation and README examples only.
-- Password policy: change all passwords immediately after any non-local deployment.
INSERT IGNORE INTO users (username, password_hash, real_name, email, role, enabled)
VALUES
  ('admin', '$2b$12$wrDlTIpkS9AkDvc69w4wn.8oTFCZ34QNFXRtYCVjc.tzBODQEd/x.', '系统管理员', 'admin@examflow.local', 'ADMIN', TRUE),
  ('teacher', '$2b$12$6wMhdwxR9gbjJx5h/eHZme8CC.YCsLHY8eBgHaCarsoqQD/GmEKaO', '演示教师', 'teacher@examflow.local', 'TEACHER', TRUE),
  ('student', '$2b$12$dCMYaG22e8RrNyBJmwPBvODej4TK.WqnkGHK3F0ISlqOCXvzLgKUy', '演示学生', 'student@examflow.local', 'STUDENT', TRUE);

