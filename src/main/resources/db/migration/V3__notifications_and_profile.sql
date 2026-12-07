alter table app_users add column avatar_url varchar(500);
alter table app_users add column birth_date date;

create table app_notifications (
    id uuid primary key,
    recipient_id uuid not null references app_users(id) on delete cascade,
    notification_type varchar(32) not null,
    title varchar(100) not null,
    message varchar(500) not null,
    target_url varchar(300),
    created_at timestamptz not null default now(),
    read_at timestamptz
);
create index idx_notifications_user_date on app_notifications(recipient_id, created_at desc);
