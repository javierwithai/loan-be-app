-- LOAN_APP-14: a user registered without an id gets the next one, always above 500. The ids up to 500 are kept for
-- special users (the operators), who are registered with the id they are given. An id that is given still goes in as it
-- is, and one above the counter moves the counter past it. If the table already holds a user above 500, MySQL keeps the
-- counter past it.
-- loan.user_id refers to this column, and MySQL refuses to change a referenced column while it checks foreign keys. The
-- type does not change, so no row is affected.
SET FOREIGN_KEY_CHECKS = 0;
ALTER TABLE user MODIFY id BIGINT NOT NULL AUTO_INCREMENT, AUTO_INCREMENT = 501;
SET FOREIGN_KEY_CHECKS = 1;
