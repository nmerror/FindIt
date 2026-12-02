-- MySQL 8.4 / InnoDB. Run inside the findit database. Non-destructive initialization.
CREATE TABLE IF NOT EXISTS users (
 user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
 full_name VARCHAR(100) NOT NULL, email VARCHAR(190) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL, role ENUM('STUDENT','ADMIN') NOT NULL DEFAULT 'STUDENT',
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS item_reports (
 report_id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
 report_type ENUM('LOST','FOUND') NOT NULL, item_name VARCHAR(120) NOT NULL,
 category VARCHAR(60) NOT NULL, color VARCHAR(60) NOT NULL, description VARCHAR(2000) NOT NULL,
 event_date DATE NOT NULL, location_precision ENUM('EXACT','APPROXIMATE','UNKNOWN') NOT NULL,
 location_text VARCHAR(180), status ENUM('PENDING','APPROVED','REJECTED','MATCHED','RETURNED','CLOSED') NOT NULL DEFAULT 'PENDING',
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY (user_id) REFERENCES users(user_id),
 CHECK ((location_precision='UNKNOWN' AND location_text IS NULL) OR (location_precision<>'UNKNOWN' AND location_text IS NOT NULL AND CHAR_LENGTH(TRIM(location_text))>0)),
 INDEX idx_public (status, report_type, event_date), INDEX idx_category (category, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS matches (
 match_id BIGINT PRIMARY KEY AUTO_INCREMENT, lost_report_id BIGINT NOT NULL, found_report_id BIGINT NOT NULL,
 similarity_score DECIMAL(5,2) NOT NULL, source ENUM('AUTO','MANUAL') NOT NULL DEFAULT 'AUTO',
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY (lost_report_id) REFERENCES item_reports(report_id), FOREIGN KEY (found_report_id) REFERENCES item_reports(report_id),
 UNIQUE (lost_report_id, found_report_id), CHECK (lost_report_id <> found_report_id), CHECK (similarity_score BETWEEN 0 AND 100),
 INDEX idx_found (found_report_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS claims (
 claim_id BIGINT PRIMARY KEY AUTO_INCREMENT, match_id BIGINT NOT NULL, claimant_id BIGINT NOT NULL,
 evidence_text VARCHAR(2000) NOT NULL, status ENUM('PENDING','APPROVED','REJECTED','RETURNED') NOT NULL DEFAULT 'PENDING',
 decided_by BIGINT, decision_note VARCHAR(1000), decided_at TIMESTAMP NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 -- Only one open/approved/returned claim per claimant and pair; rejected claims may be retried.
 active_claimant BIGINT GENERATED ALWAYS AS (CASE WHEN status <> 'REJECTED' THEN claimant_id ELSE NULL END) STORED,
 UNIQUE (match_id, active_claimant),
 FOREIGN KEY (match_id) REFERENCES matches(match_id), FOREIGN KEY (claimant_id) REFERENCES users(user_id), FOREIGN KEY (decided_by) REFERENCES users(user_id), INDEX idx_claim_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS item_images (
 image_id BIGINT PRIMARY KEY AUTO_INCREMENT, report_id BIGINT NOT NULL, claim_id BIGINT NULL,
 file_path VARCHAR(255) NOT NULL UNIQUE, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY (report_id) REFERENCES item_reports(report_id), FOREIGN KEY (claim_id) REFERENCES claims(claim_id), INDEX idx_report_images (report_id, claim_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS admin_reviews (
 review_id BIGINT PRIMARY KEY AUTO_INCREMENT, report_id BIGINT NOT NULL, admin_id BIGINT NOT NULL,
 decision ENUM('APPROVED','REJECTED') NOT NULL, note VARCHAR(1000) NOT NULL,
 reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY (report_id) REFERENCES item_reports(report_id), FOREIGN KEY (admin_id) REFERENCES users(user_id), INDEX idx_review_report (report_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS return_records (
 return_id BIGINT PRIMARY KEY AUTO_INCREMENT, claim_id BIGINT NOT NULL UNIQUE, admin_id BIGINT NOT NULL,
 handover_note VARCHAR(1000) NOT NULL, returned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY (claim_id) REFERENCES claims(claim_id), FOREIGN KEY (admin_id) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE OR REPLACE VIEW public_reports AS SELECT report_id, report_type, item_name, category, color, description, event_date, location_precision, location_text, status, created_at FROM item_reports WHERE status='APPROVED';
CREATE OR REPLACE VIEW recovery_summary AS SELECT
 (SELECT COUNT(*) FROM item_reports WHERE report_type='LOST') AS total_lost,
 (SELECT COUNT(*) FROM item_reports WHERE report_type='FOUND') AS total_found,
 (SELECT COUNT(*) FROM matches m JOIN item_reports l ON l.report_id=m.lost_report_id JOIN item_reports f ON f.report_id=m.found_report_id WHERE l.status='APPROVED' AND f.status='APPROVED' AND (m.source='MANUAL' OR m.similarity_score>=45)) AS suggested_pairs,
 (SELECT COUNT(*) FROM claims WHERE status='APPROVED') AS verified_pairs,
 (SELECT COUNT(*) FROM return_records) AS completed_returns;
