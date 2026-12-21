CREATE TABLE users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 name VARCHAR(255) NOT NULL,
 email VARCHAR(255) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 avatar_url VARCHAR(2000),
 preferred_currency VARCHAR(255) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL
);
CREATE TABLE expense_groups (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 name VARCHAR(255) NOT NULL,
 description VARCHAR(2000),
 category VARCHAR(255) NOT NULL,
 currency VARCHAR(255) NOT NULL,
 created_by BIGINT NOT NULL,
 archived BIT NOT NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 FOREIGN KEY (created_by) REFERENCES users(id)
);
CREATE TABLE group_members (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 role VARCHAR(255) NOT NULL,
 joined_at DATETIME(6) NOT NULL,
 FOREIGN KEY (group_id) REFERENCES expense_groups(id),
 FOREIGN KEY (user_id) REFERENCES users(id),
 UNIQUE(group_id,user_id)
);
CREATE TABLE expenses (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 title VARCHAR(255) NOT NULL,
 amount DECIMAL(19,2) NOT NULL,
 paid_by BIGINT NOT NULL,
 category VARCHAR(255) NOT NULL,
 split_type VARCHAR(255) NOT NULL,
 expense_date DATE NOT NULL,
 notes VARCHAR(2000),
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 FOREIGN KEY (group_id) REFERENCES expense_groups(id),
 FOREIGN KEY (paid_by) REFERENCES users(id),
 CHECK(amount>0), INDEX(group_id,expense_date)
);
CREATE TABLE expense_splits (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 expense_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 share_amount DECIMAL(19,2) NOT NULL,
 percentage DECIMAL(19,2),
 FOREIGN KEY (expense_id) REFERENCES expenses(id),
 FOREIGN KEY (user_id) REFERENCES users(id),
 UNIQUE(expense_id,user_id), CHECK(share_amount>=0)
);
CREATE TABLE settlements (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 sender_id BIGINT NOT NULL,
 receiver_id BIGINT NOT NULL,
 amount DECIMAL(19,2) NOT NULL,
 payment_method VARCHAR(255) NOT NULL,
 settlement_date DATE NOT NULL,
 notes VARCHAR(2000),
 request_key VARCHAR(255) NOT NULL UNIQUE,
 created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (group_id) REFERENCES expense_groups(id),
 FOREIGN KEY (sender_id) REFERENCES users(id),
 FOREIGN KEY (receiver_id) REFERENCES users(id),
 CHECK(amount>0 AND sender_id<>receiver_id)
);
CREATE TABLE friends (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 requester_id BIGINT NOT NULL,
 receiver_id BIGINT NOT NULL,
 status VARCHAR(255) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (requester_id) REFERENCES users(id),
 FOREIGN KEY (receiver_id) REFERENCES users(id),
 UNIQUE(requester_id,receiver_id), CHECK(requester_id<>receiver_id)
);
CREATE TABLE invitations (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 invited_by BIGINT NOT NULL,
 invitation_token VARCHAR(255) NOT NULL UNIQUE,
 expires_at DATETIME(6) NOT NULL,
 status VARCHAR(255) NOT NULL,
 FOREIGN KEY (group_id) REFERENCES expense_groups(id),
 FOREIGN KEY (invited_by) REFERENCES users(id)
);
CREATE TABLE activities (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 action VARCHAR(255) NOT NULL,
 description VARCHAR(2000) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (group_id) REFERENCES expense_groups(id),
 FOREIGN KEY (user_id) REFERENCES users(id),
 INDEX(group_id,created_at)
);
CREATE TABLE notifications (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 message VARCHAR(2000) NOT NULL,
 is_read BIT NOT NULL,
 created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (user_id) REFERENCES users(id),
 INDEX(user_id,is_read)
);
CREATE TABLE sessions (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 token VARCHAR(255) NOT NULL UNIQUE,
 expires_at DATETIME(6) NOT NULL,
 FOREIGN KEY (user_id) REFERENCES users(id)
);
