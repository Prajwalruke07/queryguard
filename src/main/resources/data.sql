-- Every row here is invented.
INSERT INTO VAULT.CUSTOMERS VALUES
 (1,'Asha Rao','asha@example.com','9000000101','Pune','2025-01-12'),
 (2,'Vikram Shah','vikram@example.com','9000000102','Mumbai','2025-02-03'),
 (3,'Meera Iyer','meera@example.com','9000000103','Chennai','2025-02-27'),
 (4,'Kabir Sen','kabir@example.com','9000000104','Kolkata','2025-04-15'),
 (5,'Nisha Verma','nisha@example.com','9000000105','Delhi','2025-05-09'),
 (6,'Rohan Das','rohan@example.com','9000000106','Pune','2025-06-21'),
 (7,'Leela Nair','leela@example.com','9000000107','Kochi','2025-08-02'),
 (8,'Arjun Mehta','arjun@example.com','9000000108','Ahmedabad','2025-09-18');

INSERT INTO SHOP.PRODUCTS VALUES
 (1,'Steel water bottle','Kitchen',499.00,120),
 (2,'Cotton kurta','Clothing',1199.00,45),
 (3,'Desk lamp','Home',899.00,30),
 (4,'Notebook pack','Stationery',249.00,300),
 (5,'Wireless mouse','Electronics',749.00,80),
 (6,'Yoga mat','Fitness',999.00,25),
 (7,'Coffee beans 500g','Kitchen',649.00,60),
 (8,'Backpack','Travel',1599.00,18);

INSERT INTO SHOP.ORDERS VALUES
 (101,1,'DELIVERED','2026-01-05'),(102,2,'DELIVERED','2026-01-19'),(103,3,'CANCELLED','2026-02-02'),
 (104,1,'DELIVERED','2026-02-14'),(105,4,'SHIPPED','2026-03-01'),(106,5,'DELIVERED','2026-03-22'),
 (107,6,'PLACED','2026-04-04'),(108,7,'DELIVERED','2026-04-27'),(109,2,'SHIPPED','2026-05-13'),
 (110,8,'DELIVERED','2026-06-08'),(111,3,'DELIVERED','2026-06-30'),(112,5,'PLACED','2026-07-16');

INSERT INTO SHOP.ORDER_ITEMS VALUES
 (101,1,2),(101,4,3),(102,2,1),(102,8,1),(103,3,1),(104,7,2),(104,1,1),(105,5,2),(106,6,1),(106,4,5),
 (107,8,1),(108,2,2),(108,7,1),(109,3,2),(110,5,1),(110,6,1),(111,1,4),(111,7,3),(112,2,1),(112,5,1);
