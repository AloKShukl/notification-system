-- =====================================================================
-- Reference schema for the Notification System (database: INDIAGOLD)
--
-- You do NOT need to run this by hand: spring.jpa.hibernate.ddl-auto=update
-- makes Hibernate create/update these exact tables automatically the first
-- time you start the app (as long as the INDIAGOLD database itself exists -
-- createDatabaseIfNotExist=true in the JDBC URL handles that too).
--
-- This script is provided so the schema is documented and reviewable
-- without having to run the application first, and so you can recreate
-- the tables manually if you ever set ddl-auto=validate/none instead.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS INDIAGOLD;
USE INDIAGOLD;

CREATE TABLE IF NOT EXISTS users (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(100) NOT NULL UNIQUE,
    email   VARCHAR(150) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS user_preferences (
    user_id       BIGINT NOT NULL PRIMARY KEY,
    email_opt_in  BOOLEAN NOT NULL DEFAULT TRUE,
    sms_opt_in    BOOLEAN NOT NULL DEFAULT TRUE,
    push_opt_in   BOOLEAN NOT NULL DEFAULT TRUE,
    in_app_opt_in BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_user_preferences_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS notification_logs (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_id   BIGINT NOT NULL,
    title          VARCHAR(200) NOT NULL,
    body           VARCHAR(2000),
    channel        VARCHAR(20) NOT NULL,   -- EMAIL / SMS / PUSH / IN_APP
    status         VARCHAR(30) NOT NULL,   -- SUCCESS / FAILED / SKIPPED_PREFERENCE
    failure_reason VARCHAR(500),
    timestamp      DATETIME NOT NULL,
    CONSTRAINT fk_notification_logs_user
        FOREIGN KEY (recipient_id) REFERENCES users(id)
);

-- Optional: seed the same two demo users the app's DataSeeder creates on
-- first boot (skip this if you'd rather let DataSeeder do it automatically).
-- INSERT INTO users (name, email) VALUES ('Alice Sharma', 'alice@example.com');
-- INSERT INTO user_preferences (user_id, email_opt_in, sms_opt_in, push_opt_in, in_app_opt_in)
--   VALUES (LAST_INSERT_ID(), TRUE, TRUE, TRUE, TRUE);
--
-- INSERT INTO users (name, email) VALUES ('Bob Verma', 'bob@example.com');
-- INSERT INTO user_preferences (user_id, email_opt_in, sms_opt_in, push_opt_in, in_app_opt_in)
--   VALUES (LAST_INSERT_ID(), TRUE, FALSE, TRUE, FALSE);
