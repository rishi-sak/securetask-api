
CREATE TABLE roles (
                       id BIGINT NOT NULL AUTO_INCREMENT,
                       name ENUM('ROLE_ADMIN', 'ROLE_USER') NOT NULL,

                       PRIMARY KEY (id),
                       CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
