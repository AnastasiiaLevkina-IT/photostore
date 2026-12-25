
-- =====================================================
-- PHOTOSTORE
-- E-COMMERCE DATABASE
-- MYSQL 8.0+
-- =====================================================

DROP DATABASE IF EXISTS photostore;

CREATE DATABASE photostore
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE photostore;

-- =====================================================
-- 1. ROLES
-- =====================================================

CREATE TABLE roles (

                       id BIGINT AUTO_INCREMENT PRIMARY KEY,

                       name VARCHAR(50) NOT NULL UNIQUE

) ENGINE=InnoDB;

-- =====================================================
-- 2. USERS
-- =====================================================

CREATE TABLE users (

                       id BIGINT AUTO_INCREMENT PRIMARY KEY,

                       first_name VARCHAR(100) NOT NULL,

                       last_name VARCHAR(100) NOT NULL,

                       email VARCHAR(150) NOT NULL UNIQUE,

                       password VARCHAR(255) NOT NULL,

                       phone VARCHAR(30),

                       address VARCHAR(500),

                       enabled BOOLEAN NOT NULL DEFAULT TRUE,

                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                           ON UPDATE CURRENT_TIMESTAMP,

                       INDEX idx_users_email (email)

) ENGINE=InnoDB;

-- =====================================================
-- 3. USER_ROLES
-- =====================================================

CREATE TABLE user_roles (

                            user_id BIGINT NOT NULL,

                            role_id BIGINT NOT NULL,

                            PRIMARY KEY (user_id, role_id),

                            CONSTRAINT fk_user_roles_user
                                FOREIGN KEY (user_id)
                                    REFERENCES users(id)
                                    ON DELETE CASCADE,

                            CONSTRAINT fk_user_roles_role
                                FOREIGN KEY (role_id)
                                    REFERENCES roles(id)
                                    ON DELETE CASCADE

) ENGINE=InnoDB;

-- =====================================================
-- 4. CATEGORIES
-- =====================================================

CREATE TABLE categories (

                            id BIGINT AUTO_INCREMENT PRIMARY KEY,

                            name VARCHAR(150) NOT NULL,

                            description TEXT,

                            parent_id BIGINT NULL,

                            image VARCHAR(500),

                            active BOOLEAN NOT NULL DEFAULT TRUE,

                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                            CONSTRAINT fk_categories_parent
                                FOREIGN KEY (parent_id)
                                    REFERENCES categories(id)
                                    ON DELETE RESTRICT,

                            INDEX idx_categories_parent (parent_id),

                            INDEX idx_categories_active (active)

) ENGINE=InnoDB;

-- =====================================================
-- 5. PRODUCTS
-- =====================================================

CREATE TABLE products (

                          id BIGINT AUTO_INCREMENT PRIMARY KEY,

                          name VARCHAR(255) NOT NULL,

                          slug VARCHAR(300) NOT NULL UNIQUE,

                          sku VARCHAR(100) NOT NULL UNIQUE,

                          description TEXT,

                          brand VARCHAR(100) NOT NULL,

                          price DECIMAL(12,2) NOT NULL,

                          old_price DECIMAL(12,2) NULL,

                          discount_percent INT NOT NULL DEFAULT 0,

                          stock_quantity INT NOT NULL DEFAULT 0,

                          image_url VARCHAR(500),

                          specifications JSON,

                          category_id BIGINT NOT NULL,

                          featured BOOLEAN NOT NULL DEFAULT FALSE,

                          active BOOLEAN NOT NULL DEFAULT TRUE,

                          popularity INT NOT NULL DEFAULT 0,

                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                          updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                              ON UPDATE CURRENT_TIMESTAMP,

                          CONSTRAINT fk_products_category
                              FOREIGN KEY (category_id)
                                  REFERENCES categories(id)
                                  ON DELETE RESTRICT,

                          CONSTRAINT chk_products_price
                              CHECK (price >= 0),

                          CONSTRAINT chk_products_old_price
                              CHECK (old_price IS NULL OR old_price >= price),

                          CONSTRAINT chk_products_discount
                              CHECK (discount_percent BETWEEN 0 AND 100),

                          CONSTRAINT chk_products_stock
                              CHECK (stock_quantity >= 0),

                          INDEX idx_products_category (category_id),

                          INDEX idx_products_brand (brand),

                          INDEX idx_products_price (price),

                          INDEX idx_products_stock (stock_quantity),

                          INDEX idx_products_active (active),

                          INDEX idx_products_featured (featured),

                          INDEX idx_products_created (created_at),

                          INDEX idx_products_popularity (popularity)

) ENGINE=InnoDB;

-- =====================================================
-- 6. CARTS
-- =====================================================

CREATE TABLE carts (

                       id BIGINT AUTO_INCREMENT PRIMARY KEY,

                       user_id BIGINT NOT NULL UNIQUE,

                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                           ON UPDATE CURRENT_TIMESTAMP,

                       CONSTRAINT fk_carts_user
                           FOREIGN KEY (user_id)
                               REFERENCES users(id)
                               ON DELETE CASCADE

) ENGINE=InnoDB;

-- =====================================================
-- 7. CART_ITEMS
-- =====================================================

CREATE TABLE cart_items (

                            id BIGINT AUTO_INCREMENT PRIMARY KEY,

                            cart_id BIGINT NOT NULL,

                            product_id BIGINT NOT NULL,

                            quantity INT NOT NULL DEFAULT 1,

                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                            CONSTRAINT fk_cart_items_cart
                                FOREIGN KEY (cart_id)
                                    REFERENCES carts(id)
                                    ON DELETE CASCADE,

                            CONSTRAINT fk_cart_items_product
                                FOREIGN KEY (product_id)
                                    REFERENCES products(id)
                                    ON DELETE RESTRICT,

                            CONSTRAINT chk_cart_quantity
                                CHECK (quantity > 0),

                            CONSTRAINT uk_cart_product
                                UNIQUE (cart_id, product_id),

                            INDEX idx_cart_items_cart (cart_id)

) ENGINE=InnoDB;

-- =====================================================
-- 8. ORDERS
-- =====================================================

CREATE TABLE orders (

                        id BIGINT AUTO_INCREMENT PRIMARY KEY,

                        order_number VARCHAR(50) NOT NULL UNIQUE,

                        user_id BIGINT NOT NULL,

                        total_amount DECIMAL(12,2) NOT NULL,

                        status VARCHAR(30) NOT NULL DEFAULT 'NEW',

                        payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

                        delivery_address VARCHAR(500) NOT NULL,

                        customer_phone VARCHAR(30) NOT NULL,

                        customer_comment TEXT,

                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                            ON UPDATE CURRENT_TIMESTAMP,

                        CONSTRAINT fk_orders_user
                            FOREIGN KEY (user_id)
                                REFERENCES users(id)
                                ON DELETE RESTRICT,

                        CONSTRAINT chk_orders_total
                            CHECK (total_amount >= 0),

                        INDEX idx_orders_user (user_id),

                        INDEX idx_orders_status (status),

                        INDEX idx_orders_created (created_at)

) ENGINE=InnoDB;

-- =====================================================
-- 9. ORDER_ITEMS
-- =====================================================

CREATE TABLE order_items (

                             id BIGINT AUTO_INCREMENT PRIMARY KEY,

                             order_id BIGINT NOT NULL,

                             product_id BIGINT NULL,

                             product_name VARCHAR(255) NOT NULL,

                             product_sku VARCHAR(100) NOT NULL,

                             quantity INT NOT NULL,

                             price DECIMAL(12,2) NOT NULL,

                             total_price DECIMAL(12,2) NOT NULL,

                             CONSTRAINT fk_order_items_order
                                 FOREIGN KEY (order_id)
                                     REFERENCES orders(id)
                                     ON DELETE CASCADE,

                             CONSTRAINT fk_order_items_product
                                 FOREIGN KEY (product_id)
                                     REFERENCES products(id)
                                     ON DELETE SET NULL,

                             CONSTRAINT chk_order_items_quantity
                                 CHECK (quantity > 0),

                             CONSTRAINT chk_order_items_price
                                 CHECK (price >= 0),

                             INDEX idx_order_items_order (order_id)

) ENGINE=InnoDB;

-- =====================================================
-- 10. PAYMENTS
-- =====================================================

CREATE TABLE payments (

                          id BIGINT AUTO_INCREMENT PRIMARY KEY,

                          order_id BIGINT NOT NULL,

                          payment_method VARCHAR(50) NOT NULL,

                          payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

                          amount DECIMAL(12,2) NOT NULL,

                          transaction_id VARCHAR(150),

                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

                          paid_at TIMESTAMP NULL,

                          CONSTRAINT fk_payments_order
                              FOREIGN KEY (order_id)
                                  REFERENCES orders(id)
                                  ON DELETE RESTRICT,

                          CONSTRAINT chk_payments_amount
                              CHECK (amount >= 0),

                          INDEX idx_payments_order (order_id),

                          INDEX idx_payments_status (payment_status)

) ENGINE=InnoDB;

-- =====================================================
-- 11. INITIAL ROLES
-- =====================================================

INSERT INTO roles (name) VALUES
                             ('ROLE_USER'),
                             ('ROLE_ADMIN');

-- =====================================================
-- 12. TEST USERS
-- =====================================================

-- Password hashes below are BCrypt hashes for:
-- user123
-- admin123
--
-- Change these credentials before production use.

INSERT INTO users (
    first_name,
    last_name,
    email,
    password,
    phone,
    address,
    enabled
)
VALUES

    (
        'Иван',
        'Иванов',
        'user@photostore.ru',
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
        '+79990000001',
        'Москва, Россия',
        TRUE
    ),

    (
        'Администратор',
        'Магазина',
        'admin@photostore.ru',
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
        '+79990000002',
        'Москва, Россия',
        TRUE
    );

-- =====================================================
-- 13. ASSIGN ROLES
-- =====================================================

INSERT INTO user_roles (user_id, role_id)
VALUES
    (1, 1),
    (2, 2);

-- =====================================================
-- 14. MAIN CATEGORIES
-- =====================================================

INSERT INTO categories (
    name,
    description,
    parent_id,
    active
)
VALUES

    (
        'Фотоаппараты',
        'Цифровые фотоаппараты для профессиональной и любительской съёмки',
        NULL,
        TRUE
    ),

    (
        'Объективы',
        'Сменная оптика для фотоаппаратов',
        NULL,
        TRUE
    ),

    (
        'Освещение',
        'Фотовспышки и оборудование для студийного света',
        NULL,
        TRUE
    ),

    (
        'Штативы',
        'Штативы, моноподы и стабилизаторы',
        NULL,
        TRUE
    ),

    (
        'Аксессуары',
        'Сумки, карты памяти, фильтры и другие аксессуары',
        NULL,
        TRUE
    );

-- =====================================================
-- 15. SUBCATEGORIES
-- =====================================================

INSERT INTO categories (
    name,
    description,
    parent_id,
    active
)
VALUES

    (
        'Беззеркальные',
        'Беззеркальные цифровые камеры',
        1,
        TRUE
    ),

    (
        'Зеркальные',
        'Зеркальные цифровые камеры',
        1,
        TRUE
    ),

    (
        'Широкоугольные',
        'Широкоугольные объективы',
        2,
        TRUE
    ),

    (
        'Портретные',
        'Портретные объективы',
        2,
        TRUE
    ),

    (
        'Телевспышки',
        'Накамерные фотовспышки',
        3,
        TRUE
    ),

    (
        'Студийные вспышки',
        'Импульсное студийное освещение',
        3,
        TRUE
    ),

    (
        'Напольные штативы',
        'Классические штативы',
        4,
        TRUE
    ),

    (
        'Моноподы',
        'Моноподы для фото- и видеосъёмки',
        4,
        TRUE
    ),

    (
        'Карты памяти',
        'Карты памяти SD и другие носители',
        5,
        TRUE
    ),

    (
        'Фотосумки',
        'Сумки и рюкзаки для фототехники',
        5,
        TRUE
    );

-- =====================================================
-- 16. TEST PRODUCTS
-- =====================================================

INSERT INTO products (
    name,
    slug,
    sku,
    description,
    brand,
    price,
    old_price,
    discount_percent,
    stock_quantity,
    image_url,
    specifications,
    category_id,
    featured,
    active,
    popularity
)
VALUES

    (
        'Sony Alpha A7 IV',
        'sony-alpha-a7-iv',
        'CAM-SONY-A7IV',
        'Полнокадровая беззеркальная камера для профессиональной фотографии и видеосъёмки. Матрица 33 Мп, быстрая автофокусировка и запись видео 4K.',
        'Sony',
        189990.00,
        209990.00,
        10,
        12,
        '/images/products/sony-a7-iv.jpg',
        JSON_OBJECT(
                'Матрица', '33 Мп Full Frame',
                'Байонет', 'Sony E',
                'Видео', '4K',
                'Экран', 'Поворотный'
        ),
        6,
        TRUE,
        TRUE,
        150
    ),

    (
        'Canon EOS R6 Mark II',
        'canon-eos-r6-mark-ii',
        'CAM-CANON-R6M2',
        'Профессиональная полнокадровая беззеркальная камера Canon для динамичной фотографии.',
        'Canon',
        174990.00,
        184990.00,
        5,
        8,
        '/images/products/canon-r6-ii.jpg',
        JSON_OBJECT(
                'Матрица', '24.2 Мп Full Frame',
                'Байонет', 'Canon RF',
                'Видео', '4K 60fps',
                'Автофокус', 'Dual Pixel CMOS AF II'
        ),
        6,
        TRUE,
        TRUE,
        130
    ),

    (
        'Nikon Z6 III',
        'nikon-z6-iii',
        'CAM-NIKON-Z6III',
        'Современная полнокадровая беззеркальная камера Nikon с высокой скоростью обработки изображения.',
        'Nikon',
        199990.00,
        NULL,
        0,
        5,
        '/images/products/nikon-z6-iii.jpg',
        JSON_OBJECT(
                'Матрица', '24.5 Мп Full Frame',
                'Байонет', 'Nikon Z',
                'Видео', '6K',
                'Экран', 'Поворотный'
        ),
        6,
        TRUE,
        TRUE,
        115
    ),

    (
        'Canon EOS 90D',
        'canon-eos-90d',
        'CAM-CANON-90D',
        'Цифровая зеркальная камера Canon для фотографии и видеосъёмки.',
        'Canon',
        109990.00,
        NULL,
        0,
        4,
        '/images/products/canon-90d.jpg',
        JSON_OBJECT(
                'Матрица', '32.5 Мп APS-C',
                'Байонет', 'Canon EF',
                'Видео', '4K'
        ),
        7,
        FALSE,
        TRUE,
        65
    ),

    (
        'Sony FE 24-70mm f/2.8 GM II',
        'sony-fe-24-70mm-gm-ii',
        'LEN-SONY-2470GM2',
        'Профессиональный стандартный зум-объектив Sony G Master.',
        'Sony',
        169990.00,
        179990.00,
        5,
        7,
        '/images/products/sony-24-70.jpg',
        JSON_OBJECT(
                'Фокусное расстояние', '24-70 мм',
                'Диафрагма', 'f/2.8',
                'Байонет', 'Sony E',
                'Тип', 'Zoom'
        ),
        2,
        TRUE,
        TRUE,
        180
    ),

    (
        'Canon RF 50mm f/1.8 STM',
        'canon-rf-50mm-f18-stm',
        'LEN-CANON-50STM',
        'Компактный светосильный объектив Canon для портретной и повседневной съёмки.',
        'Canon',
        18990.00,
        22990.00,
        17,
        20,
        '/images/products/canon-rf-50.jpg',
        JSON_OBJECT(
                'Фокусное расстояние', '50 мм',
                'Диафрагма', 'f/1.8',
                'Байонет', 'Canon RF'
        ),
        9,
        TRUE,
        TRUE,
        210
    ),

    (
        'Nikon Z 35mm f/1.8 S',
        'nikon-z-35mm-f18-s',
        'LEN-NIKON-35S',
        'Светосильный широкоугольный объектив Nikon серии S.',
        'Nikon',
        69990.00,
        NULL,
        0,
        9,
        '/images/products/nikon-35.jpg',
        JSON_OBJECT(
                'Фокусное расстояние', '35 мм',
                'Диафрагма', 'f/1.8',
                'Байонет', 'Nikon Z'
        ),
        8,
        FALSE,
        TRUE,
        80
    ),

    (
        'Godox V1 Pro',
        'godox-v1-pro',
        'FLASH-GODOX-V1PRO',
        'Круглая накамерная вспышка Godox с поддержкой TTL и высокоскоростной синхронизации.',
        'Godox',
        27990.00,
        31990.00,
        12,
        15,
        '/images/products/godox-v1-pro.jpg',
        JSON_OBJECT(
                'Тип', 'Накамерная',
                'Синхронизация', 'TTL / HSS',
                'Питание', 'Аккумулятор'
        ),
        10,
        TRUE,
        TRUE,
        95
    ),

    (
        'Godox AD200 Pro',
        'godox-ad200-pro',
        'FLASH-GODOX-AD200',
        'Компактная студийная вспышка для выездной и студийной съёмки.',
        'Godox',
        36990.00,
        NULL,
        0,
        6,
        '/images/products/godox-ad200.jpg',
        JSON_OBJECT(
                'Мощность', '200 Ws',
                'Тип', 'Портативная',
                'Синхронизация', 'TTL'
        ),
        11,
        FALSE,
        TRUE,
        75
    ),

    (
        'Manfrotto Befree Advanced',
        'manfrotto-befree-advanced',
        'TRI-MAN-BEFREE',
        'Компактный алюминиевый штатив для путешествий и профессиональной съёмки.',
        'Manfrotto',
        21990.00,
        24990.00,
        12,
        11,
        '/images/products/manfrotto-befree.jpg',
        JSON_OBJECT(
                'Материал', 'Алюминий',
                'Тип', 'Штатив',
                'Максимальная высота', '150 см'
        ),
        12,
        TRUE,
        TRUE,
        105
    ),

    (
        'SanDisk Extreme Pro 128GB',
        'sandisk-extreme-pro-128gb',
        'ACC-SANDISK-128',
        'Высокоскоростная карта памяти SDXC для профессиональной фотографии и видеозаписи.',
        'SanDisk',
        3990.00,
        4490.00,
        11,
        50,
        '/images/products/sandisk-128.jpg',
        JSON_OBJECT(
                'Объём', '128 ГБ',
                'Тип', 'SDXC',
                'Класс', 'UHS-I U3'
        ),
        14,
        FALSE,
        TRUE,
        250
    ),

    (
        'Lowepro Tahoe BP 150',
        'lowepro-tahoe-bp-150',
        'ACC-LOWEPRO-150',
        'Фоторюкзак для безопасной транспортировки фотоаппарата и аксессуаров.',
        'Lowepro',
        8990.00,
        NULL,
        0,
        13,
        '/images/products/lowepro-tahoe.jpg',
        JSON_OBJECT(
                'Тип', 'Фоторюкзак',
                'Материал', 'Текстиль',
                'Назначение', 'Фотооборудование'
        ),
        15,
        FALSE,
        TRUE,
        60
    );

-- =====================================================
-- 17. TEST CART
-- =====================================================

INSERT INTO carts (user_id)
VALUES (1);

INSERT INTO cart_items (
    cart_id,
    product_id,
    quantity
)
VALUES
    (1, 1, 1),
    (1, 6, 2);

-- =====================================================
-- 18. TEST ORDER
-- =====================================================

INSERT INTO orders (
    order_number,
    user_id,
    total_amount,
    status,
    payment_status,
    delivery_address,
    customer_phone,
    customer_comment
)
VALUES
    (
        'PS-TEST-0001',
        1,
        189990.00,
        'PAID',
        'PAID',
        'Москва, Россия',
        '+79990000001',
        'Тестовый заказ'
    );

-- =====================================================
-- 19. TEST ORDER ITEMS
-- =====================================================

INSERT INTO order_items (
    order_id,
    product_id,
    product_name,
    product_sku,
    quantity,
    price,
    total_price
)
VALUES
    (
        1,
        1,
        'Sony Alpha A7 IV',
        'CAM-SONY-A7IV',
        1,
        189990.00,
        189990.00
    );

-- =====================================================
-- 20. TEST PAYMENT
-- =====================================================

INSERT INTO payments (
    order_id,
    payment_method,
    payment_status,
    amount,
    transaction_id,
    paid_at
)
VALUES
    (
        1,
        'CARD',
        'PAID',
        189990.00,
        'TEST-TRANSACTION-0001',
        CURRENT_TIMESTAMP
    );

-- =====================================================
-- 21. VERIFICATION
-- =====================================================

SELECT * FROM roles;

SELECT id, first_name, last_name, email
FROM users;

SELECT * FROM categories;

SELECT
    id,
    name,
    brand,
    price,
    old_price,
    discount_percent,
    stock_quantity
FROM products;

SELECT * FROM carts;

SELECT * FROM cart_items;

SELECT * FROM orders;

SELECT * FROM order_items;

SELECT * FROM payments;

-- =====================================================
-- END OF SCRIPT
-- =====================================================
