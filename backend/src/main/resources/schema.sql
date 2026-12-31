-- Sound Emotion 数据库表结构脚本（由 spring.sql.init 在启动时自动执行）
-- 所有语句均为 CREATE TABLE IF NOT EXISTS，兼容 MySQL 8（默认数据源）与 H2 MySQL 兼容模式（测试库）。
-- 已有表的数据、自增计数与索引不会被重复创建或修改。

-- 1. 用户表：保存账号、BCrypt 密码哈希、显示名、角色与注册时间
CREATE TABLE IF NOT EXISTS app_users (
  id VARCHAR(40) NOT NULL,
  avatar_url VARCHAR(500) DEFAULT NULL,
  created_at DATETIME(6) NOT NULL,
  display_name VARCHAR(24) NOT NULL,
  email VARCHAR(254) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  user_role VARCHAR(16) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_app_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 曲目表：保存作品元数据、纯音乐标记、歌词原文与中文翻译（LRC 文本）及评论冗余计数
CREATE TABLE IF NOT EXISTS tracks (
  id VARCHAR(64) NOT NULL,
  accent_color VARCHAR(16) NOT NULL,
  album VARCHAR(200) DEFAULT NULL,
  artist_id VARCHAR(64) NOT NULL,
  artist_name VARCHAR(200) NOT NULL,
  audio_url VARCHAR(500) NOT NULL,
  comment_count BIGINT NOT NULL,
  cover_url VARCHAR(500) NOT NULL,
  credits_json VARCHAR(1000) NOT NULL,
  description VARCHAR(500) NOT NULL,
  duration_seconds INT NOT NULL,
  effect VARCHAR(32) NOT NULL,
  featured_order INT NOT NULL,
  genres_json VARCHAR(500) NOT NULL,
  instrumental BOOLEAN NOT NULL DEFAULT FALSE,
  lyric_translation TEXT DEFAULT NULL,
  lyrics TEXT DEFAULT NULL,
  moods_json VARCHAR(500) NOT NULL,
  published BOOLEAN NOT NULL DEFAULT TRUE,
  published_at DATETIME(6) NOT NULL,
  release_date DATE DEFAULT NULL,
  release_year INT DEFAULT NULL,
  secondary_color VARCHAR(16) NOT NULL,
  slug VARCHAR(120) NOT NULL,
  statement VARCHAR(1000) DEFAULT NULL,
  subtitle VARCHAR(200) DEFAULT NULL,
  surface_color VARCHAR(16) NOT NULL,
  title VARCHAR(200) NOT NULL,
  waveform_peaks_json VARCHAR(2000) DEFAULT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_tracks_slug UNIQUE (slug),
  CONSTRAINT uk_tracks_featured_order UNIQUE (featured_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 评论表：保存评论正文、所属曲目、作者与时间，冗余曲目计数由业务层同事务维护
CREATE TABLE IF NOT EXISTS comments (
  id VARCHAR(40) NOT NULL,
  content VARCHAR(500) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  author_id VARCHAR(40) NOT NULL,
  track_id VARCHAR(64) NOT NULL,
  PRIMARY KEY (id),
  INDEX idx_comments_track_created_id (track_id, created_at, id),
  INDEX idx_comments_author (author_id),
  CONSTRAINT fk_comments_track FOREIGN KEY (track_id) REFERENCES tracks (id),
  CONSTRAINT fk_comments_author FOREIGN KEY (author_id) REFERENCES app_users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
