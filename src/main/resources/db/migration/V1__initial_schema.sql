create table app_users (
    id uuid primary key,
    email varchar(254) not null unique,
    display_name varchar(80) not null,
    password_hash varchar(100) not null,
    user_role varchar(16) not null default 'USER',
    locked boolean not null default false,
    deleted_at timestamptz,
    active_couple_id uuid,
    created_at timestamptz not null default now()
);

create table couples (
    id uuid primary key,
    partner_a_id uuid not null references app_users(id),
    partner_b_id uuid not null references app_users(id),
    display_name varchar(100) not null,
    relationship_start_date date,
    public_enabled boolean not null default false,
    public_token_hash varchar(64) unique,
    created_at timestamptz not null default now(),
    archived_at timestamptz,
    archive_until timestamptz,
    constraint ck_couples_distinct_partners check (partner_a_id <> partner_b_id)
);

alter table app_users add constraint fk_users_active_couple foreign key (active_couple_id) references couples(id);
create index idx_users_active_couple on app_users(active_couple_id);
create index idx_couples_public_token on couples(public_token_hash);

create table couple_invites (
    id uuid primary key,
    token_hash varchar(64) not null unique,
    inviter_id uuid not null references app_users(id),
    status varchar(16) not null,
    created_at timestamptz not null default now(),
    expires_at timestamptz not null,
    accepted_by_id uuid
);
create index idx_invites_expiry on couple_invites(status, expires_at);

create table auth_sessions (
    token_hash varchar(64) primary key,
    user_id uuid not null references app_users(id) on delete cascade,
    created_at timestamptz not null default now(),
    expires_at timestamptz not null
);
create index idx_session_expiry on auth_sessions(expires_at);

create table memories (
    id uuid primary key,
    couple_id uuid not null references couples(id) on delete cascade,
    title varchar(120) not null,
    happened_on date not null,
    body text,
    location varchar(160),
    category varchar(24) not null default 'little',
    song_url varchar(500),
    created_by_id uuid not null references app_users(id),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);
create index idx_memories_couple_date on memories(couple_id, happened_on);
create index idx_memories_trash on memories(deleted_at);

create table memory_tags (
    memory_id uuid not null references memories(id) on delete cascade,
    tag varchar(32) not null,
    primary key(memory_id, tag)
);
create table memory_photos (
    memory_id uuid not null references memories(id) on delete cascade,
    photo_id uuid not null,
    primary key(memory_id, photo_id)
);

create table photos (
    id uuid primary key,
    couple_id uuid not null references couples(id) on delete cascade,
    uploaded_by_id uuid not null references app_users(id),
    original_name varchar(180) not null,
    storage_key varchar(80) not null unique,
    thumbnail_key varchar(80) not null unique,
    width integer not null,
    height integer not null,
    byte_size bigint not null,
    created_at timestamptz not null default now()
);
create index idx_photos_couple on photos(couple_id, created_at desc);

create table songs (
    id uuid primary key,
    couple_id uuid not null references couples(id) on delete cascade,
    title varchar(120) not null,
    artist varchar(120),
    url varchar(500) not null,
    added_by_id uuid not null references app_users(id),
    sort_order integer not null default 0,
    created_at timestamptz not null default now()
);
create index idx_songs_couple on songs(couple_id, sort_order);

create table disconnect_requests (
    id uuid primary key,
    couple_id uuid not null references couples(id) on delete cascade,
    requester_id uuid not null references app_users(id),
    status varchar(16) not null,
    requester_deleted_account boolean not null default false,
    created_at timestamptz not null default now(),
    expires_at timestamptz not null,
    responded_at timestamptz
);
create index idx_disconnect_pending on disconnect_requests(status, expires_at);

create table recovery_requests (
    id uuid primary key,
    archived_couple_id uuid not null references couples(id) on delete cascade,
    requested_by_id uuid not null references app_users(id),
    partner_a_restore boolean,
    partner_b_restore boolean,
    status varchar(16) not null,
    created_at timestamptz not null default now(),
    expires_at timestamptz not null
);
create index idx_recovery_status_expiry on recovery_requests(status, expires_at);

create table admin_audits (
    id uuid primary key,
    actor_id uuid not null references app_users(id),
    subject_user_id uuid not null references app_users(id),
    action varchar(24) not null,
    reason varchar(500) not null,
    created_at timestamptz not null default now()
);
create index idx_admin_audit_subject on admin_audits(subject_user_id, created_at desc);
