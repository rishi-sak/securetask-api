CREATE TABLE tasks (
                       id BIGINT NOT NULL AUTO_INCREMENT,
                       created_at DATETIME(6) DEFAULT NULL,
                       description VARCHAR(255) DEFAULT NULL,
                       due_date DATETIME(6) DEFAULT NULL,
                       status ENUM('COMPLETED', 'IN_PROGRESS', 'PENDING') NOT NULL,
                       title VARCHAR(255) NOT NULL,
                       user_id BIGINT NOT NULL,

                       PRIMARY KEY (id),

                       INDEX idx_tasks_user_id (user_id),

                       CONSTRAINT fk_tasks_user
                           FOREIGN KEY (user_id)
                               REFERENCES users(id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
