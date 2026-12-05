ALTER TABLE audit_log
ADD COLUMN actor_user_id int REFERENCES users(user_id),
ADD COLUMN target_user_id int REFERENCES users(user_id),
ADD COLUMN old_role text,
ADD COLUMN new_role text;