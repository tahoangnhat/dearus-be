create table store_items (
    id uuid primary key,
    slug varchar(80) not null unique,
    name varchar(100) not null,
    item_type varchar(16) not null,
    description text,
    asset_url varchar(500),
    background_color varchar(9) not null default '#f8f6f0',
    accent_color varchar(9) not null default '#385a43',
    font_family varchar(100) not null default 'Georgia, serif',
    price_vnd bigint not null default 0 check (price_vnd >= 0),
    visible boolean not null default true,
    display_order integer not null default 0,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index idx_store_items_visible_order on store_items(visible, display_order);

create table couple_items (
    id uuid primary key,
    couple_id uuid not null references couples(id) on delete cascade,
    store_item_id uuid not null references store_items(id),
    applied boolean not null default false,
    acquired_at timestamptz not null default now(),
    constraint uq_couple_store_item unique(couple_id, store_item_id)
);

create sequence payos_order_code_seq start with 1200000000 increment by 1 maxvalue 2147483647 no cycle;

create table payment_orders (
    id uuid primary key,
    couple_id uuid not null references couples(id) on delete cascade,
    store_item_id uuid not null references store_items(id),
    order_code bigint not null unique,
    amount_vnd bigint not null check (amount_vnd > 0),
    status varchar(16) not null,
    payment_link_id varchar(64),
    checkout_url varchar(500),
    created_at timestamptz not null default now(),
    expires_at timestamptz not null,
    paid_at timestamptz
);
create index idx_payment_orders_expiry on payment_orders(status, expires_at);
