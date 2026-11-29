-- Step 6 (optional for the scripts, required for the backend):
-- Create the SQL Server login used by the Spring Boot application.
--
-- 1. Replace CHANGE_THIS_PASSWORD with your own password before running this script.
-- 2. Do NOT save this file with your real password and do NOT upload it to GitHub.
-- 3. Save the same password in the Windows environment variable DB_PASSWORD.
--
-- SQL Server must use "SQL Server and Windows Authentication mode" and have TCP/IP enabled on port 1433.

USE master;
GO

CREATE LOGIN ecommerce_app WITH PASSWORD = 'CHANGE_THIS_PASSWORD';
GO

USE ECommerceDB;
GO

CREATE USER ecommerce_app FOR LOGIN ecommerce_app;
GO

-- Least privilege: the application can only read and write data
ALTER ROLE db_datareader ADD MEMBER ecommerce_app;
ALTER ROLE db_datawriter ADD MEMBER ecommerce_app;
GO
