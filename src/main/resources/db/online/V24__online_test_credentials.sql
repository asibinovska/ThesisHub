UPDATE users
SET password_hash = '${onlineAdminHash}'
WHERE role = 'ADMIN'
  AND active = true
  AND email LIKE '%@thesishub.example';

UPDATE users
SET password_hash = '${onlineMentorHash}'
WHERE role = 'MENTOR'
  AND active = true
  AND email LIKE '%@thesishub.example';

UPDATE users
SET password_hash = '${onlineStudentHash}'
WHERE role = 'STUDENT'
  AND active = true
  AND email LIKE '%@thesishub.example';
