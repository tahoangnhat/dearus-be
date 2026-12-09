alter table store_items add column feature_key varchar(40);
alter table couples add column map_location_label varchar(160);
alter table couples add column map_latitude double precision;
alter table couples add column map_longitude double precision;
alter table couples add constraint ck_couples_map_location_complete check (
    (map_location_label is null and map_latitude is null and map_longitude is null)
    or (map_location_label is not null and map_latitude between -85 and 85 and map_longitude between -180 and 180)
);
create unique index uq_store_items_feature_key on store_items(feature_key) where feature_key is not null;
