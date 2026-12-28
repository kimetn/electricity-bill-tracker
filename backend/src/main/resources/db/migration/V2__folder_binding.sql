ALTER TABLE tracker_account ADD COLUMN folder_key uuid UNIQUE NOT NULL DEFAULT gen_random_uuid();
