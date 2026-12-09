DROP INDEX IF EXISTS uq_store_items_feature_key;
CREATE UNIQUE INDEX uq_store_items_memory_map_feature
    ON store_items(feature_key)
    WHERE feature_key = 'MEMORY_MAP';
