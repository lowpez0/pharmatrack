CREATE DATABASE IF NOT EXISTS pharmatrack_db_test;

use pharmatrack_db_test;

create table medicine (
medicine_id int auto_increment primary key,
generic_med_name varchar(100) not null,
med_brand varchar(100) not null,
dosage_form varchar(100) not null,
strength varchar(100) not null,
category varchar(100) not null,
selling_price decimal(10,2) not null,
min_stock_level int not null default 0
);

create table batch (
batch_id int auto_increment primary key,
medicine_id int not null,
batch_number varchar(100) not null,
qnt_received int not null,
qnt_remaining int not null,
supplier varchar(100) not null,
expiry_date date not null,
dt_received date not null,

CONSTRAINT fk_batch_medicine
        FOREIGN KEY (medicine_id)
        REFERENCES medicine(medicine_id)
);

create table med_order(
order_id int auto_increment primary key,
supplier varchar(100) not null,
ttl_amount decimal(10,2) not null,
dt_ordered date not null,
dt_received date,
order_status ENUM('PENDING', 'RECEIVED', 'CANCELLED') NOT NULL DEFAULT 'PENDING'
);

create table med_order_item(
item_id int auto_increment primary key,
order_id int not null,
item_details text not null,
item_quantity int not null,
item_price decimal(10,2) not null,

constraint fk_order_items
		foreign key(order_id)
		references med_order(order_id)
);

CREATE TABLE `user` (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role ENUM('ADMIN', 'EMPLOYEE') NOT NULL,
    account_status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    date_created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

create table sales_transaction(
transaction_id int auto_increment primary key,
user_id int not null,
transaction_dt datetime not null default current_timestamp,
amount decimal(10,2) not null,
payment_method varchar(100),

constraint fk_sales_transaction_user
		foreign key (user_id)
        references `user`(user_id)

);

create table transaction_item(
transaction_item_id int auto_increment primary key,
transaction_id int not null,
medicine_id int not null,
quantity int not null check (quantity > 0),
unit_price decimal(10,2) not null,

CONSTRAINT fk_transaction_item_transaction
    FOREIGN KEY (transaction_id)
    REFERENCES sales_transaction(transaction_id),

CONSTRAINT fk_transaction_item_medicine
    FOREIGN KEY (medicine_id)
    REFERENCES medicine(medicine_id)
);