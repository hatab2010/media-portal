CREATE TABLE articles (
    id uuid PRIMARY KEY,
    title varchar(250) NOT NULL,
    body text NOT NULL,
    author varchar(150) NOT NULL,
    published_on date NOT NULL
);

CREATE TABLE videos (
    id uuid PRIMARY KEY,
    title varchar(250) NOT NULL,
    url varchar(2048) NOT NULL,
    duration_seconds integer NOT NULL CHECK (duration_seconds > 0)
);

CREATE TABLE podcasts (
    id uuid PRIMARY KEY,
    title varchar(250) NOT NULL
);

CREATE TABLE episodes (
    podcast_id uuid NOT NULL REFERENCES podcasts ON DELETE CASCADE,
    number integer NOT NULL CHECK (number > 0),
    title varchar(250) NOT NULL,
    audio_url varchar(2048) NOT NULL,
    duration_seconds integer NOT NULL CHECK (duration_seconds > 0),
    PRIMARY KEY (podcast_id, number)
);
